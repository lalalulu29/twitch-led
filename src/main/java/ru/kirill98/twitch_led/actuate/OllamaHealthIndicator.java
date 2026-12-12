package ru.kirill98.twitch_led.actuate;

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
public class OllamaHealthIndicator implements HealthIndicator {

    private final RestTemplate restTemplate;
    private final OllamaConfiguration ollamaConfiguration;

    public OllamaHealthIndicator(RestTemplate restTemplate, OllamaConfiguration ollamaConfiguration) {
        this.restTemplate = restTemplate;
        this.ollamaConfiguration = ollamaConfiguration;
    }


    @Override
    public @Nullable Health health() {
        String ollamaModelUrl = ollamaConfiguration.getBaseUrl() + "/api/tags";
        OllamaTags ollamaTags;
        try {
            ollamaTags = restTemplate.getForObject(ollamaModelUrl, OllamaTags.class);
        } catch (Exception e) {
            log.error("Error accessing Ollama API", e);
            return Health.down().build();
        }

        if (ollamaTags == null || ollamaTags.getModels() == null) {
            return Health.down().build();
        }

        List<OllamaModel> ollamaModels = ollamaTags.getModels();
        for (OllamaModel ollamaModel : ollamaModels) {
            if (ollamaModel.getName().equals(ollamaConfiguration.getChat().getModel())) {
                return Health.up().build();
            }
        }

        return Health.down().build();
    }
}
