package ru.kirill98.twitch_led.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.kirill98.twitch_led.entity.TwitchMessage;
import ru.kirill98.twitch_led.enums.MessageType;
import ru.kirill98.twitch_led.enums.Status;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TwitchMessageRepository extends JpaRepository<TwitchMessage, Long> {

    Optional<TwitchMessage> findTwitchMessageByUuid(UUID uuid);

    Optional<TwitchMessage> findFirstByStatusOrderByCreatedAt(Status status);

    Optional<TwitchMessage> findFirstByStatusAndTypeOrderByCreatedAtDesc(Status status, MessageType messageType);

    boolean existsByTypeAndStatusIn(MessageType type, Collection<Status> statuses);
}
