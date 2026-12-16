package ru.kirill98.twitch_led.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import ru.kirill98.twitch_led.dto.TaskStatusDto;
import ru.kirill98.twitch_led.dto.UserDto;
import ru.kirill98.twitch_led.entity.TwitchMessage;
import ru.kirill98.twitch_led.entity.User;
import ru.kirill98.twitch_led.enums.MessageStatus;
import ru.kirill98.twitch_led.enums.MessageType;
import ru.kirill98.twitch_led.enums.PropertyKey;
import ru.kirill98.twitch_led.exception.AiResponseException;
import ru.kirill98.twitch_led.exception.InvalidTaskStatusException;
import ru.kirill98.twitch_led.exception.TaskNotFoundException;
import ru.kirill98.twitch_led.filter.ModerationFilter;
import ru.kirill98.twitch_led.mapping.TwitchMessageMapper;
import ru.kirill98.twitch_led.mapping.UserMapper;
import ru.kirill98.twitch_led.repository.TwitchMessageRepository;
import ru.kirill98.twitch_led.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LedServiceTest {

    private static final int SYSTEM_MESSAGE_INTERVAL_MINUTES = 10;

    @Mock
    private TwitchMessageRepository messageRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private TwitchMessageMapper messageMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private ModerationFilter moderationFilter;
    @Mock
    private PropertyService propertyService;
    @Mock
    private AiService aiService;

    private StreamStateService streamStateService;
    private LedService ledService;

    @BeforeEach
    void setUp() {
        streamStateService = new StreamStateService();
        TransactionTemplate transactionTemplate = new TransactionTemplate(mock(PlatformTransactionManager.class));
        ledService = new LedService(messageRepository, userRepository, messageMapper, userMapper,
                moderationFilter, propertyService, aiService, transactionTemplate, streamStateService);
    }

    @Nested
    class CreateSystemMessage {

        @Test
        void skipsWhenStreamIsOffline() {
            streamStateService.markOffline("channel");

            ledService.createSystemMessage();

            verifyNoInteractions(messageRepository, aiService);
        }

        @Test
        void skipsWhenPreviousSystemMessageIsStillQueued() {
            streamOnlineFor(30);
            when(messageRepository.existsByTypeAndStatusIn(any(), anyCollection())).thenReturn(true);

            ledService.createSystemMessage();

            verify(messageRepository, never()).save(any());
            verifyNoInteractions(aiService);
        }

        @Test
        void skipsWhenStreamStartedRecently() {
            streamOnlineFor(5);
            noQueuedSystemMessage();
            when(messageRepository.findFirstByStatusAndTypeOrderByCreatedAtDesc(MessageStatus.DONE, MessageType.SYSTEM))
                    .thenReturn(Optional.empty());
            systemMessageIntervalIs(SYSTEM_MESSAGE_INTERVAL_MINUTES);

            ledService.createSystemMessage();

            verify(messageRepository, never()).save(any());
            verifyNoInteractions(aiService);
        }

        @Test
        void skipsWhenLastSystemMessageWasShownRecently() {
            streamOnlineFor(60);
            noQueuedSystemMessage();
            TwitchMessage lastShown = TwitchMessage.builder()
                    .completedAt(LocalDateTime.now().minusMinutes(3))
                    .build();
            when(messageRepository.findFirstByStatusAndTypeOrderByCreatedAtDesc(MessageStatus.DONE, MessageType.SYSTEM))
                    .thenReturn(Optional.of(lastShown));
            systemMessageIntervalIs(SYSTEM_MESSAGE_INTERVAL_MINUTES);

            ledService.createSystemMessage();

            verify(messageRepository, never()).save(any());
        }

        @Test
        void queuesApprovedSystemMessageWhenDue() {
            streamOnlineFor(30);
            noQueuedSystemMessage();
            when(messageRepository.findFirstByStatusAndTypeOrderByCreatedAtDesc(MessageStatus.DONE, MessageType.SYSTEM))
                    .thenReturn(Optional.empty());
            systemMessageIntervalIs(SYSTEM_MESSAGE_INTERVAL_MINUTES);
            when(aiService.generateCallToSubscribe("channel", "Title", "Game")).thenReturn("Subscribe =)");

            ledService.createSystemMessage();

            ArgumentCaptor<TwitchMessage> saved = ArgumentCaptor.forClass(TwitchMessage.class);
            verify(messageRepository).save(saved.capture());
            assertThat(saved.getValue().getType()).isEqualTo(MessageType.SYSTEM);
            assertThat(saved.getValue().getStatus()).isEqualTo(MessageStatus.APPROVED);
            assertThat(saved.getValue().getPayload().getMessage()).isEqualTo("Subscribe =)");
            assertThat(saved.getValue().getUuid()).isNotNull();
        }

        private void streamOnlineFor(int minutes) {
            streamStateService.markOnline("channel", "Title", "Game", LocalDateTime.now().minusMinutes(minutes));
        }

        private void noQueuedSystemMessage() {
            when(messageRepository.existsByTypeAndStatusIn(any(), anyCollection())).thenReturn(false);
        }

        private void systemMessageIntervalIs(int minutes) {
            when(propertyService.<Integer>getPropertyValueByKeyAndConvert(
                    PropertyKey.HOW_OFTEN_SEND_SYSTEM_MESSAGE_BY_MINUTES)).thenReturn(minutes);
        }
    }

    @Nested
    class HandleViewerMessage {

        private TwitchMessage savedMessage;

        @BeforeEach
        void setUpPersistence() {
            User user = User.builder().id(1L).username("viewer").userId("42").build();
            when(userRepository.findByUsernameOrUserId("viewer", "42")).thenReturn(Optional.empty());
            when(userMapper.userDtoToUser(any(UserDto.class))).thenReturn(user);
            when(userRepository.save(user)).thenReturn(user);

            savedMessage = TwitchMessage.builder().id(10L).status(MessageStatus.CREATED).build();
            when(messageMapper.fromDtoToEntity(any())).thenReturn(savedMessage);
            when(messageRepository.save(savedMessage)).thenReturn(savedMessage);
            when(messageRepository.findById(10L)).thenReturn(Optional.of(savedMessage));
        }

        @Test
        void approvesCleanMessage() {
            when(moderationFilter.isBlocked(any())).thenReturn(false);

            ledService.handleViewerMessage("!led hello", "viewer", "42");

            assertThat(savedMessage.getStatus()).isEqualTo(MessageStatus.APPROVED);
        }

        @Test
        void blocksRejectedMessage() {
            when(moderationFilter.isBlocked(any())).thenReturn(true);

            ledService.handleViewerMessage("buy crypto", "viewer", "42");

            assertThat(savedMessage.getStatus()).isEqualTo(MessageStatus.BLOCKED);
        }

        @Test
        void keepsMessageWithErrorStatusWhenModerationFails() {
            when(moderationFilter.isBlocked(any())).thenThrow(new AiResponseException("Ollama is down"));

            ledService.handleViewerMessage("hello", "viewer", "42");

            verify(messageRepository).save(savedMessage);
            assertThat(savedMessage.getStatus()).isEqualTo(MessageStatus.ERROR);
        }
    }

    @Nested
    class CompleteTask {

        private final UUID uuid = UUID.randomUUID();

        @Test
        void marksTaskAsDone() {
            TwitchMessage message = TwitchMessage.builder().uuid(uuid).status(MessageStatus.SENT).build();
            when(messageRepository.findTwitchMessageByUuid(uuid)).thenReturn(Optional.of(message));

            ledService.completeTask(new TaskStatusDto(uuid, MessageStatus.DONE, null, null));

            assertThat(message.getStatus()).isEqualTo(MessageStatus.DONE);
            assertThat(message.getCompletedAt()).isNotNull();
        }

        @Test
        void rejectsUnknownTask() {
            when(messageRepository.findTwitchMessageByUuid(uuid)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> ledService.completeTask(new TaskStatusDto(uuid, MessageStatus.DONE, null, null)))
                    .isInstanceOf(TaskNotFoundException.class);
        }

        @Test
        void rejectsStatusThatIsNotATaskResult() {
            assertThatThrownBy(() -> ledService.completeTask(new TaskStatusDto(uuid, MessageStatus.APPROVED, null, null)))
                    .isInstanceOf(InvalidTaskStatusException.class);
            verifyNoInteractions(messageRepository);
        }

        @Test
        void rejectsMissingStatus() {
            assertThatThrownBy(() -> ledService.completeTask(new TaskStatusDto(uuid, null, null, null)))
                    .isInstanceOf(InvalidTaskStatusException.class);
        }
    }
}
