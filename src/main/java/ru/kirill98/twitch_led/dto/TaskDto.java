package ru.kirill98.twitch_led.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.kirill98.twitch_led.enums.MessageType;

import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class TaskDto {
    private UUID uuid;
    private MessageType type;
    private TaskPayloadDto payload;
}
