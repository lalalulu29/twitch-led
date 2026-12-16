package ru.kirill98.twitch_led.filter;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.kirill98.twitch_led.dto.TwitchMessageDto;
import ru.kirill98.twitch_led.service.AiService;

@Component
@RequiredArgsConstructor
public class ModerationFilter {

    private final AiService aiService;

    public boolean isBlocked(TwitchMessageDto message) {
        String textMessage = message.getPayload().getMessage();

        return aiService.moderate(textMessage);
    }
}
