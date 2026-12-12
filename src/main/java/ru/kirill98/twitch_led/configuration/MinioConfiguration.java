package ru.kirill98.twitch_led.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties("minio")
public class MinioConfiguration {
    private String endpoint;
    private String login;
    private String password;
}
