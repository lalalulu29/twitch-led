package ru.kirill98.twitch_led.controller.api.v1;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.kirill98.twitch_led.dto.TaskDto;
import ru.kirill98.twitch_led.dto.TaskPayloadDto;
import ru.kirill98.twitch_led.dto.TaskStatusDto;
import ru.kirill98.twitch_led.enums.MessageType;
import ru.kirill98.twitch_led.exception.InvalidTaskStatusException;
import ru.kirill98.twitch_led.exception.TaskNotFoundException;
import ru.kirill98.twitch_led.service.LedService;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
class TaskControllerTest {

    private static final UUID TASK_UUID = UUID.fromString("7f1c2d3e-4b5a-4c6d-8e9f-0a1b2c3d4e5f");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LedService ledService;

    @Test
    void returnsNextTask() throws Exception {
        TaskDto task = new TaskDto(TASK_UUID, MessageType.TEXT,
                new TaskPayloadDto("Hello, stream!", "fonts/10x20.bdf", "PER_CHAR_RAINBOW", 1));
        when(ledService.getFirstReadyToSendTask()).thenReturn(Optional.of(task));

        mockMvc.perform(get("/api/v1/tasks/next"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.uuid").value(TASK_UUID.toString()))
                .andExpect(jsonPath("$.type").value("TEXT"))
                .andExpect(jsonPath("$.payload.text").value("Hello, stream!"))
                .andExpect(jsonPath("$.payload.repeatCount").value(1));
    }

    @Test
    void returnsNoContentWhenQueueIsEmpty() throws Exception {
        when(ledService.getFirstReadyToSendTask()).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/tasks/next"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    void acceptsTaskResult() throws Exception {
        mockMvc.perform(post("/api/v1/tasks/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"uuid": "%s", "status": "DONE"}
                                """.formatted(TASK_UUID)))
                .andExpect(status().isOk());

        verify(ledService).completeTask(argThat(dto ->
                TASK_UUID.equals(dto.getUuid()) && dto.getStatus().name().equals("DONE")));
    }

    @Test
    void returnsNotFoundForUnknownTask() throws Exception {
        doThrow(new TaskNotFoundException(TASK_UUID)).when(ledService).completeTask(any(TaskStatusDto.class));

        mockMvc.perform(post("/api/v1/tasks/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"uuid": "%s", "status": "DONE"}
                                """.formatted(TASK_UUID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Unknown task with uuid " + TASK_UUID));
    }

    @Test
    void returnsBadRequestForUnsupportedStatus() throws Exception {
        doThrow(new InvalidTaskStatusException("Unsupported task status APPROVED"))
                .when(ledService).completeTask(any(TaskStatusDto.class));

        mockMvc.perform(post("/api/v1/tasks/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"uuid": "%s", "status": "APPROVED"}
                                """.formatted(TASK_UUID)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }
}
