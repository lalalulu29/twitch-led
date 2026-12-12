package ru.kirill98.twitch_led.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PropertyKey {
    // Rows in a single matrix module (usually 32 or 64)
    ROWS(PropertyType.NUMBER),

    // Columns in a single matrix module (usually 32 or 64)
    COLS(PropertyType.NUMBER),

    // Number of modules daisy-chained horizontally
    CHAIN_LENGTH(PropertyType.NUMBER),

    // Number of parallel module chains
    PARALLEL(PropertyType.NUMBER),

    // Hardware mapping of the board/HAT in use (for example adafruit-hat)
    HARDWARE_MAPPING(PropertyType.STRING),

    // GPIO slowdown for stable output (integer, 0+)
    GPIO_SLOWDOWN(PropertyType.NUMBER),

    // Brightness in percent (1..100)
    BRIGHTNESS(PropertyType.NUMBER),

    // PWM bits: color depth vs. CPU load (integer > 0)
    PWM_BITS(PropertyType.NUMBER),

    // Refresh rate limit in Hz (integer > 0)
    LIMIT_REFRESH_RATE_HZ(PropertyType.NUMBER),

    // Delay before the panel polls the runtime status again (ms)
    NEXT_CHECK_DELAY(PropertyType.NUMBER),

    // What the panel shows when there is no stream (see IdleMode)
    IDLE_MODE(PropertyType.STRING),

    // GIF file shown when the idle mode is LOCAL_GIF
    IDLE_GIF_NAME(PropertyType.STRING),

    // How often to show a call to subscribe on the panel during a stream (minutes)
    HOW_OFTEN_SEND_SYSTEM_MESSAGE_BY_MINUTES(PropertyType.NUMBER);


    private final PropertyType type;
}
