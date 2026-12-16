package ru.kirill98.twitch_led.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum Command {
    LED("!led");

    private final String command;
}
