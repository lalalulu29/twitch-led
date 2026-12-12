package ru.kirill98.twitch_led.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PropertyKey {
    // Количество строк в одном модуле матрицы (обычно 32 или 64)
    ROWS(PropertyType.NUMBER),

    // Количество столбцов в одном модуле матрицы (обычно 32 или 64)
    COLS(PropertyType.NUMBER),

    // Число модулей, соединенных последовательно по горизонтали
    CHAIN_LENGTH(PropertyType.NUMBER),

    // Число параллельных цепочек модулей
    PARALLEL(PropertyType.NUMBER),

    // Аппаратный маппинг для конкретной платы/хаба (например adafruit-hat)
    HARDWARE_MAPPING(PropertyType.STRING),

    // Замедление GPIO для стабильности (целое, 0+)
    GPIO_SLOWDOWN(PropertyType.NUMBER),

    // Яркость в процентах (1..100)
    BRIGHTNESS(PropertyType.NUMBER),

    // Глубина PWM (качество/нагрузка, целое > 0)
    PWM_BITS(PropertyType.NUMBER),

    // Ограничение частоты обновления (целое > 0)
    LIMIT_REFRESH_RATE_HZ(PropertyType.NUMBER),

    // Активен ли режим стрима
//    IS_ACTIVE(PropertyType.BOOLEAN),

    // Ожидание до следующего запроса статуса (в мс)
    NEXT_CHECK_DELAY(PropertyType.NUMBER),

    // Что отображать в режиме ожидания
    IDLE_MOD(PropertyType.STRING),

    // Имя файла, что следует выводить в idle mode = GIF
    IDLE_GIF_NAME(PropertyType.STRING),

    // Как часто отправлять системное сообщение на LED панель
    HOW_OFTEN_SEND_SYSTEM_MESSAGE_BY_MINUTES(PropertyType.NUMBER);


    private final PropertyType type;
}
