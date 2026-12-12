package ru.kirill98.twitch_led.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Service;
import ru.kirill98.twitch_led.dto.PropertyDto;
import ru.kirill98.twitch_led.enums.PropertyKey;
import ru.kirill98.twitch_led.mapping.PropertyMapper;
import ru.kirill98.twitch_led.repository.PropertyRepository;

@Service
@RequiredArgsConstructor
@Slf4j
public class PropertyService {

    private final PropertyRepository propertyRepository;
    private final PropertyMapper propertyMapper;
    private final ConversionService conversionService;

    public <T> T getPropertyValueByKeyAndConvert(PropertyKey propertyKey) {
        switch (propertyKey.getType()) {
            case BOOLEAN -> {
                return (T) convertPropertyToType(propertyKey, Boolean.class);
            }
            case STRING -> {
                return (T) convertPropertyToType(propertyKey, String.class);
            }
            case NUMBER -> {
                return (T) convertPropertyToType(propertyKey, Integer.class);
            }
        }
        throw new RuntimeException("Undefined type of property!");
    }

    private <T> T convertPropertyToType(PropertyKey propertyKey, Class<T> t) {
        PropertyDto propertyDto = propertyRepository.findByKey(propertyKey)
                .map(propertyMapper::fromEntityToDto)
                .orElseThrow(() -> new IllegalStateException("Property " + propertyKey + " not found"));
        if (propertyDto.getValue() == null) {
            return null;
        }
        return conversionService.convert(propertyDto.getValue(), t);
    }
}
