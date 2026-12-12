package ru.kirill98.twitch_led.mapping;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.kirill98.twitch_led.dto.TaskDto;
import ru.kirill98.twitch_led.dto.TwitchMessageDto;
import ru.kirill98.twitch_led.entity.TwitchMessage;

@Mapper(componentModel = "spring")
public interface TwitchMessageMapper {

    @Mapping(target = "user", source = "user")
    @Mapping(target = "id", ignore = true)
    TwitchMessage fromDtoToEntity(TwitchMessageDto twitchMessageDto);
    TwitchMessageDto fromEntityToDto(TwitchMessage twitchMessage);

    @Mapping(target = "uuid", source = "uuid")
    @Mapping(target = "type", source = "type")
    @Mapping(target = "payload.text", source = "payload.message")
    @Mapping(target = "payload.font", constant = "fonts/10x20.bdf")
    @Mapping(target = "payload.effect", constant = "PER_CHAR_RAINBOW")
    @Mapping(target = "payload.repeatCount", constant = "1")
    TaskDto fromTwitchMessageToTaskDto(TwitchMessage twitchMessage);
}
