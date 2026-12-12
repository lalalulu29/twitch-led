package ru.kirill98.twitch_led.service;

import com.github.twitch4j.TwitchClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import ru.kirill98.twitch_led.configuration.TwitchConfiguration;
import ru.kirill98.twitch_led.dto.IgdbGameInfo;

import java.util.Comparator;
import java.util.List;

@Service
@Slf4j
public class IgdbService {

    private final RestTemplate restTemplate;
    private final TwitchConfiguration twitchConfiguration;

    private static final String BASE_URL = "https://api.igdb.com/v4/games";

    public IgdbService(RestTemplate restTemplate, TwitchConfiguration twitchConfiguration) {
        this.restTemplate = restTemplate;
        this.twitchConfiguration = twitchConfiguration;
    }

    public IgdbGameInfo getGameInfoByGameName(String gameName) {
        log.info("Trying get game by game name: {}", gameName);
        String requestQuery = "search \"" + gameName + "\"; fields name,first_release_date,summary,genres.name,themes.name; limit 5;";
        List<IgdbGameInfo> igdbGameInfos = prepareWebRequest(requestQuery);
        log.info("Got game info by name: {}", igdbGameInfos);
        if (igdbGameInfos.isEmpty()) {
            return null;
        }
        return igdbGameInfos.stream()
                .sorted(Comparator.comparing(
                        IgdbGameInfo::getFirstReleaseDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList()
                .getFirst();
    }

    private List<IgdbGameInfo> prepareWebRequest(String query) {
        HttpHeaders headers = new HttpHeaders();
        headers.add("Client-ID", twitchConfiguration.getClientId());
        headers.setBearerAuth(twitchConfiguration.getAccessToken());
        headers.setContentType(MediaType.TEXT_PLAIN);

        HttpEntity<String> request = new HttpEntity<>(query, headers);

        ResponseEntity<List<IgdbGameInfo>> response;
        try {
            response = restTemplate.exchange(BASE_URL, HttpMethod.POST, request, new ParameterizedTypeReference<>() {});
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw new RuntimeException(e);
        }

        return response.getBody();
    }
}
