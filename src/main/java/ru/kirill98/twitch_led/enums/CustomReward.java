package ru.kirill98.twitch_led.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

@AllArgsConstructor
@Getter
public enum CustomReward {
    LED("LED");

    private final String name;

    /**
     * Finds a reward handled by this service by its title on Twitch.
     * The channel may have other rewards, so an unknown title is not an error.
     */
    public static Optional<CustomReward> fromTitle(String title) {
        return Arrays.stream(values())
                .filter(reward -> reward.name.equals(title))
                .findFirst();
    }
}
