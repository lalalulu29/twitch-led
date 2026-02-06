package ru.kirill98.twitch_led.manager;

import com.github.philippheuer.credentialmanager.domain.OAuth2Credential;
import com.github.twitch4j.TwitchClient;
import com.github.twitch4j.TwitchClientBuilder;
import com.github.twitch4j.chat.events.channel.ChannelMessageEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.kirill98.twitch_led.configuration.TwitchConfiguration;
import ru.kirill98.twitch_led.entity.Payload;
import ru.kirill98.twitch_led.entity.TwitchMessage;
import ru.kirill98.twitch_led.enums.MessageType;
import ru.kirill98.twitch_led.enums.Status;
import ru.kirill98.twitch_led.repository.TwitchMessageRepository;

import java.time.LocalDateTime;


@Component
//@NoArgsConstructor
//@AllArgsConstructor
@Slf4j
public class TwitchBotManager {

    private final TwitchConfiguration twitchConfiguration;
    private final TwitchMessageRepository twitchMessageRepository;

    public TwitchBotManager(TwitchConfiguration twitchConfiguration, TwitchMessageRepository twitchMessageRepository) {
        this.twitchConfiguration = twitchConfiguration;
        this.twitchMessageRepository = twitchMessageRepository;

        configureTwitchBot();
    }


    private void configureTwitchBot() {
        OAuth2Credential credential = new OAuth2Credential(
                "twitch",
                "oauth:" + twitchConfiguration.getClientSecret()
        );

        TwitchClient twitchClient = TwitchClientBuilder.builder()
                .withEnableChat(true)
                .withChatAccount(credential)
                .build();

        twitchClient.getChat().joinChannel(twitchConfiguration.getCanalName());


        twitchClient.getEventManager().onEvent(ChannelMessageEvent.class, event -> {
            String message = event.getMessage();
            String user = event.getUser().getName();

            Payload payload = new Payload(message);
            TwitchMessage twitchMessage = new TwitchMessage(null, user, MessageType.TEXT, payload, Status.CREATED, LocalDateTime.now(), null, null);
            twitchMessageRepository.save(twitchMessage);
        });
    }
}
