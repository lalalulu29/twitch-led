package ru.kirill98.twitch_led.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.kirill98.twitch_led.dto.PanelSetting;
import ru.kirill98.twitch_led.dto.RuntimeDto;
import ru.kirill98.twitch_led.enums.IdleMode;
import ru.kirill98.twitch_led.enums.PropertyKey;

@Service
@AllArgsConstructor
@Slf4j
public class RuntimeService {

    private final PropertyService propertyService;
    private final LedService ledService;

    public RuntimeDto buildRuntimeStatus() {
        PanelSetting panel = PanelSetting.builder()
                .rows(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.ROWS))
                .cols(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.COLS))
                .chainLength(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.CHAIN_LENGTH))
                .parallel(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.PARALLEL))
                .hardwareMapping(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.HARDWARE_MAPPING))
                .gpioSlowdown(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.GPIO_SLOWDOWN))
                .brightness(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.BRIGHTNESS))
                .pwmBits(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.PWM_BITS))
                .limitRefreshRateHz(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.LIMIT_REFRESH_RATE_HZ))
                .build();

        return RuntimeDto.builder()
                .active(ledService.isOnline())
                .nextCheckInMs(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.NEXT_CHECK_DELAY))
                .idleMode(IdleMode.valueOf(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.IDLE_MOD)))
                .idleGifName(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.IDLE_GIF_NAME))
                .panel(panel)
                .build();
    }
}
