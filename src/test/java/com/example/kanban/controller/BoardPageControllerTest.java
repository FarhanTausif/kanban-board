package com.example.kanban.controller;

import com.example.kanban.dto.BoardColumnResponse;
import com.example.kanban.dto.BoardResponse;
import com.example.kanban.dto.MoveTaskRequest;
import com.example.kanban.dto.TaskRequest;
import com.example.kanban.dto.TaskResponse;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.TaskNotFoundException;
import com.example.kanban.exception.WorkflowStateNotFoundException;
import com.example.kanban.model.Priority;
import com.example.kanban.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(BoardPageController.class)
class BoardPageControllerTest {

    private static final UUID PROJECT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID TASK_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID BACKLOG_STATE_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID IN_PROGRESS_STATE_ID = UUID.fromString("66666666-6666-6666-6666-666666666666");
    private static final UUID REVIEW_STATE_ID = UUID.fromString("77777777-7777-7777-7777-777777777777");
    private static final UUID DONE_STATE_ID = UUID.fromString("88888888-8888-8888-8888-888888888888");
    private static final Instant UPDATED_AT = Instant.parse("2026-02-02T10:30:00Z");
    private static final String BOARD_URL = "/projects/" + PROJECT_ID + "/board";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @Test
    void getBoardRendersEveryColumnWithItsTasks() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith(
                task(TASK_ID, "Write the API", BACKLOG_STATE_ID, "Backlog", Priority.HIGH)));

        mockMvc.perform(get("/projects/{projectId}/board", PROJECT_ID))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(model().attribute("board", notNullValue()))
                .andExpect(model().attributeExists("priorities"))
                .andExpect(content().string(containsString("Demo")))
                .andExpect(content().string(containsString("KAN · Demo")))
                .andExpect(content().string(containsString("Write the API")))
                .andExpect(content().string(containsString("KAN-1")))
                .andExpect(content().string(containsString("priority-HIGH")))
                .andExpect(content().string(containsString("Backlog")))
                .andExpect(content().string(containsString("In Progress")))
                .andExpect(content().string(containsString("name=\"stateId\"")))
                .andExpect(content().string(containsString("value=\"" + BACKLOG_STATE_ID + "\"")))
                .andExpect(content().string(containsString("No tasks in this column.")))
                .andExpect(content().string(containsString("id=\"task-create-modal\"")))
                .andExpect(content().string(containsString("id=\"task-edit-modal\"")));
    }

    @Test
    void createTaskRedirectsToBoard() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/tasks", PROJECT_ID)
                        .param("title", "Write the API")
                        .param("description", "Details")
                        .param("priority", "HIGH"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(BOARD_URL));

        verify(taskService).createTask(eq(PROJECT_ID),
                eq(new TaskRequest("Write the API", "Details", Priority.HIGH)));
    }

    @Test
    void invalidCreateTaskRerendersWithFieldErrorAndOpenCreateModal() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());

        mockMvc.perform(post("/projects/{projectId}/tasks", PROJECT_ID)
                        .param("title", "   ")
                        .param("priority", "MEDIUM"))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("createTaskForm", "title"))
                .andExpect(model().attribute("openTaskModal", "create"))
                .andExpect(content().string(containsString("is-invalid")));

        verify(taskService, never()).createTask(any(), any());
    }

    @Test
    void unknownPriorityRerendersWithFieldErrorAndOpenCreateModal() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());

        mockMvc.perform(post("/projects/{projectId}/tasks", PROJECT_ID)
                        .param("title", "Write the API")
                        .param("priority", "NOPE"))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("createTaskForm", "priority"))
                .andExpect(model().attribute("openTaskModal", "create"))
                .andExpect(content().string(containsString("Choose a priority.")));

        verify(taskService, never()).createTask(any(), any());
    }

    @Test
    void updateTaskRedirectsToBoard() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}", PROJECT_ID, TASK_ID)
                        .param("title", "Renamed")
                        .param("description", "Done")
                        .param("priority", "URGENT"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(BOARD_URL));

        verify(taskService).updateTask(eq(PROJECT_ID), eq(TASK_ID),
                eq(new TaskRequest("Renamed", "Done", Priority.URGENT)));
    }

    @Test
    void invalidUpdateTaskRerendersWithFieldErrorAndOpenEditModal() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());

        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}", PROJECT_ID, TASK_ID)
                        .param("title", "")
                        .param("priority", "URGENT"))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("editTaskForm", "title"))
                .andExpect(model().attribute("openTaskModal", "edit"))
                .andExpect(model().attribute("editingTaskId", TASK_ID));

        verify(taskService, never()).updateTask(any(), any(), any());
    }

    @Test
    void moveTaskRedirectsToBoard() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}/state", PROJECT_ID, TASK_ID)
                        .param("stateId", REVIEW_STATE_ID.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(BOARD_URL));

        verify(taskService).moveTask(eq(PROJECT_ID), eq(TASK_ID),
                eq(new MoveTaskRequest(REVIEW_STATE_ID)));
    }

    @Test
    void unknownMoveStateRendersBadRequestPage() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}/state", PROJECT_ID, TASK_ID)
                        .param("stateId", "NOPE"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"));

        verify(taskService, never()).moveTask(any(), any(), any());
    }

    @Test
    void missingMoveStateRendersBadRequestPage() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}/state", PROJECT_ID, TASK_ID))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"));

        verify(taskService, never()).moveTask(any(), any(), any());
    }

    @Test
    void moveToAStateFromAnotherProjectRendersNotFoundPage() throws Exception {
        when(taskService.moveTask(eq(PROJECT_ID), eq(TASK_ID), any(MoveTaskRequest.class)))
                .thenThrow(new WorkflowStateNotFoundException(PROJECT_ID, REVIEW_STATE_ID));

        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}/state", PROJECT_ID, TASK_ID)
                        .param("stateId", REVIEW_STATE_ID.toString()))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    void deleteTaskRedirectsToBoard() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}/delete", PROJECT_ID, TASK_ID))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(BOARD_URL));

        verify(taskService).deleteTask(PROJECT_ID, TASK_ID);
    }

    @Test
    void missingProjectRendersNotFoundPage() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenThrow(new ProjectNotFoundException(PROJECT_ID));

        mockMvc.perform(get("/projects/{projectId}/board", PROJECT_ID))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
    }

    @Test
    void missingTaskOnUpdateRendersNotFoundPage() throws Exception {
        when(taskService.updateTask(eq(PROJECT_ID), eq(TASK_ID), any(TaskRequest.class)))
                .thenThrow(new TaskNotFoundException(PROJECT_ID, TASK_ID));

        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}", PROJECT_ID, TASK_ID)
                        .param("title", "Renamed")
                        .param("priority", "LOW"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    void taskContentIsEscaped() throws Exception {
        String hostile = "<script>alert('x')</script>";
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith(
                task(TASK_ID, hostile, BACKLOG_STATE_ID, "Backlog", Priority.LOW)));

        mockMvc.perform(get("/projects/{projectId}/board", PROJECT_ID))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;script&gt;alert")))
                .andExpect(content().string(not(containsString(hostile))));
    }

    private static BoardResponse boardWith(TaskResponse... tasks) {
        List<TaskResponse> backlog = new ArrayList<>();
        List<TaskResponse> inProgress = new ArrayList<>();
        List<TaskResponse> review = new ArrayList<>();
        List<TaskResponse> done = new ArrayList<>();
        for (TaskResponse task : tasks) {
            if (task.stateId().equals(BACKLOG_STATE_ID)) {
                backlog.add(task);
            } else if (task.stateId().equals(IN_PROGRESS_STATE_ID)) {
                inProgress.add(task);
            } else if (task.stateId().equals(REVIEW_STATE_ID)) {
                review.add(task);
            } else if (task.stateId().equals(DONE_STATE_ID)) {
                done.add(task);
            }
        }
        return new BoardResponse(PROJECT_ID, "KAN", "Demo", List.of(
                new BoardColumnResponse(BACKLOG_STATE_ID, "Backlog", 0, backlog),
                new BoardColumnResponse(IN_PROGRESS_STATE_ID, "In Progress", 1, inProgress),
                new BoardColumnResponse(REVIEW_STATE_ID, "Review", 2, review),
                new BoardColumnResponse(DONE_STATE_ID, "Done", 3, done)));
    }

    private static TaskResponse task(UUID id, String title, UUID stateId, String stateName, Priority priority) {
        return new TaskResponse(id, PROJECT_ID, 1, "KAN-1", title, "Details", stateId, stateName, priority,
                0, UPDATED_AT);
    }
}
