package ru.kirill98.twitch_led.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.kirill98.twitch_led.enums.IdleMode;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class RuntimeDto {
    private Boolean active;
    private Integer nextCheckInMs;
    private IdleMode idleMode;
    private String idleGifName;
    private PanelSetting panel;
}
