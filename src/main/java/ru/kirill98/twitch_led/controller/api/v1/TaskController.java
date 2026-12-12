package ru.kirill98.twitch_led.controller.api.v1;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.kirill98.twitch_led.dto.TaskDto;
import ru.kirill98.twitch_led.dto.TaskStatusDto;
import ru.kirill98.twitch_led.service.LedService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/tasks")
@Slf4j
public class TaskController {
    private final LedService messageService;

    @GetMapping("/next")
    public ResponseEntity<TaskDto> getFirstTask(HttpServletRequest request) {
        log.debug("Next task requested by {}", request.getRemoteAddr());
        return messageService.getFirstReadyToSendTask()
                .map(task -> {
                    log.info("Returning next task: {}", task);
                    return ResponseEntity.ok(task);
                })
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/status")
    public ResponseEntity<Void> reportTaskStatus(HttpServletRequest request, @RequestBody TaskStatusDto taskStatusDto) {
        log.info("Task status reported by {}: {}", request.getRemoteAddr(), taskStatusDto);
        messageService.completeTask(taskStatusDto);
        return ResponseEntity.ok().build();
    }
}
