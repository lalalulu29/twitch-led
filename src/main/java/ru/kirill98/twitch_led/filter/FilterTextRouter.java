package ru.kirill98.twitch_led.filter;

import org.springframework.stereotype.Component;
import ru.kirill98.twitch_led.dto.TwitchMessageDto;
import ru.kirill98.twitch_led.service.AiService;

@Component
public class FilterTextRouter {

    private final AiService aiService;

    public FilterTextRouter(AiService aiService) {
        this.aiService = aiService;
    }

    public boolean routeMessageToFilter(TwitchMessageDto message) {
        String textMessage = message.getPayload().getMessage();

        return aiService.matValidation(textMessage);
    }
}
