package ru.kirill98.twitch_led.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties("telegram")
public class TelegramConfiguration {
    private String token;
    private String username;
    private String creatorId;
    private String channelId;
}
