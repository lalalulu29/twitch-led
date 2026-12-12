package ru.kirill98.twitch_led.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.kirill98.twitch_led.dto.ModerationVerdict;
import ru.kirill98.twitch_led.exception.AiResponseException;
import ru.kirill98.twitch_led.manager.AiManager;

import java.text.MessageFormat;

@Service
@Slf4j
@RequiredArgsConstructor
public class AiService {

    private final AiManager aiManager;
    private final ObjectMapper objectMapper;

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

    /**
     * Asks the LLM whether a viewer message must be blocked.
     *
     * @return true if the message must not be shown on the panel
     * @throws AiResponseException if the model answer is not a valid verdict
     */
    public boolean moderate(String message) {
        String answer = aiManager.moderate(message);
        log.debug("Raw moderation answer: {}", answer);
        ModerationVerdict verdict = parseVerdict(answer);
        log.debug("Moderation verdict: {}", verdict);
        return verdict.getBlocked();
    }

    /**
     * Parses the JSON verdict. Small models sometimes wrap the JSON in extra text or
     * a markdown code block, so the outermost JSON object is extracted first.
     */
    ModerationVerdict parseVerdict(String answer) {
        if (answer == null) {
            throw new AiResponseException("Moderation answer is empty");
        }
        int start = answer.indexOf('{');
        int end = answer.lastIndexOf('}');
        if (start < 0 || end < start) {
            throw new AiResponseException("Moderation answer contains no JSON object: " + answer);
        }

        ModerationVerdict verdict;
        try {
            verdict = objectMapper.readValue(answer.substring(start, end + 1), ModerationVerdict.class);
        } catch (JsonProcessingException e) {
            throw new AiResponseException("Cannot parse moderation verdict: " + answer, e);
        }
        if (verdict.getBlocked() == null) {
            throw new AiResponseException("Moderation verdict has no \"blocked\" field: " + answer);
        }
        return verdict;
    }

    public String generateStreamAnnounce(String message) {
        return aiManager.announceGenerate(message);
    }
}
