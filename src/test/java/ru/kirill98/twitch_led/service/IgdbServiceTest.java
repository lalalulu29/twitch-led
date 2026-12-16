package ru.kirill98.twitch_led.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IgdbServiceTest {

    @Test
    void escapesQuotesAndBackslashesInSearchQuery() {
        assertThat(IgdbService.escape("Tom Clancy's \"The Division\" \\ 2"))
                .isEqualTo("Tom Clancy's \\\"The Division\\\" \\\\ 2");
    }
}
