package ru.kirill98.twitch_led.manager;

import com.github.philippheuer.credentialmanager.domain.OAuth2Credential;
import com.github.twitch4j.TwitchClient;
import com.github.twitch4j.TwitchClientBuilder;
import com.github.twitch4j.chat.events.channel.ChannelMessageEvent;
import com.github.twitch4j.events.ChannelGoLiveEvent;
import com.github.twitch4j.events.ChannelGoOfflineEvent;
import com.github.twitch4j.eventsub.condition.ChannelPointsCustomRewardRedemptionAddCondition;
import com.github.twitch4j.eventsub.events.CustomRewardRedemptionAddEvent;
import com.github.twitch4j.eventsub.socket.events.EventSocketSubscriptionFailureEvent;
import com.github.twitch4j.eventsub.socket.events.EventSocketSubscriptionSuccessEvent;
import com.github.twitch4j.eventsub.subscriptions.SubscriptionTypes;
import com.github.twitch4j.helix.domain.InboundFollow;
import com.github.twitch4j.helix.domain.InboundFollowers;
import com.github.twitch4j.helix.domain.Stream;
import com.github.twitch4j.helix.domain.StreamList;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.kirill98.twitch_led.configuration.TwitchConfiguration;
import ru.kirill98.twitch_led.enums.CustomReward;
import ru.kirill98.twitch_led.exception.GeneratePayloadException;
import ru.kirill98.twitch_led.service.LedService;
import ru.kirill98.twitch_led.service.RewardService;
import ru.kirill98.twitch_led.service.TelegramNotificationService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
        String channelName = twitchConfiguration.getCanalName();
        OAuth2Credential credential = new OAuth2Credential(
                "twitch",
                twitchConfiguration.getAccessToken());
        credential.setRefreshToken(twitchConfiguration.getRefreshToken());

        twitchClient = TwitchClientBuilder.builder()
                .withClientId(twitchConfiguration.getClientId())
//                .withClientSecret(twitchConfiguration.getClientSecret())
                .withDefaultAuthToken(credential)
                .withChatAccount(credential)
                .withEnableChat(true)
//                .withEnablePubSub(true)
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

        twitchClient.getClientHelper().enableStreamEventListener(twitchConfiguration.getCanalName());

        //FIXME: Нужно будет вернуть, когда починю баг, что каждое сообщение - это сообщение на ленту.
//        channelMessageAction();
        channelGoLiveAction();
        channelGoOfflineAction();
        customRewardRedemptionAddAction();

        streamStatusActualizer(credential.getAccessToken(), twitchConfiguration.getCanalName());

        getFollowers(credential.getAccessToken(), broadcasterUserId);


        //TODO: Смотреть подарки канала
        // Так понимаю кто их тратит
        // Нужно добавить permit для докена channel:read:redemptions (проблемы с PubSub)
//        twitchClient.getPubSub().listenForChannelPointsRedemptionEvents(credential, twitchConfiguration.getCanalName());
//        twitchClient.getEventManager().onEvent(RewardRedeemedEvent.class, event -> {
//            String text = event.getRedemption().getUserInput();
//            System.out.println("Channel Point Reward: " + text);
//        });

        //TODO: Получить всех фоловеров
//         Нужно добавить к токену moderator:read:followers (похоже это те, что платно подписываются)
//        twitchClient.getClientHelper().enableFollowEventListener(twitchConfiguration.getCanalName());

        //TODO: В теории тригер на фоловеров ?
//        twitchClient.getEventManager().onEvent(FollowingEvent.class, followingEvent -> {
//            log.info("You have a new follower: {}", followingEvent.getData().getDisplayName());
//        });
//
//        InboundFollowers inboundFollowers = twitchClient.getHelix().getChannelFollowers(twitchConfiguration.getAccessToken(),
//                twitchConfiguration.getClientId(), null, null, null).execute();
//
//        log.info("You have {} followers", inboundFollowers.getTotal());
//
//        inboundFollowers.getFollows().forEach(follow -> {
//            System.out.println(follow.getUserName());
//        });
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
            CustomReward rewardTitle = CustomReward.valueOf(channelRewardEvent.getReward().getTitle());
            String userName = channelRewardEvent.getUserName();
            String userId = channelRewardEvent.getUserId();
            String userInput = channelRewardEvent.getUserInput(); // если требовался ввод текста
            log.info("Redeemed: {} by {} (input: {})", rewardTitle, userName, userInput);
            rewardService.rewardRouter(rewardTitle, userInput, userName, userId);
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
            ledService.setStartTime(LocalDateTime.now());
            ledService.setStreamCategory(category);
            ledService.setStreamTitle(title);

            log.info("The stream with title \"{}\" for the category \"{}\" has started!", title, category);
            telegramNotificationService.sendMessageAboutStreamIsStart(title, category,
                    twitchConfiguration.getCanalName());
        });
    }

    //FIXME: Сейчас костыль, что любое сообщение считается командой на led матрицу,
    // только если это не Reward, но reward и так выведется, просто через другое место.
    // КРч нужно прекращать писать код ночью, когда голова не варит.
    // А то получается чертье что.
    // Пока отключу этот обработчик. Так как мы не поддерживаем никакие команды через !
    private void channelMessageAction() {
        twitchClient.getEventManager().onEvent(ChannelMessageEvent.class, event -> {
            if (event.getCustomRewardId().isPresent()) {
                return;
            }

            String message = event.getMessage().strip();
            String user = event.getUser().getName();
            String userId = event.getUser().getId();

            try {
                ledService.routeNewMessage(message, user, userId);
            } catch (GeneratePayloadException ex) {
                log.info("Message: \"{}\" was a wrong command or not a command", message);
            }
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
        ledService.setStartTime(LocalDateTime.now());
    }

    // channel:read:subscriptions - платные
    // moderator:read:followers - бесплатыне
    // FIXME: Пока что метод ничего не возвращает. Но уже из него можно получить всех бесплатных подписчиков
    private void getFollowers(String accessToken, String broadcasterUserId) {
        List<InboundFollow> follows = new ArrayList<>();

        String cursor = null;
        do {
            InboundFollowers followers = twitchClient.getHelix().getChannelFollowers(accessToken, broadcasterUserId, null, 100, cursor).execute();
            cursor = followers.getPagination().getCursor();

            follows.addAll(followers.getFollows());
        } while (cursor != null);


    }

}
//TODO:
// Что если, допустим, при включении стрима, на LED панель будет отправляться сигнал
// что начался стрим, и она будет переходить в режим стрима
// а когда стрим офф - наоборот, в режим повседневный (который включает в себя, допустим, время,
// или погоду, или что нибудь еще).
// -
// Также можно было бы написать придолежине под ios для конролирования всего этого.
// В обычном режиме конролировать информацию, что выводится на панель, допустим.
// В а режиме стрима контролировать какие сообщения выводятся, весы для принятия решения (почему бы и нет)
// какие то сообщения блокировать. Или может загружать или менять картинки на опредленнную сумму валюты.
// -
// Также можно было бы добавить в систему и в приложение аналитику. Типо кто и когда и сколько и как часто отправлял
// сообщени. Возможно на оснвое рейтинга решать выводить или не выводить сообшение человека.
// -
// А что если прямо через приложение, допустим, менять настрйоки ленты, типо яркости, или картинки, или частоты обновления?
// -
// Ну и самое очивидное, прикрутить телегу к системе, и отправлять оповщение в мой тг канал, что стрим запущен, и я уже проверил,
// что можно подтянуть имя стрима и игру. Вау! Сколько всего можно наавтоматизировать!
