package ru.kirill98.twitch_led.dto;

import java.time.LocalDateTime;

/**
 * Immutable snapshot of the stream state. It is written by Twitch event threads
 * and read by the scheduler and the REST API, so it is always replaced as a whole.
 */
public record StreamState(boolean online,
                          String channelName,
                          String title,
                          String category,
                          LocalDateTime startTime) {

    public static StreamState offline(String channelName) {
        return new StreamState(false, channelName, null, null, null);
    }
}
