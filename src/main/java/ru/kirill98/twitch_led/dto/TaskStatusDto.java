package ru.kirill98.twitch_led.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.kirill98.twitch_led.enums.MessageStatus;

import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class TaskStatusDto {
    private UUID uuid;
    private MessageStatus status;
    private String errorCode;
    private String errorMessage;
}
