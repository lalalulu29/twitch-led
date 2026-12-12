package ru.kirill98.twitch_led.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.kirill98.twitch_led.configuration.TwitchConfiguration;
import ru.kirill98.twitch_led.dto.IgdbGameInfo;
import ru.kirill98.twitch_led.dto.IgdbGenre;
import ru.kirill98.twitch_led.dto.IgdbTheme;
import ru.kirill98.twitch_led.manager.TelegramSender;

import java.text.MessageFormat;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
public class TelegramNotificationService {
    private static final String TWITCH_URL = "https://www.twitch.tv/";
    private static final String STREAM_URL_PLACEHOLDER = "STREAM_URL";

    private final TwitchConfiguration twitchConfiguration;
    private final AiService aiService;
    private final IgdbService igdbService;
    private final TelegramSender telegramSender;

    public TelegramNotificationService(AiService aiService,
                                       IgdbService igdbService,
                                       TwitchConfiguration twitchConfiguration,
                                       TelegramSender telegramSender) {
        this.aiService = aiService;
        this.igdbService = igdbService;
        this.twitchConfiguration = twitchConfiguration;
        this.telegramSender = telegramSender;
    }

    public void sendMessageAboutStreamIsStart(String title, String category, String channelName) {
        log.info("search game info by game category: {}", category);
        IgdbGameInfo gameInfo = findGameInfo(category);
        if (gameInfo == null) {
            gameInfo = IgdbGameInfo.builder()
                    .name(category)
                    .genres(List.of(new IgdbGenre("unknown")))
                    .themes(List.of(new IgdbTheme("unknown")))
                    .summary("unknown")
                    .build();
        }

        String streamInvitationUserTemplate = """
                === FACTS ===
                Stream title: {0}
                Game: {1}
                Genres: {2}
                Themes: {3}
                Summary: {4}
                === END FACTS ===
                
                Angle for this announcement: {5}
                
                Write the announcement now.
                """;

        List<String> angles = List.of(
                "intrigue the reader with a question",
                "start with the mood or atmosphere of the game",
                "focus on inviting people to hang out in chat",
                "be playful and slightly dramatic",
                "keep it short and punchy, like a quick heads-up",
                "hint at what might go wrong on stream tonight"
        );

        String streamInvitationUser = MessageFormat.format(
                streamInvitationUserTemplate,
                title,
                gameInfo.getName(),
                joinNames(gameInfo.getGenres(), IgdbGenre::getName),
                joinNames(gameInfo.getThemes(), IgdbTheme::getName),
                gameInfo.getSummary(),
                angles.get(ThreadLocalRandom.current().nextInt(angles.size()))
        );
        String streamInvitationMessage = aiService.generateStreamInvitation(streamInvitationUser);

        String readyToSendToTelegramStreamInvitationMessageTemplate = """
                {0}
                👉 https://www.twitch.tv/{1}
                """;

        telegramSender.sendToChannel(
                MessageFormat.format(readyToSendToTelegramStreamInvitationMessageTemplate, streamInvitationMessage,
                        channelName));
    }

    public String sendMessageWithAnnouncement(String announceMessage) {
        String announceGenerateUserTemplate = """
                === NOTES ===
                {0}
                === END ===
                Stream URL: https://www.twitch.tv/{1}
                Write the announcement now.
                """;
        String streamUrl = TWITCH_URL + twitchConfiguration.getChannelName();
        String announceMessageFromAi =
                aiService.generateStreamAnnounce(MessageFormat.format(announceGenerateUserTemplate, announceMessage,
                        twitchConfiguration.getChannelName()))
                        // the prompt asks the model to leave this placeholder in the link
                        .replace(STREAM_URL_PLACEHOLDER, streamUrl);

        String readyToSendToTelegramStreamAnnouncementTemplate = """
                {0}

                👉 https://www.twitch.tv/{1}
                """;

        return MessageFormat.format(readyToSendToTelegramStreamAnnouncementTemplate,
                announceMessageFromAi,
                twitchConfiguration.getChannelName());
    }

    private IgdbGameInfo findGameInfo(String gameName) {
        try {
            IgdbGameInfo gameInfo = igdbService.getGameInfoByGameName(gameName);
            if (gameInfo == null) {
                log.info("Game \"{}\" was not found in IGDB, announcing it as an unknown game", gameName);
            }
            return gameInfo;
        } catch (RuntimeException e) {
            log.warn("IGDB is unavailable, announcing \"{}\" as an unknown game", gameName, e);
            return null;
        }
    }

    private static <T> String joinNames(List<T> items, Function<T, String> nameExtractor) {
        if (items == null || items.isEmpty()) {
            return "";
        }
        return items.stream()
                .map(nameExtractor)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(", "));
    }
}
