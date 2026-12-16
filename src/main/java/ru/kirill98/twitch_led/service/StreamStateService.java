package ru.kirill98.twitch_led.service;

import org.springframework.stereotype.Service;
import ru.kirill98.twitch_led.dto.StreamState;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Holds the current state of the Twitch stream in a thread-safe way.
 */
@Service
public class StreamStateService {

    private final AtomicReference<StreamState> state = new AtomicReference<>(StreamState.offline(null));

    public StreamState getState() {
        return state.get();
    }

    public boolean isOnline() {
        return state.get().online();
    }

    public void markOnline(String channelName, String title, String category, LocalDateTime startTime) {
        state.set(new StreamState(true, channelName, title, category, startTime));
    }

    public void markOffline(String channelName) {
        state.set(StreamState.offline(channelName));
    }
}
