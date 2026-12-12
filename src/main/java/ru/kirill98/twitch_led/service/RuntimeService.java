package ru.kirill98.twitch_led.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.kirill98.twitch_led.dto.PanelSetting;
import ru.kirill98.twitch_led.dto.RuntimeDto;
import ru.kirill98.twitch_led.enums.IdleMode;
import ru.kirill98.twitch_led.enums.PropertyKey;

@Service
@RequiredArgsConstructor
@Slf4j
public class RuntimeService {

    private static final IdleMode DEFAULT_IDLE_MODE = IdleMode.BLACK;

    private final PropertyService propertyService;
    private final StreamStateService streamStateService;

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
                .active(streamStateService.isOnline())
                .nextCheckInMs(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.NEXT_CHECK_DELAY))
                .idleMode(resolveIdleMode(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.IDLE_MODE)))
                .idleGifName(propertyService.getPropertyValueByKeyAndConvert(PropertyKey.IDLE_GIF_NAME))
                .panel(panel)
                .build();
    }

    private static IdleMode resolveIdleMode(String value) {
        if (value != null) {
            try {
                return IdleMode.valueOf(value.strip());
            } catch (IllegalArgumentException e) {
                // fall through to the default below
            }
        }
        log.warn("Unknown idle mode \"{}\" in properties, falling back to {}", value, DEFAULT_IDLE_MODE);
        return DEFAULT_IDLE_MODE;
    }
}
