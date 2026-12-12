package ru.kirill98.twitch_led.manager;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.DefaultAbsSender;
import org.telegram.telegrambots.bots.DefaultBotOptions;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import ru.kirill98.twitch_led.configuration.TelegramConfiguration;

@Component
@Slf4j
public class TelegramSender extends DefaultAbsSender {

    private final TelegramConfiguration telegramConfiguration;

    public TelegramSender(TelegramConfiguration telegramConfiguration) {
        super(new DefaultBotOptions(), telegramConfiguration.getToken());
        this.telegramConfiguration = telegramConfiguration;
    }

    public void sendToChannel(String message) {
        send(telegramConfiguration.getChannelId(), message);
    }


    private void send(String chatId, String message) {
        log.info("Prepared to send next message to telegram: {} ", message);
        try {
            execute(SendMessage.builder()
                    .chatId(chatId)
                    .text(message)
                    .disableWebPagePreview(true)
                    .parseMode("HTML")
                    .build());
        } catch (TelegramApiException e) {
            log.error(e.getMessage());
            throw new RuntimeException(e);
        }

    }
}
