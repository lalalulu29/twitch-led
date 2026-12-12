package ru.kirill98.twitch_led.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
public class IgdbGameInfo {
    private Long id;

    @JsonProperty("first_release_date")
    private Long firstReleaseDate;

    private List<IgdbGenre> genres;
    private String name;
    private String summary;
    private List<IgdbTheme> themes;
}
