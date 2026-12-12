package ru.kirill98.twitch_led.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.kirill98.twitch_led.dto.ModerationVerdict;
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

    public boolean moderate(String message) {
        ModerationVerdict moderationVerdict;
        String result = aiManager.moderate(message);
        log.debug("Raw moderation answer: {}", result);
        try {
            moderationVerdict = objectMapper.readValue(result, ModerationVerdict.class);
            log.debug("Moderation verdict: {}", moderationVerdict);
        } catch (JsonProcessingException e) {
            log.error("error parsing ModerationVerdict", e);
            throw new AiResponseException("Cannot parse ModerationVerdict: " + e.getMessage());
        }
        return moderationVerdict.getBlocked();
    }

    public String generateStreamAnnounce(String message) {
        return aiManager.announceGenerate(message);
    }
}
