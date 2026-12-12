package ru.kirill98.twitch_led.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import ru.kirill98.twitch_led.dto.Payload;
import ru.kirill98.twitch_led.dto.StreamState;
import ru.kirill98.twitch_led.dto.TaskDto;
import ru.kirill98.twitch_led.dto.TaskStatusDto;
import ru.kirill98.twitch_led.dto.TwitchMessageDto;
import ru.kirill98.twitch_led.dto.UserDto;
import ru.kirill98.twitch_led.entity.TwitchMessage;
import ru.kirill98.twitch_led.entity.User;
import ru.kirill98.twitch_led.enums.MessageType;
import ru.kirill98.twitch_led.enums.PropertyKey;
import ru.kirill98.twitch_led.enums.MessageStatus;
import ru.kirill98.twitch_led.exception.InvalidTaskStatusException;
import ru.kirill98.twitch_led.exception.TaskNotFoundException;
import ru.kirill98.twitch_led.filter.ModerationFilter;
import ru.kirill98.twitch_led.mapping.TwitchMessageMapper;
import ru.kirill98.twitch_led.mapping.UserMapper;
import ru.kirill98.twitch_led.repository.TwitchMessageRepository;
import ru.kirill98.twitch_led.repository.UserRepository;
import ru.kirill98.twitch_led.util.CommandUtil;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
public class LedService {

    private final TwitchMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final TwitchMessageMapper messageMapper;
    private final UserMapper userMapper;
    private final ModerationFilter moderationFilter;
    private final PropertyService propertyService;
    private final AiService aiService;
    private final TransactionTemplate transactionTemplate;
    private final StreamStateService streamStateService;

    private static final int TIME_TO_SEND_MESSAGE = 10;
    private static final Set<MessageStatus> TASK_RESULT_STATUSES = Set.of(MessageStatus.DONE, MessageStatus.ERROR);


    public LedService(TwitchMessageRepository messageRepository,
                      UserRepository userRepository,
                      TwitchMessageMapper messageMapper,
                      UserMapper userMapper,
                      ModerationFilter moderationFilter,
                      PropertyService propertyService,
                      AiService aiService,
                      TransactionTemplate transactionTemplate,
                      StreamStateService streamStateService) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.messageMapper = messageMapper;
        this.userMapper = userMapper;
        this.moderationFilter = moderationFilter;
        this.propertyService = propertyService;
        this.aiService = aiService;
        this.transactionTemplate = transactionTemplate;
        this.streamStateService = streamStateService;
    }


    /**
     * Stores a viewer message and runs LLM moderation on it.
     * <p>
     * The message is saved first in its own short transaction, so it is never lost, even if
     * moderation fails. Moderation runs outside any transaction (it may take seconds) and the
     * resulting status is written in a second short transaction. If moderation fails the message
     * gets the ERROR status and is never shown on the panel (fail-closed).
     */
    public void handleViewerMessage(String message, String username, String userId) {
        TwitchMessageDto twitchMessageDto = TwitchMessageDto.builder()
                .user(UserDto.builder()
                        .userId(userId)
                        .username(username)
                        .build())
                .type(MessageType.TEXT)
                .payload(CommandUtil.getPayloadFromMessage(message))
                .status(MessageStatus.CREATED)
                .build();

        Long messageId = transactionTemplate.execute(transactionStatus -> saveNewMessage(twitchMessageDto));

        MessageStatus moderationStatus = moderate(twitchMessageDto);

        transactionTemplate.executeWithoutResult(transactionStatus ->
                messageRepository.findById(messageId)
                        .ifPresent(twitchMessage -> twitchMessage.setStatus(moderationStatus)));
        log.info("Message {} from {} got status {}", twitchMessageDto.getUuid(), username, moderationStatus);
    }

    private Long saveNewMessage(TwitchMessageDto twitchMessageDto) {
        UserDto userDto = twitchMessageDto.getUser();
        User user = userRepository.findByUsernameOrUserId(userDto.getUsername(), userDto.getUserId())
                .orElse(null);
        if (user == null) {
            user = userRepository.save(userMapper.userDtoToUser(userDto));
        } else if (!StringUtils.hasText(user.getUserId())) {
            user.setUserId(userDto.getUserId());
        }

        TwitchMessage twitchMessage = messageMapper.fromDtoToEntity(twitchMessageDto);
        twitchMessage.setUser(user);
        return messageRepository.save(twitchMessage).getId();
    }

    private MessageStatus moderate(TwitchMessageDto twitchMessageDto) {
        try {
            return moderationFilter.isBlocked(twitchMessageDto) ? MessageStatus.BLOCKED : MessageStatus.APPROVED;
        } catch (RuntimeException e) {
            log.error("Moderation failed for message {}, it will not be shown", twitchMessageDto.getUuid(), e);
            return MessageStatus.ERROR;
        }
    }

    @Transactional
    public Optional<TaskDto> getFirstReadyToSendTask() {
        return messageRepository.findFirstByStatusOrderByCreatedAt(MessageStatus.APPROVED)
                .map(twitchMessage -> {
                    twitchMessage.setStatus(MessageStatus.SENT);
                    twitchMessage.setAssignedAt(LocalDateTime.now());
                    return messageMapper.fromTwitchMessageToTaskDto(twitchMessage);
                });
    }

    /**
     * Applies the result reported by the panel. The panel may only finish a task:
     * DONE when it was shown, ERROR when it could not be shown.
     */
    @Transactional
    public void completeTask(TaskStatusDto taskStatusDto) {
        if (taskStatusDto.getUuid() == null) {
            throw new InvalidTaskStatusException("Task uuid is required");
        }
        MessageStatus status = taskStatusDto.getStatus();
        if (status == null || !TASK_RESULT_STATUSES.contains(status)) {
            throw new InvalidTaskStatusException(
                    "Unsupported task status " + status + ", expected one of " + TASK_RESULT_STATUSES);
        }

        TwitchMessage twitchMessage = messageRepository.findTwitchMessageByUuid(taskStatusDto.getUuid())
                .orElseThrow(() -> new TaskNotFoundException(taskStatusDto.getUuid()));
        if (status == MessageStatus.ERROR) {
            log.warn("Panel failed to show task {}: [{}] {}", taskStatusDto.getUuid(),
                    taskStatusDto.getErrorCode(), taskStatusDto.getErrorMessage());
        }
        twitchMessage.setStatus(status);
        twitchMessage.setCompletedAt(LocalDateTime.now());
    }

    @Transactional
    public void createSystemMessage() {
        StreamState stream = streamStateService.getState();
        if (!stream.online() || stream.startTime() == null) {
            log.info("Can't schedule system message stream is offline");
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        if (messageRepository.existsByTypeAndStatusIn(MessageType.SYSTEM, List.of(MessageStatus.APPROVED, MessageStatus.SENT))) {
            log.info("Approved or Sent system message was generate but not DONE yet, skip system message at {}", now);
            return;
        }

        TwitchMessage lastDoneSystemMessage =
                messageRepository.findFirstByStatusAndTypeOrderByCreatedAtDesc(MessageStatus.DONE, MessageType.SYSTEM)
                        .orElse(null);

        log.info("Last system message: {}", lastDoneSystemMessage);
        int oftenSendSystemMessage =
                propertyService.getPropertyValueByKeyAndConvert(PropertyKey.HOW_OFTEN_SEND_SYSTEM_MESSAGE_BY_MINUTES);

        // С момента старта стрима прошло N минут И
        // еще не было ни одног осообщения ИЛИ
        // сообщение уже было И
        // между тем, когда оно закончилось и сейчас прошло больше N минут
        if (ChronoUnit.MINUTES.between(stream.startTime(), now) >= TIME_TO_SEND_MESSAGE &&
                (lastDoneSystemMessage == null ||
                        (lastDoneSystemMessage.getCompletedAt() != null &&
                                ChronoUnit.MINUTES.between(lastDoneSystemMessage.getCompletedAt(), now) >=
                                        oftenSendSystemMessage))) {

            String systemMessage = buildSystemMessage(stream);
            log.info("Creating system message");
            TwitchMessage newTwitchMessage = TwitchMessage.builder()
                    .uuid(UUID.randomUUID())
                    .status(MessageStatus.APPROVED)
                    .type(MessageType.SYSTEM)
                    .payload(Payload.builder()
                            .message(systemMessage)
                            .build())
                    .createdAt(now)
                    .build();
            messageRepository.save(newTwitchMessage);
        }

    }

    private String buildSystemMessage(StreamState stream) {
        return aiService.generateCallToSubscribe(stream.channelName(), stream.title(), stream.category());
    }
}
