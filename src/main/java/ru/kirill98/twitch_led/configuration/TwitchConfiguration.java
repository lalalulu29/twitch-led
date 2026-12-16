package ru.kirill98.twitch_led.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties("twitch")
@Data
public class TwitchConfiguration {
    private String clientId;
    private String accessToken;
    private String refreshToken;
    private String channelName;
}
