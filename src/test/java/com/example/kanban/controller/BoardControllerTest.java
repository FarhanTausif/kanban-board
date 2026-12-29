package com.example.kanban.controller;

import com.example.kanban.dto.BoardColumnResponse;
import com.example.kanban.dto.BoardResponse;
import com.example.kanban.dto.TaskResponse;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.model.Priority;
import com.example.kanban.model.TaskType;
import com.example.kanban.service.AccountService;
import com.example.kanban.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BoardController.class)
@AutoConfigureMockMvc(addFilters = false)
class BoardControllerTest {

    private static final UUID PROJECT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID TASK_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID BACKLOG_STATE_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID IN_PROGRESS_STATE_ID = UUID.fromString("66666666-6666-6666-6666-666666666666");
    private static final UUID ASSIGNEE_ID = UUID.fromString("99999999-9999-9999-9999-999999999999");
    private static final UUID REPORTER_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final Instant UPDATED_AT = Instant.parse("2026-02-02T10:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private AccountService accountService;

    @Test
    void getBoardReturnsOrderedColumnsWithTheirTasks() throws Exception {
        TaskResponse task = new TaskResponse(TASK_ID, PROJECT_ID, 1, "KAN-1", "Write the API", "Done",
                TaskType.STORY, 3, BACKLOG_STATE_ID, "Backlog", Priority.HIGH, 0, ASSIGNEE_ID,
                REPORTER_ID, null, UPDATED_AT);
        List<BoardColumnResponse> columns = List.of(
                new BoardColumnResponse(BACKLOG_STATE_ID, "Backlog", 0, List.of(task)),
                new BoardColumnResponse(IN_PROGRESS_STATE_ID, "In Progress", 1, List.of()));
        when(taskService.getBoard(PROJECT_ID)).thenReturn(new BoardResponse(PROJECT_ID, "KAN", "Demo", columns));

        mockMvc.perform(get("/api/v1/projects/{projectId}/board", PROJECT_ID))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.projectId").value(PROJECT_ID.toString()))
                .andExpect(jsonPath("$.projectPrefix").value("KAN"))
                .andExpect(jsonPath("$.projectName").value("Demo"))
                .andExpect(jsonPath("$.columns", hasSize(2)))
                .andExpect(jsonPath("$.columns[0].stateId").value(BACKLOG_STATE_ID.toString()))
                .andExpect(jsonPath("$.columns[0].stateName").value("Backlog"))
                .andExpect(jsonPath("$.columns[0].position").value(0))
                .andExpect(jsonPath("$.columns[0].tasks", hasSize(1)))
                .andExpect(jsonPath("$.columns[0].tasks[0].ticketKey").value("KAN-1"))
                .andExpect(jsonPath("$.columns[0].tasks[0].stateId").value(BACKLOG_STATE_ID.toString()))
                .andExpect(jsonPath("$.columns[0].tasks[0].stateName").value("Backlog"))
                .andExpect(jsonPath("$.columns[0].tasks[0].title").value("Write the API"))
                .andExpect(jsonPath("$.columns[0].tasks[0].type").value("STORY"))
                .andExpect(jsonPath("$.columns[0].tasks[0].storyPoints").value(3))
                .andExpect(jsonPath("$.columns[0].tasks[0].assigneeId").value(ASSIGNEE_ID.toString()))
                .andExpect(jsonPath("$.columns[0].tasks[0].reporterId").value(REPORTER_ID.toString()))
                .andExpect(jsonPath("$.columns[0].tasks[0].priority").value("HIGH"))
                .andExpect(jsonPath("$.columns[1].stateName").value("In Progress"))
                .andExpect(jsonPath("$.columns[1].tasks", hasSize(0)));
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
}
