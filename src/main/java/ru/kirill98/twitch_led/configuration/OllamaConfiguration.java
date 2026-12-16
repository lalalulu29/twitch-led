package ru.kirill98.twitch_led.configuration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties("spring.ai.ollama")
public class OllamaConfiguration {
    private String baseUrl;
    private Chat chat = new Chat();

    @Data
    public static class Chat {
        private String model;
    }
}
