package ru.kirill98.twitch_led.configuration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.exceptions.TelegramApiRequestException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;
import ru.kirill98.twitch_led.manager.TelegramManager;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class TelegramBotRegistrationConfiguration {

    private final TelegramManager telegramManager;

    @Bean
    public TelegramBotsApi telegramBotsApi() throws TelegramApiException {
        return new TelegramBotsApi(DefaultBotSession.class);
    }

    @Bean
    public ApplicationRunner telegramBotRegistrationRunner(TelegramBotsApi telegramBotsApi) {
        return args -> {
            try {
                telegramManager.clearWebhook();
                log.info("Telegram webhook has been cleared");
            } catch (TelegramApiRequestException e) {
                log.warn("Failed to clear Telegram webhook: {}", e.getMessage());
            }
            telegramBotsApi.registerBot(telegramManager);
            log.info("Telegram bot registered: {}", telegramManager.getBotUsername());
        };
    }
}
