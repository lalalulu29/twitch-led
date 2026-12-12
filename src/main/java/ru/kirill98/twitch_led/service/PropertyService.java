package ru.kirill98.twitch_led.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.kirill98.twitch_led.dto.PropertyDto;
import ru.kirill98.twitch_led.entity.Property;
import ru.kirill98.twitch_led.enums.PropertyKey;
import ru.kirill98.twitch_led.mapping.PropertyMapper;
import ru.kirill98.twitch_led.repository.PropertyRepository;

import java.util.Map;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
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

        PropertyDto propertyDto = populateProperties().get(propertyKey);
        if (propertyDto.getValue() == null) {
            return null;
        }
        return conversionService.convert(propertyDto.getValue(), t);
    }

    private Map<PropertyKey, PropertyDto> populateProperties() {
        return propertyRepository.findAll().stream()
                .map(propertyMapper::fromEntityToDto)
                .collect(Collectors.toMap(PropertyDto::getKey, propertyDto -> propertyDto));
    }

    @Transactional
    public void setPropertyValueByKey(PropertyKey propertyKey, String value) {
        Property property = propertyRepository.findByKey(propertyKey).orElse(null);
        if (property == null) {
            throw new RuntimeException("Property not found!");
        }
        property.setValue(value);
    }


}
