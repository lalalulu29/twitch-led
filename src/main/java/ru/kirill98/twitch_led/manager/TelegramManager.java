package ru.kirill98.twitch_led.manager;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.abilitybots.api.bot.AbilityBot;
import org.telegram.abilitybots.api.objects.Ability;
import org.telegram.abilitybots.api.objects.Locality;
import org.telegram.abilitybots.api.objects.Privacy;
import org.telegram.abilitybots.api.objects.Reply;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.User;
import ru.kirill98.twitch_led.configuration.TelegramConfiguration;
import ru.kirill98.twitch_led.configuration.TwitchConfiguration;
import ru.kirill98.twitch_led.service.TelegramNotificationService;

import static org.telegram.abilitybots.api.objects.ReplyFlow.ReplyFlowBuilder.STATES;

@Component
@Slf4j
public class TelegramManager extends AbilityBot {

    private final TelegramConfiguration telegramConfiguration;
    private final TwitchConfiguration twitchConfiguration;
    private final TelegramSender telegramSender;
    private final TelegramNotificationService telegramNotificationService;

    private static final Integer WAITING_FOR_ANNOUNCE_MESSAGE = 1;
    private static final Integer WAITING_FOR_ANNOUNCE_VALIDATION = 2;

    private static final String PENDING_ANNOUNCES = "PENDING_ANNOUNCES";

    private static final String START_MESSAGE_NOTIFIER = """
            Hello, %1$s!
            I am %2$s's Telegram notification bot.
            If you'd like, you can visit <a href="https://www.twitch.tv/%2$s">my creator's Twitch channel</a>
            """;

    private static final String UNSUPPORTED_USER_NOTIFIER = """
            Hello, %1$s!
            I am %2$s's Telegram notification bot.
            Unfortunately you're not my master.
            My master doesn't allow me to communicate with strangers, sorry.
            """;

    private static final String ANNOUNCE_INVITE_MESSAGE = """
            Hello, %s!
            Reply to this message in the following format:
                - Sample announcement text
                - Name of the game you want to play
                - Moscow time you plan to stream
            """;

    private static final String ANNOUNCE_VALIDATION_HINT =
            "Reply \"ok\" to publish this announcement to the channel or /cancel to discard it.";

    public TelegramManager(TelegramConfiguration telegramConfiguration,
                           TwitchConfiguration twitchConfiguration,
                           TelegramNotificationService telegramNotificationService,
                           TelegramSender telegramSender) {
        super(telegramConfiguration.getToken(), telegramConfiguration.getUsername());
        this.telegramConfiguration = telegramConfiguration;
        this.twitchConfiguration = twitchConfiguration;
        this.telegramNotificationService = telegramNotificationService;
        this.telegramSender = telegramSender;
    }

    @Override
    public long creatorId() {
        return Long.parseLong(telegramConfiguration.getCreatorId());
    }

    public Ability start() {
        return Ability.builder()
                .name("start")
                .info("Запуск бота")
                .locality(Locality.ALL)
                .privacy(Privacy.PUBLIC)
                .action(messageContext -> {
                    Long chatId = messageContext.chatId();
                    String message = START_MESSAGE_NOTIFIER.formatted(
                            displayName(messageContext.user()), twitchConfiguration.getChannelName());

                    silent.execute(SendMessage.builder()
                            .chatId(chatId.toString())
                            .text(message)
                            .disableWebPagePreview(true)
                            .parseMode("HTML")
                            .build());
                })
                .build();
    }

    public Ability cancel() {
        return Ability.builder()
                .name("cancel")
                .info("Отменить текущее действие")
                .locality(Locality.ALL)
                .privacy(Privacy.CREATOR)
                .action(messageContext -> {
                    log.info("Call cancel");
                    Long userId = messageContext.user().getId();
                    Long chatId = messageContext.chatId();

                    if (!isCreator(userId)) {
                        silent.send(unsupportedUserMessage(messageContext.user()), chatId);
                        return;
                    }
                    Object currentState = db.getMap(STATES).get(chatId);

                    if (currentState != null) {
                        db.getMap(STATES).remove(chatId);
                        db.<Long, String>getMap(PENDING_ANNOUNCES).remove(chatId);
                        silent.send("Your action has been canceled.", chatId);
                    } else {
                        silent.send("There is nothing to cancel.", chatId);
                    }
                })
                .build();
    }

    public Ability generateAnnounce() {
        return Ability.builder()
                .name("generateannounce")
                .info("Сгенерировать аннонс стрима")
                .locality(Locality.ALL)
                .privacy(Privacy.CREATOR)
                .action(messageContext -> {
                    Long userId = messageContext.user().getId();
                    Long chatId = messageContext.chatId();
                    if (!isCreator(userId)) {
                        silent.send(unsupportedUserMessage(messageContext.user()), chatId);
                        return;
                    }
                    String message = ANNOUNCE_INVITE_MESSAGE.formatted(displayName(messageContext.user()));
                    silent.send(message, chatId);
                    db.getMap(STATES).put(chatId, WAITING_FOR_ANNOUNCE_MESSAGE);
                })
                .build();
    }

    public Reply replyToAnnounceMessage() {
        return Reply.of((bot, upd) -> {
            Long chatId = upd.getMessage().getChatId();
            log.info("db state in replyToAnnounceMessage: {}", db.getMap(STATES).get(chatId));

            silent.send("LLM started generate your announce message", chatId);
            String announceMessageFromAi;
            try {
                announceMessageFromAi = telegramNotificationService.sendMessageWithAnnouncement(upd.getMessage().getText());
            } catch (RuntimeException e) {
                log.error("Failed to generate an announcement", e);
                silent.send("Failed to generate the announcement. Send the notes again or /cancel.", chatId);
                return;
            }
            silent.send(announceMessageFromAi, chatId);
            silent.send(ANNOUNCE_VALIDATION_HINT, chatId);
            db.getMap(STATES).put(chatId, WAITING_FOR_ANNOUNCE_VALIDATION);
            db.<Long, String>getMap(PENDING_ANNOUNCES).put(chatId, announceMessageFromAi);
        }, upd -> upd.hasMessage()
                && upd.getMessage().hasText()
                && !upd.getMessage().isCommand()
                && WAITING_FOR_ANNOUNCE_MESSAGE.equals(db.getMap(STATES).get(upd.getMessage().getChatId())));
    }

    public Reply validateAnnounceMessage() {
        return Reply.of((bot, upd) -> {
            String message = upd.getMessage().getText();
            Long chatId = upd.getMessage().getChatId();
            log.info("db state in validateAnnounceMessage: {}", db.getMap(STATES).get(chatId));

            log.info("Got next message: {}", message);
            if (!"ok".equalsIgnoreCase(message.strip()) && !"ок".equalsIgnoreCase(message.strip())) {
                silent.send(ANNOUNCE_VALIDATION_HINT, chatId);
                return;
            }

            String pendingAnnounce = db.<Long, String>getMap(PENDING_ANNOUNCES).remove(chatId);
            db.getMap(STATES).remove(chatId);
            if (pendingAnnounce == null) {
                silent.send("There is no announcement to publish. Start again with /generateannounce.", chatId);
                return;
            }
            try {
                telegramSender.sendToChannel(pendingAnnounce);
                silent.send("The announcement has been published.", chatId);
            } catch (RuntimeException e) {
                log.error("Failed to publish the announcement", e);
                silent.send("Failed to publish the announcement. Start again with /generateannounce.", chatId);
            }
        }, upd -> upd.hasMessage()
                && upd.getMessage().hasText()
                && !upd.getMessage().isCommand()
                && WAITING_FOR_ANNOUNCE_VALIDATION.equals(db.getMap(STATES).get(upd.getMessage().getChatId())));
    }

    private String unsupportedUserMessage(User user) {
        return UNSUPPORTED_USER_NOTIFIER.formatted(displayName(user), twitchConfiguration.getChannelName());
    }

    private static String displayName(User user) {
        return user.getUserName() != null ? user.getUserName() : user.getFirstName();
    }
}
