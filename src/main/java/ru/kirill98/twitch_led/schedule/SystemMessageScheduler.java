package ru.kirill98.twitch_led.schedule;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.kirill98.twitch_led.service.LedService;

@Component
@Slf4j
public class SystemMessageScheduler {

    private final LedService ledService;

    public SystemMessageScheduler(LedService ledService) {
        this.ledService = ledService;
    }

    @Scheduled(cron = "${schedule.cron}")
    public void sendSystemMessageToLedPanel() {
        log.debug("Checking whether a system message is due");
        ledService.createSystemMessage();
    }
}
