package com.example.kanban.controller;

import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.MoveTaskRequest;
import com.example.kanban.dto.ReorderTaskRequest;
import com.example.kanban.dto.TaskRequest;
import com.example.kanban.dto.TaskResponse;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.TaskNotFoundException;
import com.example.kanban.exception.WorkflowStateNotFoundException;
import com.example.kanban.model.Priority;
import com.example.kanban.model.TaskType;
import com.example.kanban.service.AccountService;
import com.example.kanban.service.TaskService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
@AutoConfigureMockMvc(addFilters = false)
class TaskControllerTest {

    private static final UUID PROJECT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID OTHER_PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID TASK_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID BACKLOG_STATE_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID REVIEW_STATE_ID = UUID.fromString("66666666-6666-6666-6666-666666666666");
    private static final UUID IN_PROGRESS_STATE_ID = UUID.fromString("77777777-7777-7777-7777-777777777777");
    private static final UUID ASSIGNEE_ID = UUID.fromString("99999999-9999-9999-9999-999999999999");
    private static final UUID REPORTER_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID TESTER_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final Instant UPDATED_AT = Instant.parse("2026-02-02T10:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private AccountService accountService;

    @Test
    void listTasksReturnsTasksInServiceOrder() throws Exception {
        when(taskService.listTasks(PROJECT_ID)).thenReturn(List.of(
                task("First", BACKLOG_STATE_ID, "Backlog", Priority.MEDIUM, 0),
                task("Second", REVIEW_STATE_ID, "Review", Priority.URGENT, 1)));

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks", PROJECT_ID))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].title").value("First"))
                .andExpect(jsonPath("$[0].stateId").value(BACKLOG_STATE_ID.toString()))
                .andExpect(jsonPath("$[0].stateName").value("Backlog"))
                .andExpect(jsonPath("$[1].title").value("Second"))
                .andExpect(jsonPath("$[1].stateName").value("Review"))
                .andExpect(jsonPath("$[1].priority").value("URGENT"));
    }

    @Test
    void createTaskReturnsCreatedIdAndNestedLocation() throws Exception {
        when(taskService.createTask(eq(PROJECT_ID), any(TaskRequest.class)))
                .thenReturn(new CreatedResponse(TASK_ID));

        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Write the API", "description": "Done"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string("Location",
                        "http://localhost/api/v1/projects/" + PROJECT_ID + "/tasks/" + TASK_ID))
                .andExpect(jsonPath("$.id").value(TASK_ID.toString()));

        ArgumentCaptor<TaskRequest> request = ArgumentCaptor.forClass(TaskRequest.class);
        verify(taskService).createTask(eq(PROJECT_ID), request.capture());
        assertThat(request.getValue().title()).isEqualTo("Write the API");
        assertThat(request.getValue().description()).isEqualTo("Done");
        assertThat(request.getValue().priority()).isNull();
    }

    @Test
    void createTaskPassesPriorityThrough() throws Exception {
        when(taskService.createTask(eq(PROJECT_ID), any(TaskRequest.class)))
                .thenReturn(new CreatedResponse(TASK_ID));

        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Ship it", "priority": "HIGH"}
                                """))
                .andExpect(status().isCreated());

        ArgumentCaptor<TaskRequest> request = ArgumentCaptor.forClass(TaskRequest.class);
        verify(taskService).createTask(eq(PROJECT_ID), request.capture());
        assertThat(request.getValue().priority()).isEqualTo(Priority.HIGH);
    }

    @Test
    void createTaskPassesTicketMetadataAndUserReferencesThrough() throws Exception {
        when(taskService.createTask(eq(PROJECT_ID), any(TaskRequest.class)))
                .thenReturn(new CreatedResponse(TASK_ID));

        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Fix login", "type": "BUG", "storyPoints": 5,
                                 "assigneeId": "%s", "testerId": "%s"}
                                """.formatted(ASSIGNEE_ID, TESTER_ID)))
                .andExpect(status().isCreated());

        ArgumentCaptor<TaskRequest> request = ArgumentCaptor.forClass(TaskRequest.class);
        verify(taskService).createTask(eq(PROJECT_ID), request.capture());
        assertThat(request.getValue().type()).isEqualTo(TaskType.BUG);
        assertThat(request.getValue().storyPoints()).isEqualTo(5);
        assertThat(request.getValue().assigneeId()).isEqualTo(ASSIGNEE_ID);
        assertThat(request.getValue().testerId()).isEqualTo(TESTER_ID);
    }

    @Test
    void createTaskRejectsNegativeStoryPoints() throws Exception {
        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Too big", "storyPoints": -1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors[0].field").value("storyPoints"));

        verifyNoInteractions(taskService);
    }

    @Test
    void createTaskRejectsATooLongDescription() throws Exception {
        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Task", "description": "%s"}
                                """.formatted("a".repeat(2001))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors[0].field").value("description"));

        verifyNoInteractions(taskService);
    }

    @Test
    void createTaskRejectsUnknownTypeAsMalformedRequest() throws Exception {
        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Unknown", "type": "NOPE"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/malformed-request"));

        verifyNoInteractions(taskService);
    }

    @Test
    void createTaskReportsAMissingUserAsValidationFailure() throws Exception {
        when(taskService.createTask(eq(PROJECT_ID), any(TaskRequest.class)))
                .thenThrow(new InvalidRequestException("Assignee " + ASSIGNEE_ID + " was not found"));

        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Unassigned by bad id", "assigneeId": "%s"}
                                """.formatted(ASSIGNEE_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"));
    }

    @Test
    void getTaskReturnsTaskBody() throws Exception {
        when(taskService.getTask(PROJECT_ID, TASK_ID))
                .thenReturn(task("Write the API", BACKLOG_STATE_ID, "Backlog", Priority.MEDIUM, 0));

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}", PROJECT_ID, TASK_ID))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(TASK_ID.toString()))
                .andExpect(jsonPath("$.projectId").value(PROJECT_ID.toString()))
                .andExpect(jsonPath("$.ticketNumber").value(1))
                .andExpect(jsonPath("$.ticketKey").value("KAN-1"))
                .andExpect(jsonPath("$.stateId").value(BACKLOG_STATE_ID.toString()))
                .andExpect(jsonPath("$.stateName").value("Backlog"))
                .andExpect(jsonPath("$.type").value("TASK"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.position").value(0))
                .andExpect(jsonPath("$.updatedAt").value("2026-02-02T10:30:00Z"));
    }

    @Test
    void getTaskReturnsTicketMetadataAndUserReferences() throws Exception {
        TaskResponse response = new TaskResponse(TASK_ID, PROJECT_ID, 1, "KAN-1", "Fix login",
                "Description", TaskType.BUG, 5, BACKLOG_STATE_ID, "Backlog", Priority.URGENT, 0,
                ASSIGNEE_ID, REPORTER_ID, TESTER_ID, UPDATED_AT);
        when(taskService.getTask(PROJECT_ID, TASK_ID)).thenReturn(response);

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}", PROJECT_ID, TASK_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("BUG"))
                .andExpect(jsonPath("$.storyPoints").value(5))
                .andExpect(jsonPath("$.assigneeId").value(ASSIGNEE_ID.toString()))
                .andExpect(jsonPath("$.reporterId").value(REPORTER_ID.toString()))
                .andExpect(jsonPath("$.testerId").value(TESTER_ID.toString()));
    }

    @Test
    void updateTaskReturnsUpdatedBodyAndIgnoresStateInBody() throws Exception {
        when(taskService.updateTask(eq(PROJECT_ID), eq(TASK_ID), any(TaskRequest.class)))
                .thenReturn(task("Write the REST API", BACKLOG_STATE_ID, "Backlog", Priority.URGENT, 0));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", PROJECT_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Write the REST API", "priority": "URGENT", "state": "DONE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Write the REST API"))
                .andExpect(jsonPath("$.priority").value("URGENT"))
                .andExpect(jsonPath("$.stateId").value(BACKLOG_STATE_ID.toString()))
                .andExpect(jsonPath("$.stateName").value("Backlog"))
                .andExpect(jsonPath("$.position").value(0));

        ArgumentCaptor<TaskRequest> request = ArgumentCaptor.forClass(TaskRequest.class);
        verify(taskService).updateTask(eq(PROJECT_ID), eq(TASK_ID), request.capture());
        assertThat(request.getValue().title()).isEqualTo("Write the REST API");
        assertThat(request.getValue().priority()).isEqualTo(Priority.URGENT);
    }

    @Test
    void updateTaskPassesMetadataAndClearsOptionalUserReferences() throws Exception {
        when(taskService.updateTask(eq(PROJECT_ID), eq(TASK_ID), any(TaskRequest.class)))
                .thenReturn(new TaskResponse(TASK_ID, PROJECT_ID, 1, "KAN-1", "Renamed", null,
                        TaskType.SUB_TASK, null, BACKLOG_STATE_ID, "Backlog", Priority.HIGH, 0,
                        null, REPORTER_ID, null, UPDATED_AT));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", PROJECT_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Renamed", "priority": "HIGH", "type": "SUB_TASK",
                                 "storyPoints": null, "assigneeId": null, "testerId": null}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("SUB_TASK"))
                .andExpect(jsonPath("$.reporterId").value(REPORTER_ID.toString()));

        ArgumentCaptor<TaskRequest> request = ArgumentCaptor.forClass(TaskRequest.class);
        verify(taskService).updateTask(eq(PROJECT_ID), eq(TASK_ID), request.capture());
        assertThat(request.getValue().type()).isEqualTo(TaskType.SUB_TASK);
        assertThat(request.getValue().storyPoints()).isNull();
        assertThat(request.getValue().assigneeId()).isNull();
        assertThat(request.getValue().testerId()).isNull();
    }

    @Test
    void updateTaskRejectsMissingPriority() throws Exception {
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", PROJECT_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "No priority"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0].field").value("priority"))
                .andExpect(jsonPath("$.errors[0].message").value("must not be null"));

        verifyNoInteractions(taskService);
    }

    @Test
    void updateTaskRejectsATooLongDescription() throws Exception {
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", PROJECT_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Task", "priority": "LOW", "description": "%s"}
                                """.formatted("a".repeat(2001))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors[0].field").value("description"));

        verifyNoInteractions(taskService);
    }

    @Test
    void moveTaskReturnsTheMovedTask() throws Exception {
        when(taskService.moveTask(eq(PROJECT_ID), eq(TASK_ID), any(MoveTaskRequest.class)))
                .thenReturn(task("Write the API", IN_PROGRESS_STATE_ID, "In Progress", Priority.MEDIUM, 3));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/state", PROJECT_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"stateId": "%s"}
                                """.formatted(IN_PROGRESS_STATE_ID)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.stateId").value(IN_PROGRESS_STATE_ID.toString()))
                .andExpect(jsonPath("$.stateName").value("In Progress"))
                .andExpect(jsonPath("$.position").value(3));

        ArgumentCaptor<MoveTaskRequest> request = ArgumentCaptor.forClass(MoveTaskRequest.class);
        verify(taskService).moveTask(eq(PROJECT_ID), eq(TASK_ID), request.capture());
        assertThat(request.getValue().stateId()).isEqualTo(IN_PROGRESS_STATE_ID);
    }

    @Test
    void moveTaskRejectsMissingStateId() throws Exception {
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/state", PROJECT_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"stateId": null}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors[0].field").value("stateId"))
                .andExpect(jsonPath("$.errors[0].message").value("must not be null"));

        verifyNoInteractions(taskService);
    }

    @Test
    void moveTaskRejectsMalformedStateId() throws Exception {
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/state", PROJECT_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"stateId": "not-a-uuid"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/malformed-request"));

        verifyNoInteractions(taskService);
    }

    @Test
    void moveTaskReportsAStateFromAnotherProjectAsNotFound() throws Exception {
        UUID foreignStateId = UUID.fromString("88888888-8888-8888-8888-888888888888");
        when(taskService.moveTask(eq(PROJECT_ID), eq(TASK_ID), any(MoveTaskRequest.class)))
                .thenThrow(new WorkflowStateNotFoundException(PROJECT_ID, foreignStateId));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/state", PROJECT_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"stateId": "%s"}
                                """.formatted(foreignStateId)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/not-found"))
                .andExpect(jsonPath("$.detail").value(
                        "Workflow state " + foreignStateId + " was not found in project " + PROJECT_ID));
    }

    @Test
    void reorderTaskReturnsTheReorderedTask() throws Exception {
        when(taskService.reorderTask(eq(PROJECT_ID), eq(TASK_ID), any(ReorderTaskRequest.class)))
                .thenReturn(task("Write the API", BACKLOG_STATE_ID, "Backlog", Priority.MEDIUM, 1));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/position", PROJECT_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"position": 2}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(TASK_ID.toString()))
                .andExpect(jsonPath("$.position").value(1));

        ArgumentCaptor<ReorderTaskRequest> request = ArgumentCaptor.forClass(ReorderTaskRequest.class);
        verify(taskService).reorderTask(eq(PROJECT_ID), eq(TASK_ID), request.capture());
        assertThat(request.getValue().position()).isEqualTo(2);
    }

    @Test
    void reorderTaskRejectsMissingPosition() throws Exception {
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/position", PROJECT_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0].field").value("position"))
                .andExpect(jsonPath("$.errors[0].message").value("must not be null"));

        verifyNoInteractions(taskService);
    }

    @Test
    void reorderTaskRejectsNegativePosition() throws Exception {
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/position", PROJECT_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"position": -1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors[0].field").value("position"));

        verifyNoInteractions(taskService);
    }

    @Test
    void reorderTaskRejectsOutOfRangePosition() throws Exception {
        when(taskService.reorderTask(eq(PROJECT_ID), eq(TASK_ID), any(ReorderTaskRequest.class)))
                .thenThrow(new InvalidRequestException("position must be between 0 and 1"));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/position", PROJECT_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"position": 5}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"));
    }

    @Test
    void reorderTaskReportsMissingOrCrossProjectTaskAsNotFound() throws Exception {
        when(taskService.reorderTask(eq(OTHER_PROJECT_ID), eq(TASK_ID), any(ReorderTaskRequest.class)))
                .thenThrow(new TaskNotFoundException(OTHER_PROJECT_ID, TASK_ID));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/position", OTHER_PROJECT_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"position": 0}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/not-found"))
                .andExpect(jsonPath("$.detail").value(
                        "Task " + TASK_ID + " was not found in project " + OTHER_PROJECT_ID));
    }

    @Test
    void deleteTaskReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/projects/{projectId}/tasks/{taskId}", PROJECT_ID, TASK_ID))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(taskService).deleteTask(PROJECT_ID, TASK_ID);
    }

    @Test
    void getTaskFromAnotherProjectIsReportedAsNotFound() throws Exception {
        when(taskService.getTask(OTHER_PROJECT_ID, TASK_ID))
                .thenThrow(new TaskNotFoundException(OTHER_PROJECT_ID, TASK_ID));

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}", OTHER_PROJECT_ID, TASK_ID))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/not-found"))
                .andExpect(jsonPath("$.detail").value(
                        "Task " + TASK_ID + " was not found in project " + OTHER_PROJECT_ID))
                .andExpect(jsonPath("$.instance").value(
                        "/api/v1/projects/" + OTHER_PROJECT_ID + "/tasks/" + TASK_ID));
    }

    @Test
    void createTaskRejectsUnknownPriority() throws Exception {
        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Bad priority", "priority": "BLOCKED"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/malformed-request"));

        verifyNoInteractions(taskService);
    }

    private TaskResponse task(String title, UUID stateId, String stateName, Priority priority, int position) {
        return new TaskResponse(TASK_ID, PROJECT_ID, 1, "KAN-1", title, "Description", stateId, stateName,
                priority, position, UPDATED_AT);
    }
}
