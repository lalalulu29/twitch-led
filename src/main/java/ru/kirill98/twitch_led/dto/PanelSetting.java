package ru.kirill98.twitch_led.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@ToString
public class PanelSetting {
    private Integer rows;
    private Integer cols;
    private Integer chainLength;
    private Integer parallel;
    private String hardwareMapping;
    private Integer gpioSlowdown;
    private Integer brightness;
    private Integer pwmBits;
    private Integer limitRefreshRateHz;
}
