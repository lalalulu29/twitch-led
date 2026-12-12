package ru.kirill98.twitch_led.service;

import ch.qos.logback.core.util.StringUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.kirill98.twitch_led.dto.Payload;
import ru.kirill98.twitch_led.dto.TaskDto;
import ru.kirill98.twitch_led.dto.TaskStatusDto;
import ru.kirill98.twitch_led.dto.TwitchMessageDto;
import ru.kirill98.twitch_led.dto.UserDto;
import ru.kirill98.twitch_led.entity.TwitchMessage;
import ru.kirill98.twitch_led.entity.User;
import ru.kirill98.twitch_led.enums.MessageType;
import ru.kirill98.twitch_led.enums.PropertyKey;
import ru.kirill98.twitch_led.enums.Status;
import ru.kirill98.twitch_led.filter.FilterTextRouter;
import ru.kirill98.twitch_led.mapping.TwitchMessageMapper;
import ru.kirill98.twitch_led.mapping.UserMapper;
import ru.kirill98.twitch_led.repository.TwitchMessageRepository;
import ru.kirill98.twitch_led.repository.UserRepository;
import ru.kirill98.twitch_led.util.CommandUtil;

import java.text.MessageFormat;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@Slf4j
public class LedService {

    private final TwitchMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final TwitchMessageMapper messageMapper;
    private final UserMapper userMapper;
    private final FilterTextRouter filterTextRouter;
    private final PropertyService propertyService;
    private final AiService aiService;

    @Getter
    @Setter
    private boolean online;

    @Getter
    @Setter
    private LocalDateTime startTime;

    @Getter
    @Setter
    private String streamTitle;

    @Getter
    @Setter
    private String streamCategory;

    @Getter
    @Setter
    private String channelName;

    private static final int TIME_TO_SEND_MESSAGE = 10;


    public LedService(TwitchMessageRepository messageRepository,
                      UserRepository userRepository,
                      TwitchMessageMapper messageMapper,
                      UserMapper userMapper,
                      FilterTextRouter filterTextRouter,
                      PropertyService propertyService,
                      AiService aiService) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.messageMapper = messageMapper;
        this.userMapper = userMapper;
        this.filterTextRouter = filterTextRouter;
        this.propertyService = propertyService;
        this.aiService = aiService;

        this.online = false;
    }


    @Transactional
    public void routeNewMessage(String message, String username, String userId) {
        UserDto userDto = UserDto.builder()
                .userId(userId)
                .username(username)
                .build();

        User user = userRepository.findByUsernameOrUserId(username, userId)
                .orElse(null);
        if (user == null) {
            user = userRepository.save(userMapper.userDtoToUser(userDto));
        } else if (StringUtil.isNullOrEmpty(user.getUserId())) {
            user.setUserId(userId);
        }

        TwitchMessageDto twitchMessageDto = TwitchMessageDto.builder()
                .user(userDto)
                .type(MessageType.TEXT)
                .payload(CommandUtil.getPayloadFromMessage(message))
                .status(Status.CREATED)
                .build();

        TwitchMessage twitchMessageFromDto = messageMapper.fromDtoToEntity(twitchMessageDto);
        twitchMessageFromDto.setUser(user);
        TwitchMessage twitchMessage = messageRepository.save(twitchMessageFromDto);

        boolean filterResult = filterTextRouter.routeMessageToFilter(twitchMessageDto);

        twitchMessage.setStatus(filterResult ? Status.BLOCKED : Status.APPROVED);
        log.info("message was sent: {}", twitchMessage);
//        messageRepository.save(twitchMessage);
    }

//    public TwitchMessageDto sendTwitchMessageToMatrix() {
//        TwitchMessage twitchMessage = messageRepository.findFirstByStatusOrderByCreatedAt(Status.APPROVED)
//                .orElse(TwitchMessage.builder()
//                        .payload(new Payload())
//                        .build());
//        TwitchMessageDto messageDto = messageMapper.fromEntityToDto(twitchMessage);
//
//        log.info("Got first twitch message from DB with status APPROVE: {}", messageDto);
//        return messageDto;
//    }

    @Transactional
    public TaskDto getFirstReadyToSendTask() {
        TwitchMessage twitchMessage = messageRepository.findFirstByStatusOrderByCreatedAt(Status.APPROVED)
                .orElse(TwitchMessage.builder()
                        .payload(new Payload())
                        .build());

        TaskDto taskDto = messageMapper.fromTwitchMessageToTaskDto(twitchMessage);
        if (taskDto.getUuid() == null) {
            return taskDto;
        }

        twitchMessage.setStatus(Status.SENT);
        twitchMessage.setAssignedAt(LocalDateTime.now());
//        messageRepository.save(twitchMessage);
        return taskDto;
    }

    @Transactional
    public void completeTask(TaskStatusDto taskStatusDto) {
        TwitchMessage twitchMessageByUuid = messageRepository.findTwitchMessageByUuid(taskStatusDto.getUuid())
                .orElseThrow(() -> new RuntimeException(
                        MessageFormat.format("Unknown task with uuid {0}", taskStatusDto.getUuid())));
        twitchMessageByUuid.setStatus(taskStatusDto.getStatus());
        twitchMessageByUuid.setCompletedAt(LocalDateTime.now());
//        messageRepository.save(twitchMessageByUuid);
    }

    @Transactional
    public void createSystemMessage() {
        if (!online) {
            log.info("Can't schedule system message stream is offline");
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        TwitchMessage lastDoneSystemMessage =
                messageRepository.findFirstByStatusAndTypeOrderByCreatedAtDesc(Status.DONE, MessageType.SYSTEM)
                        .orElse(null);
        TwitchMessage lastApprovedSystemMessage =
                messageRepository.findFirstByStatusAndTypeOrderByCreatedAtDesc(Status.APPROVED, MessageType.SYSTEM)
                        .orElse(null);
        TwitchMessage lastSentSystemMessage =
                messageRepository.findFirstByStatusAndTypeOrderByCreatedAtDesc(Status.SENT, MessageType.SYSTEM)
                        .orElse(null);
        if (lastApprovedSystemMessage != null || lastSentSystemMessage != null) {
            log.info("Approved or Sent system message was generate but not DONE yet, skip system message at {}", now);
        }

        log.info("Last system message: {}", lastDoneSystemMessage);
        int oftenSendSystemMessage =
                propertyService.getPropertyValueByKeyAndConvert(PropertyKey.HOW_OFTEN_SEND_SYSTEM_MESSAGE_BY_MINUTES);

        // С момента старта стрима прошло N минут И
        // еще не было ни одног осообщения ИЛИ
        // сообщение уже было И
        // между тем, когда оно закончилось и сейчас прошло больше N минут
        if (ChronoUnit.MINUTES.between(startTime, now) >= TIME_TO_SEND_MESSAGE &&
                (lastDoneSystemMessage == null ||
                        (lastDoneSystemMessage.getCompletedAt() != null &&
                                ChronoUnit.MINUTES.between(lastDoneSystemMessage.getCompletedAt(), now) >=
                                        oftenSendSystemMessage))) {

            String systemMessage = buildSystemMessage();
            log.info("Creating system message");
            TwitchMessage newTwitchMessage = TwitchMessage.builder()
                    .uuid(UUID.randomUUID())
                    .status(Status.APPROVED)
                    .type(MessageType.SYSTEM)
                    .payload(Payload.builder()
                            .message(systemMessage)
                            .build())
                    .createdAt(now)
                    .build();
            messageRepository.save(newTwitchMessage);
        }

    }

    private String buildSystemMessage() {
        return aiService.generateCallToSubscribe(channelName, streamTitle, streamCategory);
    }
}
