package ru.kirill98.twitch_led.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.kirill98.twitch_led.entity.Property;
import ru.kirill98.twitch_led.enums.PropertyKey;

import java.util.Optional;

@Repository
public interface PropertyRepository extends JpaRepository<Property, Integer> {

    Optional<Property> findByKey(PropertyKey key);

}
