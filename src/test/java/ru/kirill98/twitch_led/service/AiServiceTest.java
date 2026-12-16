package ru.kirill98.twitch_led.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.kirill98.twitch_led.configuration.BeanConfiguration;
import ru.kirill98.twitch_led.dto.ModerationVerdict;
import ru.kirill98.twitch_led.exception.AiResponseException;
import ru.kirill98.twitch_led.manager.AiManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiServiceTest {

    @Mock
    private AiManager aiManager;

    private AiService aiService() {
        return new AiService(aiManager, new BeanConfiguration().objectMapper());
    }

    @Test
    void parsesValidVerdict() {
        ModerationVerdict verdict = aiService().parseVerdict("""
                {"blocked": true, "reason": "Advertising.", "confidence": 0.98}
                """);

        assertThat(verdict.getBlocked()).isTrue();
        assertThat(verdict.getReason()).isEqualTo("Advertising.");
        assertThat(verdict.getConfidence()).isEqualTo(0.98);
    }

    @Test
    void extractsVerdictFromSurroundingText() {
        ModerationVerdict verdict = aiService().parseVerdict("""
                Here is my answer:
                ```json
                {"blocked": false, "reason": "Clean reaction.", "confidence": 0.99}
                ```
                """);

        assertThat(verdict.getBlocked()).isFalse();
    }

    @Test
    void ignoresUnknownFields() {
        ModerationVerdict verdict = aiService().parseVerdict("""
                {"blocked": false, "category": "none"}
                """);

        assertThat(verdict.getBlocked()).isFalse();
    }

    @Test
    void rejectsBrokenJson() {
        assertThatThrownBy(() -> aiService().parseVerdict("{\"blocked\": tru"))
                .isInstanceOf(AiResponseException.class);
    }

    @Test
    void rejectsAnswerWithoutJson() {
        assertThatThrownBy(() -> aiService().parseVerdict("I cannot answer that"))
                .isInstanceOf(AiResponseException.class);
    }

    @Test
    void rejectsVerdictWithoutBlockedField() {
        assertThatThrownBy(() -> aiService().parseVerdict("{\"reason\": \"no decision\"}"))
                .isInstanceOf(AiResponseException.class)
                .hasMessageContaining("blocked");
    }

    @Test
    void moderateReturnsBlockedFlag() {
        when(aiManager.moderate("buy crypto at xyz.com"))
                .thenReturn("{\"blocked\": true, \"reason\": \"Ad.\", \"confidence\": 0.99}");

        assertThat(aiService().moderate("buy crypto at xyz.com")).isTrue();
    }
}
