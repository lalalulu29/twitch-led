package ru.kirill98.twitch_led.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.kirill98.twitch_led.entity.TwitchMessage;

@Repository
public interface TwitchMessageRepository extends JpaRepository<TwitchMessage, Long> {
}
