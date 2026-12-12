package ru.kirill98.twitch_led.exception;

public class AiResponseException extends RuntimeException {
    public AiResponseException(String message) {
        super(message);
    }
}
