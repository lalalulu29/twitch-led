package ru.kirill98.twitch_led.mapping;

import org.mapstruct.Mapper;
import ru.kirill98.twitch_led.dto.PropertyDto;
import ru.kirill98.twitch_led.entity.Property;

@Mapper(componentModel = "spring")
public interface PropertyMapper {

    Property fromDtoToEntity(PropertyDto propertyDto);

    PropertyDto fromEntityToDto(Property property);
}
