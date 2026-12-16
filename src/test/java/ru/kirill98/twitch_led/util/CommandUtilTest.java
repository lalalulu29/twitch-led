package ru.kirill98.twitch_led.util;

import org.junit.jupiter.api.Test;
import ru.kirill98.twitch_led.dto.Payload;

import static org.assertj.core.api.Assertions.assertThat;

class CommandUtilTest {

    @Test
    void stripsLedCommandPrefix() {
        Payload payload = CommandUtil.getPayloadFromMessage("!led hello chat");

        assertThat(payload.getCommand()).isEqualTo("!led");
        assertThat(payload.getMessage()).isEqualTo("hello chat");
    }

    @Test
    void recognisesCommandInAnyCase() {
        Payload payload = CommandUtil.getPayloadFromMessage("!LED Hello");

        assertThat(payload.getCommand()).isEqualTo("!led");
        assertThat(payload.getMessage()).isEqualTo("Hello");
    }

    @Test
    void trimsSpacesAfterCommand() {
        Payload payload = CommandUtil.getPayloadFromMessage("!led    spaced out   ");

        assertThat(payload.getMessage()).isEqualTo("spaced out");
    }

    @Test
    void keepsMessageWithoutCommandAsIs() {
        Payload payload = CommandUtil.getPayloadFromMessage("just a message");

        assertThat(payload.getCommand()).isNull();
        assertThat(payload.getMessage()).isEqualTo("just a message");
    }
}
