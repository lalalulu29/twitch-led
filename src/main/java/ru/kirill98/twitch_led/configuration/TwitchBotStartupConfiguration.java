package ru.kirill98.twitch_led.configuration;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.kirill98.twitch_led.manager.TwitchBotManager;

@Configuration
@RequiredArgsConstructor
public class TwitchBotStartupConfiguration {

    private final TwitchBotManager twitchBotManager;

    @Bean
    public ApplicationRunner twitchBotStartupRunner() {
        return args -> twitchBotManager.start();
    }
}
