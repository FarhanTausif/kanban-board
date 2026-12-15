package com.example.kanban.controller;

import com.example.kanban.dto.BoardResponse;
import com.example.kanban.dto.TaskResponse;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.model.Priority;
import com.example.kanban.model.WorkflowState;
import com.example.kanban.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BoardController.class)
class BoardControllerTest {

    private static final UUID PROJECT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID TASK_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final Instant UPDATED_AT = Instant.parse("2026-02-02T10:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @Test
    void getBoardReturnsEveryColumnWithItsTasks() throws Exception {
        Map<WorkflowState, List<TaskResponse>> columns = emptyColumns();
        columns.get(WorkflowState.BACKLOG).add(new TaskResponse(TASK_ID, PROJECT_ID, 1, "KAN-1",
                "Write the API", "Done", WorkflowState.BACKLOG, Priority.HIGH, 0, UPDATED_AT));
        when(taskService.getBoard(PROJECT_ID)).thenReturn(new BoardResponse(PROJECT_ID, "KAN", "Demo", columns));

        mockMvc.perform(get("/api/v1/projects/{projectId}/board", PROJECT_ID))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.projectId").value(PROJECT_ID.toString()))
                .andExpect(jsonPath("$.projectPrefix").value("KAN"))
                .andExpect(jsonPath("$.projectName").value("Demo"))
                .andExpect(jsonPath("$.columns.BACKLOG", hasSize(1)))
                .andExpect(jsonPath("$.columns.BACKLOG[0].ticketKey").value("KAN-1"))
                .andExpect(jsonPath("$.columns.BACKLOG[0].title").value("Write the API"))
                .andExpect(jsonPath("$.columns.BACKLOG[0].priority").value("HIGH"))
                .andExpect(jsonPath("$.columns.IN_PROGRESS", hasSize(0)))
                .andExpect(jsonPath("$.columns.REVIEW", hasSize(0)))
                .andExpect(jsonPath("$.columns.DONE", hasSize(0)));
    }

    @Test
    void getBoardReturnsNotFoundProblemWhenProjectIsMissing() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenThrow(new ProjectNotFoundException(PROJECT_ID));

        mockMvc.perform(get("/api/v1/projects/{projectId}/board", PROJECT_ID))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/not-found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.instance").value("/api/v1/projects/" + PROJECT_ID + "/board"));
    }

    private static Map<WorkflowState, List<TaskResponse>> emptyColumns() {
        Map<WorkflowState, List<TaskResponse>> columns = new EnumMap<>(WorkflowState.class);
        for (WorkflowState state : WorkflowState.values()) {
            columns.put(state, new ArrayList<>());
        }
        return columns;
    }
}
