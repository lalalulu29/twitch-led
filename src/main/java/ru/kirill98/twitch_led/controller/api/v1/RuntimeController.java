package ru.kirill98.twitch_led.controller.api.v1;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.kirill98.twitch_led.dto.RuntimeDto;
import ru.kirill98.twitch_led.service.RuntimeService;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class RuntimeController {

    private final RuntimeService runtimeService;

    @GetMapping("/runtime")
    public ResponseEntity<RuntimeDto> runtimeStatus() {
        RuntimeDto runtimeDto = runtimeService.buildRuntimeStatus();
        log.debug("Runtime status: {}", runtimeDto);
        return ResponseEntity
                .ok(runtimeDto);
    }
}
