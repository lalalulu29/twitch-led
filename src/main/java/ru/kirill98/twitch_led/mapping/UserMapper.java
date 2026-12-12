package ru.kirill98.twitch_led.mapping;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.kirill98.twitch_led.dto.UserDto;
import ru.kirill98.twitch_led.entity.User;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "id", ignore = true)
    User userDtoToUser(UserDto userDto);

    UserDto userToUserDto(User user);
}
