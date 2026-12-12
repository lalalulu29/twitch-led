package ru.kirill98.twitch_led.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.kirill98.twitch_led.dto.MatValidationResult;
import ru.kirill98.twitch_led.exception.AiResponseException;
import ru.kirill98.twitch_led.manager.AiManager;

import java.text.MessageFormat;

@Service
@Slf4j
public class AiService {

    private final AiManager aiManager;
    private final ObjectMapper objectMapper;

    public AiService(AiManager aiManager, ObjectMapper objectMapper) {
        this.aiManager = aiManager;
        this.objectMapper = objectMapper;
    }

    public String generateStreamInvitation(String message) {
        return aiManager.streamInvitation(message);
    }

    public String generateCallToSubscribe(String channelName, String streamTitle, String streamCategory) {
        String systemMessage = """
                Название канала, на который нужно подписаться: {0}
                Тема стрима: {1}
                Текущая игра: {2}
                """;
        String message = MessageFormat.format(systemMessage, channelName, streamTitle, streamCategory);
        return aiManager.callToSubscribe(message);
    }

    //FIXME: Пока нету четкого понимания, что должен возвращать этот метод
    public boolean matValidation(String message) {
        MatValidationResult matValidationResult;
        String result = aiManager.matValidation(message);
        log.info("Raw model response: {}", result);
        try {
            matValidationResult = objectMapper.readValue(result, MatValidationResult.class);
            log.info("MatValidationResult: {}", matValidationResult);
        } catch (JsonProcessingException e) {
            log.error("error parsing MatValidationResult", e);
            throw new AiResponseException("Cannot parse MatValidationResult: " + e.getMessage());
        }
        return matValidationResult.getBlocked();
    }

    public String generateStreamAnnounce(String message) {
        return aiManager.announceGenerate(message);
    }
}
