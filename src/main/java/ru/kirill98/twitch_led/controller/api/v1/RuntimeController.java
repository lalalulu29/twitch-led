package ru.kirill98.twitch_led.controller.api.v1;


import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.kirill98.twitch_led.dto.RuntimeDto;
import ru.kirill98.twitch_led.service.RuntimeService;

@Slf4j
@RestController
@AllArgsConstructor
@RequestMapping("/api/v1")
public class RuntimeController {

    private final RuntimeService runtimeService;

    @GetMapping("/runtime")
    public ResponseEntity<RuntimeDto> runtimeStatus() {
        log.info("Got request on runtime status");
        RuntimeDto runtimeDto = runtimeService.buildRuntimeStatus();
        log.info("Runtime status: {}", runtimeDto);
        return ResponseEntity
                .ok(runtimeDto);
    }
}
