package ru.kirill98.twitch_led.manager;

import com.github.philippheuer.credentialmanager.domain.OAuth2Credential;
import com.github.twitch4j.TwitchClient;
import com.github.twitch4j.TwitchClientBuilder;
import com.github.twitch4j.events.ChannelGoLiveEvent;
import com.github.twitch4j.events.ChannelGoOfflineEvent;
import com.github.twitch4j.eventsub.condition.ChannelPointsCustomRewardRedemptionAddCondition;
import com.github.twitch4j.eventsub.events.CustomRewardRedemptionAddEvent;
import com.github.twitch4j.eventsub.socket.events.EventSocketSubscriptionFailureEvent;
import com.github.twitch4j.eventsub.socket.events.EventSocketSubscriptionSuccessEvent;
import com.github.twitch4j.eventsub.subscriptions.SubscriptionTypes;
import com.github.twitch4j.helix.domain.Stream;
import com.github.twitch4j.helix.domain.StreamList;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.kirill98.twitch_led.configuration.TwitchConfiguration;
import ru.kirill98.twitch_led.enums.CustomReward;
import ru.kirill98.twitch_led.service.LedService;
import ru.kirill98.twitch_led.service.RewardService;
import ru.kirill98.twitch_led.service.TelegramNotificationService;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
public class TwitchBotManager {

    private final TwitchConfiguration twitchConfiguration;
    private final TelegramNotificationService telegramNotificationService;
    private final LedService ledService;
    private final RewardService rewardService;

    private TwitchClient twitchClient;

    public TwitchBotManager(TwitchConfiguration twitchConfiguration,
                            TelegramNotificationService telegramNotificationService, LedService ledService,
                            RewardService rewardService) {
        this.twitchConfiguration = twitchConfiguration;
        this.telegramNotificationService = telegramNotificationService;
        this.ledService = ledService;
        this.rewardService = rewardService;
    }

    @PostConstruct
    private void configureTwitchBot() {
        String channelName = twitchConfiguration.getChannelName();
        OAuth2Credential credential = new OAuth2Credential(
                "twitch",
                twitchConfiguration.getAccessToken());
        credential.setRefreshToken(twitchConfiguration.getRefreshToken());

        twitchClient = TwitchClientBuilder.builder()
                .withClientId(twitchConfiguration.getClientId())
                .withDefaultAuthToken(credential)
                .withChatAccount(credential)
                .withEnableChat(true)
                .withEnableHelix(true)
                .withEnableEventSocket(true)
                .build();

        twitchClient.getChat().joinChannel(channelName);
        ledService.setChannelName(channelName);

        String broadcasterUserId = twitchClient.getHelix()
                .getUsers(credential.getAccessToken(), null, List.of(channelName))
                .execute()
                .getUsers()
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Twitch channel not found: " + channelName))
                .getId();

        eventSocketSubSuccessAction();
        eventSocketSubFailureAction();

        ChannelPointsCustomRewardRedemptionAddCondition redemptionCondition =
                ChannelPointsCustomRewardRedemptionAddCondition.builder()
                        .broadcasterUserId(broadcasterUserId)
                        .build();

        twitchClient.getEventSocket().register(
                SubscriptionTypes.CHANNEL_POINTS_CUSTOM_REWARD_REDEMPTION_ADD,
                redemptionCondition
        );
        twitchClient.getEventSocket().connect();

        twitchClient.getClientHelper().enableStreamEventListener(twitchConfiguration.getChannelName());

        channelGoLiveAction();
        channelGoOfflineAction();
        customRewardRedemptionAddAction();

        streamStatusActualizer(credential.getAccessToken(), twitchConfiguration.getChannelName());
    }

    private void eventSocketSubFailureAction() {
        twitchClient.getEventManager().onEvent(EventSocketSubscriptionFailureEvent.class, event ->
                log.warn("EventSub subscription failed: {}", event.getSubscription().getRawType(), event.getError()));
    }

    private void eventSocketSubSuccessAction() {
        twitchClient.getEventManager().onEvent(EventSocketSubscriptionSuccessEvent.class, event ->
                log.info("EventSub subscription registered: {}", event.getSubscription().getRawType()));
    }

    private void customRewardRedemptionAddAction() {
        twitchClient.getEventManager().onEvent(CustomRewardRedemptionAddEvent.class, channelRewardEvent -> {
            String title = channelRewardEvent.getReward().getTitle();
            Optional<CustomReward> reward = CustomReward.fromTitle(title);
            if (reward.isEmpty()) {
                log.debug("Skip reward \"{}\": it is not handled by this service", title);
                return;
            }
            CustomReward rewardTitle = reward.get();
            String userName = channelRewardEvent.getUserName();
            String userId = channelRewardEvent.getUserId();
            String userInput = channelRewardEvent.getUserInput(); // если требовался ввод текста
            log.info("Redeemed: {} by {} (input: {})", rewardTitle, userName, userInput);
            rewardService.handleReward(rewardTitle, userInput, userName, userId);
        });
    }

    private void channelGoOfflineAction() {
        twitchClient.getEventManager().onEvent(ChannelGoOfflineEvent.class, channelGoOfflineEvent -> {
            ledService.setOnline(false);
            log.info("The stream is offline!");
        });
    }

    private void channelGoLiveAction() {
        twitchClient.getEventManager().onEvent(ChannelGoLiveEvent.class, channelGoLiveEvent -> {
            String category = channelGoLiveEvent.getStream().getGameName();
            String title = channelGoLiveEvent.getStream().getTitle();

            ledService.setOnline(true);
            ledService.setStartTime(toLocalStartTime(channelGoLiveEvent.getStream()));
            ledService.setStreamCategory(category);
            ledService.setStreamTitle(title);

            log.info("The stream with title \"{}\" for the category \"{}\" has started!", title, category);
            telegramNotificationService.sendMessageAboutStreamIsStart(title, category,
                    twitchConfiguration.getChannelName());
        });
    }

    private void streamStatusActualizer(String accessToken, String channelName) {
        //Получить мой стрим, как сущность, со статусом (начали или нет), если начали, то время, название стрима, игра
        StreamList myStream = twitchClient.getHelix().getStreams(
                        accessToken,
                        null, null,   // пагинация (after/before) — не нужна
                        1,            // limit
                        null, null,   // gameIds, languages
                        null,         // userIds
                        List.of(channelName))  // userLogins)
                .execute();

        if (myStream.getStreams().isEmpty()) {
            log.info("Stream is offline!");
            ledService.setOnline(false);
            return;
        }

        Stream stream = myStream.getStreams().getFirst();
        log.info("Stream is online: {}", stream);

        ledService.setOnline(true);
        ledService.setChannelName(channelName);
        ledService.setStreamCategory(stream.getGameName());
        ledService.setStreamTitle(stream.getTitle());
        ledService.setStartTime(toLocalStartTime(stream));
    }

    /**
     * Twitch reports the real stream start time; using it keeps the "N minutes after start"
     * logic correct after an application restart in the middle of a stream.
     */
    private static LocalDateTime toLocalStartTime(Stream stream) {
        Instant startedAt = stream.getStartedAtInstant();
        if (startedAt == null) {
            return LocalDateTime.now();
        }
        return LocalDateTime.ofInstant(startedAt, ZoneId.systemDefault());
    }
}
