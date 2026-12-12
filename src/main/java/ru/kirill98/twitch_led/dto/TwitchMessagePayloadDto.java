package ru.kirill98.twitch_led.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TwitchMessagePayloadDto {
    private String command;
    private String message;
}
