package ru.kirill98.twitch_led.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class TaskPayloadDto {
    private String text;
    private String font;
    private String effect;
    private Integer repeatCount;
}
