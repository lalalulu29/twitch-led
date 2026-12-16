package ru.kirill98.twitch_led.mapping;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.kirill98.twitch_led.dto.TaskDto;
import ru.kirill98.twitch_led.dto.TwitchMessageDto;
import ru.kirill98.twitch_led.entity.TwitchMessage;

@Mapper(componentModel = "spring")
public interface TwitchMessageMapper {

    // How the panel renders a message: a BDF font available on the panel, a text effect and repeat count
    String DEFAULT_FONT = "fonts/10x20.bdf";
    String DEFAULT_EFFECT = "PER_CHAR_RAINBOW";
    String DEFAULT_REPEAT_COUNT = "1";

    @Mapping(target = "user", source = "user")
    @Mapping(target = "id", ignore = true)
    TwitchMessage fromDtoToEntity(TwitchMessageDto twitchMessageDto);

    @Mapping(target = "uuid", source = "uuid")
    @Mapping(target = "type", source = "type")
    @Mapping(target = "payload.text", source = "payload.message")
    @Mapping(target = "payload.font", constant = DEFAULT_FONT)
    @Mapping(target = "payload.effect", constant = DEFAULT_EFFECT)
    @Mapping(target = "payload.repeatCount", constant = DEFAULT_REPEAT_COUNT)
    TaskDto fromTwitchMessageToTaskDto(TwitchMessage twitchMessage);
}
