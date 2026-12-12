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

        //true если мат
        boolean isMat = aiService.matValidation(textMessage);
        return isMat;
    }

    //TODO: Тут должа вызываться цепочка фильтров,
    // от самых простых, на то, содержится ли в сообщении запрещенные слова
    // до фильтра нейронки, которая гововрит, норм сообщение или нет
    // GPT предлагал сделать множество фильтров, будь то фильтр на рекламу, или на мат.
    // Каждый из которых выставляет оценку, доверяет он или нет, каждый фильтр имеет свой вес
    // И в конце, по сумме всех фильтров, мы решаем, норм этот текст или нет.
    // -
    // Также хотелось бы в бущуем добавить условный рейтинг пользователя, чтобы условных мудаков
    // останавливать еще на начале
    // И также хотелось бы условную админку, в котором можно было бы настраивать весы, лист F слов
    // и явно пропускать или останавливать сообщения.
}
