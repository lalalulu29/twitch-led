package ru.kirill98.twitch_led.controller;

import lombok.SneakyThrows;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.kirill98.twitch_led.manager.MinioManager;
import ru.kirill98.twitch_led.service.IgdbService;
import ru.kirill98.twitch_led.service.LedService;
import ru.kirill98.twitch_led.service.TelegramNotificationService;

/**
 * На данный момент это просто класс для тестирования функционала перед добавлением в программу
 */
@RestController
//@AllArgsConstructor
@RequestMapping("/api/v1/message")
public class MessageController {

    private final LedService messageService;
    private final MinioManager minioManager;
    private final ChatClient chatClient;
    private final LedService ledService;
    private final TelegramNotificationService telegramNotificationService;
    private final IgdbService igdbService;

    public MessageController(LedService messageService,
                             MinioManager minioManager,
                             ChatClient.Builder chatClientBuilder,
                             LedService ledService,
                             TelegramNotificationService telegramNotificationService,
                             IgdbService igdbService) {
        this.messageService = messageService;
        this.minioManager = minioManager;
        this.chatClient = chatClientBuilder
                .defaultOptions(OllamaChatOptions.builder()
                        .disableThinking())
                .build();
        this.ledService = ledService;
        this.telegramNotificationService = telegramNotificationService;
        this.igdbService = igdbService;
    }

    //TODO: Здесь мы должны возвращать самую старую запись из таблицы twitch_message, у которой флаг APPROVE.
    // То есть запись уже прошла валидацию положительно, но еще не была отправлена на ленту.
    // Сразу же после отправки запись помечается как SENT, после получения ответа же мы помечает ее как GOT
    // И когда лента пишет нам, что вывела запись, она помечается как DONE.
    // НО это все можно спроектировать иначе
//    @GetMapping("/new-message")
//    public ResponseEntity<TwitchMessageDto> receiveFirstApproveMessage() {
//        TwitchMessageDto messageDto = messageService.sendTwitchMessageToMatrix();
//        return ResponseEntity.ok(messageDto);
//    }

    @GetMapping("/test_minio")
    @SneakyThrows
    public void testMinio() {
        System.out.println(minioManager.buildImageUrlByName("idle.gif"));
    }

    @GetMapping("/ai")
    @SneakyThrows
    public String ai(@RequestParam String request) {
        return chatClient.prompt()
                .user(request)
                .options(OllamaChatOptions.builder().disableThinking())
                .call()
                .content();
    }

//    @GetMapping("/game_info")
//    @SneakyThrows
//    public void getGameInfo() {
//        256636
//        Fears to Fathom: Ironbark Lookout
//        igdbService.getGameInfoByGameName("Fears to Fathom: Ironbark Lookout");
//        igdbService.getGameInfoByGameId("256636");
//    }

//    @GetMapping("/led")
//    @SneakyThrows
//    public void led() {
//        ledService.setOnline(true);
//        ledService.setStartTime(LocalDateTime.now());
//        ledService.setChanelName("CMEX0H0r");
//        ledService.setStreamTitle("Панидельничный стрим (продолжаю тестировать LED матрицу)");
//        ledService.setStreamCategory("Overwatch");
//        ledService.createSystemMessage();
//        Thread.sleep(60_000L);
//        ledService.setOnline(false);
//    }

//    @GetMapping("telegram")
//    public void telegram() {
//        String title = "Панидельничный стрим (продолжаю тестировать LED матрицу)";
//        String category = "Overwatch";
//        notificationService.sendMessageAboutStreamIsStart(title, category);
//    }
}
