package ru.kirill98.twitch_led.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.kirill98.twitch_led.entity.TwitchMessage;
import ru.kirill98.twitch_led.enums.MessageType;
import ru.kirill98.twitch_led.enums.MessageStatus;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TwitchMessageRepository extends JpaRepository<TwitchMessage, Long> {

    Optional<TwitchMessage> findTwitchMessageByUuid(UUID uuid);

    Optional<TwitchMessage> findFirstByStatusOrderByCreatedAt(MessageStatus status);

    Optional<TwitchMessage> findFirstByStatusAndTypeOrderByCreatedAtDesc(MessageStatus status, MessageType messageType);

    boolean existsByTypeAndStatusIn(MessageType type, Collection<MessageStatus> statuses);
}
