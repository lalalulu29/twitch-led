package ru.kirill98.twitch_led.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MatValidationResult {
    private Boolean blocked;
    private String reason;
    private Double confidence;
}
