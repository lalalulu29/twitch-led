package ru.kirill98.twitch_led.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import ru.kirill98.twitch_led.enums.PropertyKey;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class PropertyDto {

    @EqualsAndHashCode.Exclude
    private Integer id;

    private PropertyKey key;

    private String value;

    private String description;
}
