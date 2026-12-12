package ru.kirill98.twitch_led.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.kirill98.twitch_led.enums.MessageType;
import ru.kirill98.twitch_led.enums.MessageStatus;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class TwitchMessageDto {

    @Builder.Default
    private UUID uuid = UUID.randomUUID();

    private UserDto user;

    private MessageType type;

    private Payload payload;

    private MessageStatus status;

    @Builder.Default
    @JsonProperty("created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @JsonProperty("assigned_at")
    private LocalDateTime assignedAt;

    @JsonProperty("completed_at")
    private LocalDateTime completedAt;
}
