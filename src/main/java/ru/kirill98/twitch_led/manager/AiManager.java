package ru.kirill98.twitch_led.manager;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.ThinkingTagCleaner;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.stereotype.Component;
import ru.kirill98.twitch_led.ai.AiConstants;

@Component
@Slf4j
public class AiManager {

    private final ChatClient chatClient;

    private final ThinkingTagCleaner thinkingTagCleaner = ThinkingTagCleaner.builder()
            .addPattern("(?s)^.*?</think>\\s*")
            .build();

    public AiManager(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public String streamInvitation(String message) {
        return sendMessageWithoutThinking(message,
                AiConstants.STREAM_INVITATION_TEMPERATURE,
                AiConstants.STREAM_INVITATION_TOP_P,
                AiConstants.STREAM_INVITATION_TOP_K,
                AiConstants.STREAM_INVITATION_REPEAT_PENALTY,
                AiConstants.STREAM_INVITATION_PROMPT);
    }

    public String callToSubscribe(String message) {
        return sendMessageWithoutThinking(message,
                AiConstants.CALL_SUBSCRIBE_TEMPERATURE,
                AiConstants.CALL_SUBSCRIBE_TOP_P,
                AiConstants.CALL_SUBSCRIBE_TOP_K,
                AiConstants.CALL_SUBSCRIBE_REPEAT_PENALTY,
                AiConstants.CALL_SUBSCRIBE_PROMPT);
    }

    public String matValidation(String message) {
        return sendMessageWithoutThinking(message,
                AiConstants.MAT_VALIDATION_TEMPERATURE,
                AiConstants.MAT_VALIDATION_TOP_P,
                AiConstants.MAT_VALIDATION_TOP_K,
                AiConstants.MAT_VALIDATION_REPEAT_PENALTY,
                AiConstants.MAT_VALIDATION_PROMPT);
    }

    public String announceGenerate(String message) {
        return sendMessageWithThinking(message,
                AiConstants.ANNOUNCE_GENERATE_TEMPERATURE,
                AiConstants.ANNOUNCE_GENERATE_TOP_P,
                AiConstants.ANNOUNCE_GENERATE_TOP_K,
                AiConstants.ANNOUNCE_GENERATE_REPEAT_PENALTY,
                AiConstants.ANNOUNCE_GENERATE_PROMPT);
    }

    private String sendMessageWithoutThinking(String message, double temperature, double topP, int topK, double repeatPenalty, String prompt) {
        String content =  chatClient.prompt()
                .user(message)
                .options(OllamaChatOptions.builder()
                        .temperature(temperature)
                        .topP(topP)
                        .topK(topK)
                        .repeatPenalty(repeatPenalty)
                        .disableThinking())
                .system(prompt)
                .call()
                .content();

        return thinkingTagCleaner.clean(content);
    }

    private String sendMessageWithThinking(String message, double temperature, double topP, int topK, double repeatPenalty, String prompt) {
        String content = chatClient.prompt()
                .user(message)
                .options(OllamaChatOptions.builder()
                        .temperature(temperature)
                        .topP(topP)
                        .topK(topK)
                        .repeatPenalty(repeatPenalty)
                        .enableThinking())
                .system(prompt)
                .call()
                .content();
        log.info("Got raw message {}", content);

        if (StringUtils.isEmpty(content)) {
            log.info("Got empty message. Trying generate new answer again.");
            sendMessageWithThinking(message, temperature, topP, topK, repeatPenalty, prompt);
        }
        return thinkingTagCleaner.clean(content);
    }
}
