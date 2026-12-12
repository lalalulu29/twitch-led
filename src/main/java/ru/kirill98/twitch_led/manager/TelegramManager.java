package ru.kirill98.twitch_led.manager;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.abilitybots.api.bot.AbilityBot;
import org.telegram.abilitybots.api.objects.Ability;
import org.telegram.abilitybots.api.objects.Locality;
import org.telegram.abilitybots.api.objects.Privacy;
import org.telegram.abilitybots.api.objects.Reply;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import ru.kirill98.twitch_led.configuration.TelegramConfiguration;
import ru.kirill98.twitch_led.service.AiService;
import ru.kirill98.twitch_led.service.TelegramNotificationService;

import java.text.MessageFormat;

import static org.telegram.abilitybots.api.objects.ReplyFlow.ReplyFlowBuilder.STATES;

@Component
@Slf4j
public class TelegramManager extends AbilityBot {

    private final TelegramConfiguration telegramConfiguration;
    private final TelegramSender telegramSender;

    private static final Integer WAITING_FOR_ANNOUNCE_MESSAGE = 1;
    private static final Integer WAITING_FOR_ANNOUNCE_VALIDATION = 2;

    private static final String START_MESSAGE_NOTIFIER = """
            Hello, {0}!
            I am {1}'s Telegram notification bot.
            If you'd like, you can visit <a href="https://www.twitch.tv/{1}">my creator's Twitch channel</a>
            """;

    private static final String UNSUPPORTED_USER_NOTIFIER = """
            Hello, {0}!
            I am {1}'s Telegram notification bot.
            Unfortunately you're not my master.
            My master doesn't allow me to communicate with strangers, sorry.
            """;

    private static final String ANNOUNCE_INVITE_MESSAGE = """
            Hello, {0}!
            Reply to this message in the following format:
                - Sample announcement text
                - Name of the game you want to play
                - Moscow time you plan to stream
            """;

    private static final String REGENERATE_ANNOUNCE_AI_COMMAND = "!";
    private final TelegramNotificationService telegramNotificationService;

    public TelegramManager(TelegramConfiguration telegramConfiguration,
                           TelegramNotificationService telegramNotificationService, TelegramSender telegramSender) {
        super(telegramConfiguration.getToken(), telegramConfiguration.getUsername());
        this.telegramConfiguration = telegramConfiguration;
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
                    String userName = messageContext.user().getUserName();
                    String message = MessageFormat.format(START_MESSAGE_NOTIFIER, userName, telegramConfiguration.getUsername());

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
                        String username = messageContext.user().getUserName();
                        String unsupportedUserMessage = MessageFormat.format(UNSUPPORTED_USER_NOTIFIER, username, telegramConfiguration.getUsername());
                        silent.send(unsupportedUserMessage, chatId);
                        return;
                    }
                    Object currentState = db.getMap(STATES).get(chatId);

                    if (currentState != null) {
                        db.getMap(STATES).remove(chatId);
                        db.<Long, String>getMap("PENDING_ANNOUNCES").remove(chatId);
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
                    String userName = messageContext.user().getUserName();
                    String unsupportedUserMessage = MessageFormat.format(UNSUPPORTED_USER_NOTIFIER, userName, telegramConfiguration.getUsername());
                    Long chatId = messageContext.chatId();
                    if (!isCreator(userId)) {
                        silent.send(unsupportedUserMessage, chatId);
                        return;
                    }
                    String message = MessageFormat.format(ANNOUNCE_INVITE_MESSAGE, userName);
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
            String announceMessageFromAi = telegramNotificationService.sendMessageWithAnnouncement(upd.getMessage().getText());
            silent.send(announceMessageFromAi, chatId);
            db.getMap(STATES).put(chatId, WAITING_FOR_ANNOUNCE_VALIDATION);
            db.<Long, String>getMap("PENDING_ANNOUNCES").put(chatId, announceMessageFromAi);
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
            if ("ok".equalsIgnoreCase(message) || "ок".equalsIgnoreCase(message)) {
                String pendingAnnounce = db.<Long, String>getMap("PENDING_ANNOUNCES").get(chatId);
                telegramSender.sendToChannel(pendingAnnounce);
                db.<Long, String>getMap("PENDING_ANNOUNCES").remove(chatId);
                return;
            } else if (message.startsWith(REGENERATE_ANNOUNCE_AI_COMMAND)) {
                //FIXME: Тут мы должны заново генерировать анонсы
                // НО!
                // 1. Важно скормить системный промпт
                // 2. Важно скормить Старый промпт AI
                // 3. Важно добавить, что нужно поправить
                // 4. Важно добавить из message , что нужно поправить
                return;
            }
            db.getMap(STATES).remove(chatId);

        }, upd -> upd.hasMessage()
                && upd.getMessage().hasText()
                && !upd.getMessage().isCommand()
                && WAITING_FOR_ANNOUNCE_VALIDATION.equals(db.getMap(STATES).get(upd.getMessage().getChatId())));
    }
}
