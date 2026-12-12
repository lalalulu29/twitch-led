package ru.kirill98.twitch_led.util;

import lombok.extern.slf4j.Slf4j;
import ru.kirill98.twitch_led.dto.TwitchMessagePayloadDto;
import ru.kirill98.twitch_led.enums.Command;
import ru.kirill98.twitch_led.exception.GeneratePayloadException;

import java.util.Arrays;

@Slf4j
public class CommandUtil {

    public static TwitchMessagePayloadDto getPayloadFromMessage(String message) {
        TwitchMessagePayloadDto twitchMessagePayloadDto = new TwitchMessagePayloadDto();
        String command = null;
        for (Command value : Command.values()) {
            if (message.toLowerCase().startsWith(value.getCommand())) {
                command = value.getCommand();
            }
        }

        String text = (command == null) ? message : message.substring(command.length()).trim();

        twitchMessagePayloadDto.setCommand(command);
        twitchMessagePayloadDto.setMessage(text);
        return twitchMessagePayloadDto;
    }
}
