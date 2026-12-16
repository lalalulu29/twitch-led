package ru.kirill98.twitch_led.exception;

import java.util.UUID;

public class TaskNotFoundException extends RuntimeException {
    public TaskNotFoundException(UUID uuid) {
        super("Unknown task with uuid " + uuid);
    }
}
