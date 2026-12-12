package ru.kirill98.twitch_led.health;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import ru.kirill98.twitch_led.configuration.OllamaConfiguration;
import ru.kirill98.twitch_led.dto.OllamaModel;
import ru.kirill98.twitch_led.dto.OllamaTags;

import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class OllamaHealthIndicator implements HealthIndicator {

    private final RestTemplate restTemplate;
    private final OllamaConfiguration ollamaConfiguration;

    @Override
    public @Nullable Health health() {
        String ollamaModelUrl = ollamaConfiguration.getBaseUrl() + "/api/tags";
        OllamaTags ollamaTags;
        try {
            ollamaTags = restTemplate.getForObject(ollamaModelUrl, OllamaTags.class);
        } catch (Exception e) {
            log.warn("Ollama API is not available: {}", e.getMessage());
            return Health.down()
                    .withDetail("reason", "Ollama API is not available")
                    .withDetail("error", String.valueOf(e.getMessage()))
                    .build();
        }

        String model = ollamaConfiguration.getChat().getModel();
        if (ollamaTags == null || ollamaTags.getModels() == null) {
            return Health.down()
                    .withDetail("reason", "Ollama returned no model list")
                    .build();
        }

        List<OllamaModel> ollamaModels = ollamaTags.getModels();
        for (OllamaModel ollamaModel : ollamaModels) {
            if (ollamaModel.getName().equals(model)) {
                return Health.up()
                        .withDetail("model", model)
                        .build();
            }
        }

        return Health.down()
                .withDetail("reason", "Model is not pulled in Ollama")
                .withDetail("model", model)
                .build();
    }
}
