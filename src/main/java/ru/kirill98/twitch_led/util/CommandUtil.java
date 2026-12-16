package ru.kirill98.twitch_led.util;

import lombok.extern.slf4j.Slf4j;
import ru.kirill98.twitch_led.dto.Payload;
import ru.kirill98.twitch_led.enums.Command;

@Slf4j
public class CommandUtil {

    public static Payload getPayloadFromMessage(String message) {
        Payload payload = new Payload();
        String command = null;
        for (Command value : Command.values()) {
            if (message.toLowerCase().startsWith(value.getCommand())) {
                command = value.getCommand();
            }
        }

        String text = (command == null) ? message : message.substring(command.length()).trim();

        payload.setCommand(command);
        payload.setMessage(text);
        return payload;
    }
}
