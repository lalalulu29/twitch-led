package ru.kirill98.twitch_led.service;


import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.kirill98.twitch_led.enums.CustomReward;

@Service
@Slf4j
public class RewardService {

    private final LedService ledService;

    public RewardService(LedService ledService) {
        this.ledService = ledService;
    }

    public void rewardRouter(CustomReward reward, String message, String userLogin, String userId) {
        log.info("routing reward: {}", reward);
        switch (reward) {
            case LED: {
                sendMessageToLed(message, userLogin, userId);
                break;
            }
            default: {
                throw new IllegalArgumentException("Invalid reward: " + reward);
            }
        }
    }

    private void sendMessageToLed(String message, String userLogin, String userId) {
        log.info("preparing reward to send: {}", message);
        ledService.routeNewMessage(message, userLogin, userId);
    }
}
