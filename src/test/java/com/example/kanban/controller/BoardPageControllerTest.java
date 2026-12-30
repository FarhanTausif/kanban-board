package com.example.kanban.controller;

import com.example.kanban.dto.AccountResponse;
import com.example.kanban.dto.BoardColumnResponse;
import com.example.kanban.dto.BoardResponse;
import com.example.kanban.dto.MoveTaskRequest;
import com.example.kanban.dto.ProjectMemberResponse;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.ProjectResponse;
import com.example.kanban.dto.ReorderTaskRequest;
import com.example.kanban.dto.TaskRequest;
import com.example.kanban.dto.TaskResponse;
import com.example.kanban.dto.UserSummaryResponse;
import com.example.kanban.dto.WorkflowStateRequest;
import com.example.kanban.dto.WorkflowStateResponse;
import com.example.kanban.exception.ForbiddenOperationException;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.ProjectMemberNotFoundException;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.TaskNotFoundException;
import com.example.kanban.exception.WorkflowStateInUseException;
import com.example.kanban.exception.WorkflowStateNotFoundException;
import com.example.kanban.model.Priority;
import com.example.kanban.model.TaskType;
import com.example.kanban.model.UserRole;
import com.example.kanban.service.AccountService;
import com.example.kanban.service.ProjectMemberService;
import com.example.kanban.service.ProjectService;
import com.example.kanban.service.TaskService;
import com.example.kanban.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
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
@AutoConfigureMockMvc(addFilters = false)
class BoardPageControllerTest {

    private static final UUID PROJECT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID TASK_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID BACKLOG_STATE_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID IN_PROGRESS_STATE_ID = UUID.fromString("66666666-6666-6666-6666-666666666666");
    private static final UUID REVIEW_STATE_ID = UUID.fromString("77777777-7777-7777-7777-777777777777");
    private static final UUID DONE_STATE_ID = UUID.fromString("88888888-8888-8888-8888-888888888888");
    private static final UUID ASSIGNEE_ID = UUID.fromString("99999999-9999-9999-9999-999999999999");
    private static final UUID CURRENT_USER_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID OTHER_USER_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final Instant UPDATED_AT = Instant.parse("2026-02-02T10:30:00Z");
    private static final String BOARD_URL = "/projects/" + PROJECT_ID + "/board";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private AccountService accountService;

    @MockitoBean
    private ProjectMemberService projectMemberService;

    @TestConfiguration
    static class PrincipalConfig {
        @Bean
        MockMvcBuilderCustomizer principalCustomizer() {
            return builder -> builder.defaultRequest(get("/").principal(() -> "manager"));
        }
    }

    @BeforeEach
    void stubBoardDependencies() {
        lenient().when(userService.listUsers()).thenReturn(List.of(
                new UserSummaryResponse(ASSIGNEE_ID, "alice")));
        lenient().when(projectService.getProject(PROJECT_ID)).thenReturn(boardProject());
        lenient().when(accountService.currentAccount()).thenReturn(new AccountResponse(
                CURRENT_USER_ID, "manager", "manager@example.test", UserRole.PROJECT_MANAGER, true,
                UPDATED_AT));
        lenient().when(projectMemberService.canManageMembers(PROJECT_ID)).thenReturn(true);
        lenient().when(projectMemberService.listMembers(PROJECT_ID)).thenReturn(List.of(
                new ProjectMemberResponse(OTHER_USER_ID, PROJECT_ID, OTHER_USER_ID, "bob", UPDATED_AT)));
        lenient().when(projectMemberService.countMemberTicketReferences(PROJECT_ID))
                .thenReturn(Map.of());
        lenient().when(projectMemberService.listAddableUsers(PROJECT_ID)).thenReturn(List.of(
                new UserSummaryResponse(ASSIGNEE_ID, "alice")));
        lenient().when(projectMemberService.listAssignableUsers(PROJECT_ID)).thenReturn(List.of(
                new UserSummaryResponse(ASSIGNEE_ID, "alice")));
        lenient().when(projectMemberService.canAssignOutsideProjectMembers(PROJECT_ID)).thenReturn(true);
    }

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
                .andExpect(content().string(containsString("id=\"task-edit-modal\"")))
                .andExpect(content().string(containsString("id=\"task-create-type\"")))
                .andExpect(content().string(containsString("id=\"task-create-story-points\"")))
                .andExpect(content().string(containsString("id=\"task-create-assignee\"")))
                .andExpect(content().string(containsString("id=\"task-create-tester\"")))
                .andExpect(content().string(containsString("alice")))
                .andExpect(content().string(containsString("Edit workflow")))
                .andExpect(content().string(containsString("id=\"project-edit-modal\"")))
                .andExpect(content().string(containsString(
                        "action=\"/projects/" + PROJECT_ID + "/board/edit\"")))
                .andExpect(content().string(containsString("data-board-viewport")))
                .andExpect(content().string(containsString("draggable=\"true\"")))
                .andExpect(content().string(containsString("data-move-form")))
                .andExpect(content().string(containsString("data-reorder-form")))
                .andExpect(content().string(containsString("data-reorder-position")))
                .andExpect(content().string(containsString(
                        "/projects/" + PROJECT_ID + "/tasks/" + TASK_ID + "/position")))
                .andExpect(content().string(containsString("aria-label=\"Move KAN-1 up\"")))
                .andExpect(content().string(containsString("aria-label=\"Move KAN-1 down\"")));
    }

    @Test
    void getBoardRendersTicketTypeStoryPointsAndAssignee() throws Exception {
        TaskResponse task = new TaskResponse(TASK_ID, PROJECT_ID, 1, "KAN-1", "Fix login", "Short preview",
                TaskType.BUG, 5, BACKLOG_STATE_ID, "Backlog", Priority.URGENT, 0, ASSIGNEE_ID,
                ASSIGNEE_ID, ASSIGNEE_ID, UPDATED_AT);
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith(task));

        mockMvc.perform(get("/projects/{projectId}/board", PROJECT_ID))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("types"))
                .andExpect(model().attributeExists("assignableUsers"))
                .andExpect(model().attributeExists("userNames"))
                .andExpect(content().string(containsString("KAN-1")))
                .andExpect(content().string(containsString("Bug")))
                .andExpect(content().string(containsString("Short preview")))
                .andExpect(content().string(containsString("alice")))
                .andExpect(content().string(containsString("5 pts")))
                .andExpect(content().string(containsString("data-task-type=\"BUG\"")))
                .andExpect(content().string(containsString("data-task-story-points=\"5\"")));
    }

    @Test
    void boardPickerUsesAssignableUsersAndShowsManagerHint() throws Exception {
        UUID outsiderId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
        when(userService.listUsers()).thenReturn(List.of(
                new UserSummaryResponse(ASSIGNEE_ID, "alice"),
                new UserSummaryResponse(outsiderId, "outsider")));
        when(projectMemberService.listAssignableUsers(PROJECT_ID)).thenReturn(List.of(
                new UserSummaryResponse(ASSIGNEE_ID, "alice")));
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());

        mockMvc.perform(get("/projects/{projectId}/board", PROJECT_ID))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(">alice</option>")))
                .andExpect(content().string(not(containsString(">outsider</option>"))))
                .andExpect(content().string(containsString(
                        "Assignees or testers from outside this project are added as project members.")));

        verify(projectMemberService).listAssignableUsers(PROJECT_ID);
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
    void createTaskMapsTypeStoryPointsAndUserReferences() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/tasks", PROJECT_ID)
                        .param("title", "Fix login")
                        .param("description", "Details")
                        .param("priority", "URGENT")
                        .param("type", "BUG")
                        .param("storyPoints", "5")
                        .param("assigneeId", ASSIGNEE_ID.toString())
                        .param("testerId", ASSIGNEE_ID.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(BOARD_URL));

        verify(taskService).createTask(eq(PROJECT_ID), eq(new TaskRequest("Fix login", "Details",
                Priority.URGENT, TaskType.BUG, 5, ASSIGNEE_ID, ASSIGNEE_ID)));
    }

    @Test
    void invalidStoryPointsRerenderWithFieldErrorAndOpenCreateModal() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());

        mockMvc.perform(post("/projects/{projectId}/tasks", PROJECT_ID)
                        .param("title", "Write the API")
                        .param("priority", "MEDIUM")
                        .param("storyPoints", "-1"))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("createTaskForm", "storyPoints"))
                .andExpect(model().attribute("openTaskModal", "create"))
                .andExpect(content().string(containsString("Story points must be zero or more.")));

        verify(taskService, never()).createTask(any(), any());
    }

    @Test
    void createTaskRejectsDescriptionOverTheLimit() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());

        mockMvc.perform(post("/projects/{projectId}/tasks", PROJECT_ID)
                        .param("title", "Write the API")
                        .param("description", "a".repeat(2001))
                        .param("priority", "MEDIUM"))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("createTaskForm", "description"))
                .andExpect(model().attribute("openTaskModal", "create"))
                .andExpect(content().string(containsString("Description must be at most 2000 characters.")));

        verify(taskService, never()).createTask(any(), any());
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
    void updateTaskMapsTypeStoryPointsAndUserReferences() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}", PROJECT_ID, TASK_ID)
                        .param("title", "Renamed")
                        .param("description", "Done")
                        .param("priority", "URGENT")
                        .param("type", "SUB_TASK")
                        .param("storyPoints", "2")
                        .param("assigneeId", "")
                        .param("testerId", ASSIGNEE_ID.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(BOARD_URL));

        verify(taskService).updateTask(eq(PROJECT_ID), eq(TASK_ID), eq(new TaskRequest("Renamed", "Done",
                Priority.URGENT, TaskType.SUB_TASK, 2, null, ASSIGNEE_ID)));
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
    void reorderTaskRedirectsToBoard() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}/position", PROJECT_ID, TASK_ID)
                        .param("position", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(BOARD_URL));

        verify(taskService).reorderTask(eq(PROJECT_ID), eq(TASK_ID),
                eq(new ReorderTaskRequest(2)));
    }

    @Test
    void missingReorderPositionRendersBadRequestPage() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}/position", PROJECT_ID, TASK_ID))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"));

        verify(taskService, never()).reorderTask(any(), any(), any());
    }

    @Test
    void negativeReorderPositionRendersBadRequestPage() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}/position", PROJECT_ID, TASK_ID)
                        .param("position", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"));

        verify(taskService, never()).reorderTask(any(), any(), any());
    }

    @Test
    void reorderMissingOrCrossProjectTaskRendersNotFoundPage() throws Exception {
        when(taskService.reorderTask(eq(PROJECT_ID), eq(TASK_ID), any(ReorderTaskRequest.class)))
                .thenThrow(new TaskNotFoundException(PROJECT_ID, TASK_ID));

        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}/position", PROJECT_ID, TASK_ID)
                        .param("position", "0"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    void reorderOutOfRangePositionRendersBadRequestPage() throws Exception {
        when(taskService.reorderTask(eq(PROJECT_ID), eq(TASK_ID), any(ReorderTaskRequest.class)))
                .thenThrow(new InvalidRequestException("position must be between 0 and 1"));

        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}/position", PROJECT_ID, TASK_ID)
                        .param("position", "9"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"));
    }

    @Test
    void updateProjectFromBoardRedirectsToBoardAndMapsStateRows() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/board/edit", PROJECT_ID)
                        .param("name", "Renamed")
                        .param("description", "Updated")
                        .param("states[0].id", BACKLOG_STATE_ID.toString())
                        .param("states[0].name", "Backlog")
                        .param("states[1].id", "")
                        .param("states[1].name", "New State"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(BOARD_URL));

        verify(projectService).updateProject(eq(PROJECT_ID),
                eq(new ProjectRequest("Renamed", "Updated", null, List.of(
                        new WorkflowStateRequest(BACKLOG_STATE_ID, "Backlog"),
                        new WorkflowStateRequest(null, "New State")))));
    }

    @Test
    void invalidBoardProjectEditRerendersBoardWithEditModal() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());

        mockMvc.perform(post("/projects/{projectId}/board/edit", PROJECT_ID)
                        .param("name", "")
                        .param("states[0].id", BACKLOG_STATE_ID.toString())
                        .param("states[0].name", "Backlog"))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("editProjectForm", "name"))
                .andExpect(model().attribute("openProjectModal", "edit"))
                .andExpect(model().attribute("editingProjectId", PROJECT_ID))
                .andExpect(content().string(containsString("data-open=\"true\"")))
                .andExpect(content().string(containsString("is-invalid")));

        verify(projectService, never()).updateProject(any(), any());
    }

    @Test
    void boardProjectEditReportsInUseStateInTheModal() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());
        when(projectService.updateProject(eq(PROJECT_ID), any(ProjectRequest.class)))
                .thenThrow(new WorkflowStateInUseException(PROJECT_ID, BACKLOG_STATE_ID));

        mockMvc.perform(post("/projects/{projectId}/board/edit", PROJECT_ID)
                        .param("name", "Renamed")
                        .param("states[0].id", REVIEW_STATE_ID.toString())
                        .param("states[0].name", "Review"))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("editProjectForm", "states"))
                .andExpect(model().attribute("openProjectModal", "edit"))
                .andExpect(content().string(containsString("still contains tasks")))
                .andExpect(content().string(containsString("value=\"Review\"")));
    }

    @Test
    void boardProjectEditMapsServiceValidationToTheMatchingFormField() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());
        when(projectService.updateProject(eq(PROJECT_ID), any(ProjectRequest.class)))
                .thenThrow(new InvalidRequestException("name", "name must be at most 120 characters"));

        mockMvc.perform(post("/projects/{projectId}/board/edit", PROJECT_ID)
                        .param("name", "Renamed")
                        .param("states[0].id", BACKLOG_STATE_ID.toString())
                        .param("states[0].name", "Backlog"))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("editProjectForm", "name"))
                .andExpect(model().attribute("openProjectModal", "edit"))
                .andExpect(content().string(containsString("at most 120")));
    }

    @Test
    void boardProjectEditMapsDescriptionValidationToTheDescriptionField() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());
        when(projectService.updateProject(eq(PROJECT_ID), any(ProjectRequest.class)))
                .thenThrow(new InvalidRequestException("description",
                        "description must be at most 2000 characters"));

        mockMvc.perform(post("/projects/{projectId}/board/edit", PROJECT_ID)
                        .param("name", "Renamed")
                        .param("description", "Updated")
                        .param("states[0].id", BACKLOG_STATE_ID.toString())
                        .param("states[0].name", "Backlog"))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("editProjectForm", "description"))
                .andExpect(model().attribute("openProjectModal", "edit"))
                .andExpect(content().string(containsString("at most 2000")));

        verify(projectService).updateProject(eq(PROJECT_ID), any(ProjectRequest.class));
    }

    @Test
    void boardProjectEditRejectsInvalidStateIdString() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());

        mockMvc.perform(post("/projects/{projectId}/board/edit", PROJECT_ID)
                        .param("name", "Renamed")
                        .param("states[0].id", "not-a-uuid")
                        .param("states[0].name", "Review"))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("editProjectForm", "states[0].id"))
                .andExpect(model().attribute("openProjectModal", "edit"))
                .andExpect(content().string(containsString("Workflow state id is invalid.")))
                .andExpect(content().string(containsString("value=\"Review\"")));

        verify(projectService, never()).updateProject(any(), any());
    }

    @Test
    void boardProjectEditForMissingProjectRendersNotFoundPage() throws Exception {
        when(projectService.updateProject(eq(PROJECT_ID), any(ProjectRequest.class)))
                .thenThrow(new ProjectNotFoundException(PROJECT_ID));

        mockMvc.perform(post("/projects/{projectId}/board/edit", PROJECT_ID)
                        .param("name", "Renamed")
                        .param("states[0].id", BACKLOG_STATE_ID.toString())
                        .param("states[0].name", "Backlog"))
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
    void invalidServiceInputRerendersEditModalWithFieldError() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());
        when(taskService.updateTask(eq(PROJECT_ID), eq(TASK_ID), any(TaskRequest.class)))
                .thenThrow(new InvalidRequestException("assigneeId",
                        "Assignee " + ASSIGNEE_ID + " was not found"));

        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}", PROJECT_ID, TASK_ID)
                        .param("title", "Renamed")
                        .param("priority", "LOW")
                        .param("assigneeId", ASSIGNEE_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("editTaskForm", "assigneeId"))
                .andExpect(model().attribute("openTaskModal", "edit"))
                .andExpect(model().attribute("editingTaskId", TASK_ID))
                .andExpect(content().string(containsString("was not found")));

        verify(taskService).updateTask(eq(PROJECT_ID), eq(TASK_ID), any(TaskRequest.class));
    }

    @Test
    void missingAssigneeRerendersCreateModalWithAssigneeFieldError() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());
        when(taskService.createTask(eq(PROJECT_ID), any(TaskRequest.class)))
                .thenThrow(new InvalidRequestException("assigneeId",
                        "Assignee " + ASSIGNEE_ID + " was not found"));

        mockMvc.perform(post("/projects/{projectId}/tasks", PROJECT_ID)
                        .param("title", "Write the API")
                        .param("priority", "MEDIUM")
                        .param("assigneeId", ASSIGNEE_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("createTaskForm", "assigneeId"))
                .andExpect(model().attribute("openTaskModal", "create"))
                .andExpect(content().string(containsString("was not found")));

        verify(taskService).createTask(eq(PROJECT_ID), any(TaskRequest.class));
    }

    @Test
    void missingTesterRerendersCreateModalWithTesterFieldError() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());
        when(taskService.createTask(eq(PROJECT_ID), any(TaskRequest.class)))
                .thenThrow(new InvalidRequestException("testerId",
                        "Tester " + ASSIGNEE_ID + " was not found"));

        mockMvc.perform(post("/projects/{projectId}/tasks", PROJECT_ID)
                        .param("title", "Write the API")
                        .param("priority", "MEDIUM")
                        .param("testerId", ASSIGNEE_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("createTaskForm", "testerId"))
                .andExpect(model().attribute("openTaskModal", "create"))
                .andExpect(content().string(containsString("was not found")));

        verify(taskService).createTask(eq(PROJECT_ID), any(TaskRequest.class));
    }

    @Test
    void missingAssigneeRerendersEditModalWithAssigneeFieldError() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());
        when(taskService.updateTask(eq(PROJECT_ID), eq(TASK_ID), any(TaskRequest.class)))
                .thenThrow(new InvalidRequestException("assigneeId",
                        "Assignee " + ASSIGNEE_ID + " was not found"));

        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}", PROJECT_ID, TASK_ID)
                        .param("title", "Renamed")
                        .param("priority", "LOW")
                        .param("assigneeId", ASSIGNEE_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("editTaskForm", "assigneeId"))
                .andExpect(model().attribute("openTaskModal", "edit"))
                .andExpect(model().attribute("editingTaskId", TASK_ID))
                .andExpect(content().string(containsString("was not found")));

        verify(taskService).updateTask(eq(PROJECT_ID), eq(TASK_ID), any(TaskRequest.class));
    }

    @Test
    void missingTesterRerendersEditModalWithTesterFieldError() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());
        when(taskService.updateTask(eq(PROJECT_ID), eq(TASK_ID), any(TaskRequest.class)))
                .thenThrow(new InvalidRequestException("testerId",
                        "Tester " + ASSIGNEE_ID + " was not found"));

        mockMvc.perform(post("/projects/{projectId}/tasks/{taskId}", PROJECT_ID, TASK_ID)
                        .param("title", "Renamed")
                        .param("priority", "LOW")
                        .param("testerId", ASSIGNEE_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("editTaskForm", "testerId"))
                .andExpect(model().attribute("openTaskModal", "edit"))
                .andExpect(model().attribute("editingTaskId", TASK_ID))
                .andExpect(content().string(containsString("was not found")));

        verify(taskService).updateTask(eq(PROJECT_ID), eq(TASK_ID), any(TaskRequest.class));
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

    @Test
    void regularUserCannotSeeEditWorkflowAndOnlyOwnTicketsAreModifiable() throws Exception {
        when(accountService.currentAccount()).thenReturn(new AccountResponse(
                CURRENT_USER_ID, "member", "member@example.test", UserRole.USER, true, UPDATED_AT));
        when(projectMemberService.canAssignOutsideProjectMembers(PROJECT_ID)).thenReturn(false);
        TaskResponse own = new TaskResponse(TASK_ID, PROJECT_ID, 1, "KAN-1", "My ticket", "Details",
                TaskType.TASK, null, BACKLOG_STATE_ID, "Backlog", Priority.MEDIUM, 0, null,
                CURRENT_USER_ID, null, UPDATED_AT);
        TaskResponse other = new TaskResponse(OTHER_USER_ID, PROJECT_ID, 2, "KAN-2", "Their ticket", null,
                TaskType.TASK, null, BACKLOG_STATE_ID, "Backlog", Priority.MEDIUM, 1, null,
                ASSIGNEE_ID, null, UPDATED_AT);
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith(own, other));

        mockMvc.perform(get("/projects/{projectId}/board", PROJECT_ID))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Edit workflow"))))
                .andExpect(content().string(not(containsString("id=\"project-edit-modal\""))))
                .andExpect(content().string(containsString("Only the reporter, administrators, and project managers can change this ticket.")))
                .andExpect(content().string(containsString("data-task-ticket-key=\"KAN-1\"")))
                .andExpect(content().string(containsString("data-task-ticket-key=\"KAN-2\"")))
                .andExpect(content().string(containsString("aria-label=\"Move KAN-1 up\"")))
                .andExpect(content().string(not(containsString("aria-label=\"Move KAN-2 up\""))))
                .andExpect(content().string(not(containsString(
                        "Assignees or testers from outside this project are added as project members."))));
    }

    @Test
    void boardShowsMembersModalAndActionsForManagers() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());

        mockMvc.perform(get("/projects/{projectId}/board", PROJECT_ID))
                .andExpect(status().isOk())
                .andExpect(model().attribute("canManageMembers", true))
                .andExpect(content().string(containsString("id=\"project-members-modal\"")))
                .andExpect(content().string(containsString("Project members")))
                .andExpect(content().string(containsString("bob")))
                .andExpect(content().string(containsString(
                        "action=\"/projects/" + PROJECT_ID + "/members/" + OTHER_USER_ID + "/delete\"")))
                .andExpect(content().string(containsString(
                        "action=\"/projects/" + PROJECT_ID + "/members\"")))
                .andExpect(content().string(not(containsString("Removing this member keeps those ticket"))));
    }

    @Test
    void membersModalWarnsWhenMemberIsReferencedByTicketsButStillAllowsRemoval() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());
        when(projectMemberService.countMemberTicketReferences(PROJECT_ID))
                .thenReturn(Map.of(OTHER_USER_ID, 2L));

        mockMvc.perform(get("/projects/{projectId}/board", PROJECT_ID))
                .andExpect(status().isOk())
                .andExpect(model().attribute("memberTicketReferences", Map.of(OTHER_USER_ID, 2L)))
                .andExpect(content().string(containsString("Referenced by")))
                .andExpect(content().string(containsString("Removing this member keeps those ticket")))
                .andExpect(content().string(containsString(
                        "action=\"/projects/" + PROJECT_ID + "/members/" + OTHER_USER_ID + "/delete\"")))
                .andExpect(content().string(containsString(">Remove</button>")));
    }

    @Test
    void addMemberRedirectsToBoard() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/members", PROJECT_ID)
                        .param("userId", ASSIGNEE_ID.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(BOARD_URL));

        verify(projectMemberService).addMember(PROJECT_ID,
                new com.example.kanban.dto.AddProjectMemberRequest(ASSIGNEE_ID));
    }

    @Test
    void missingMemberUserRerendersMembersModalWithError() throws Exception {
        when(taskService.getBoard(PROJECT_ID)).thenReturn(boardWith());
        when(projectMemberService.addMember(eq(PROJECT_ID), any()))
                .thenThrow(new InvalidRequestException("userId", "User " + ASSIGNEE_ID + " was not found"));

        mockMvc.perform(post("/projects/{projectId}/members", PROJECT_ID)
                        .param("userId", ASSIGNEE_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("board"))
                .andExpect(model().attributeHasFieldErrors("addMemberForm", "userId"))
                .andExpect(model().attribute("openMembersModal", true))
                .andExpect(content().string(containsString("was not found")));
    }

    @Test
    void removeMemberRedirectsToBoard() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/members/{userId}/delete", PROJECT_ID, ASSIGNEE_ID))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(BOARD_URL));

        verify(projectMemberService).removeMember(PROJECT_ID, ASSIGNEE_ID);
    }

    @Test
    void removingYourselfAsManagerRedirectsToProjectsListInsteadOfBoard() throws Exception {
        // L4: a non-owner project manager removes their own membership and loses project access,
        // so the controller falls back to /projects instead of the now-inaccessible board.
        org.mockito.Mockito.doThrow(new ProjectNotFoundException(PROJECT_ID))
                .when(projectMemberService).canManageMembers(PROJECT_ID);

        mockMvc.perform(post("/projects/{projectId}/members/{userId}/delete", PROJECT_ID, CURRENT_USER_ID))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"));

        verify(projectMemberService).removeMember(PROJECT_ID, CURRENT_USER_ID);
    }

    @Test
    void forbiddenMemberActionRendersForbiddenPage() throws Exception {
        org.mockito.Mockito.doThrow(new ForbiddenOperationException(
                        "Only the project owner, administrators, and project managers can manage members."))
                .when(projectMemberService).removeMember(PROJECT_ID, ASSIGNEE_ID);

        mockMvc.perform(post("/projects/{projectId}/members/{userId}/delete", PROJECT_ID, ASSIGNEE_ID))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));
    }

    @Test
    void removingMissingMemberRendersNotFoundPage() throws Exception {
        org.mockito.Mockito.doThrow(new ProjectMemberNotFoundException(PROJECT_ID, ASSIGNEE_ID))
                .when(projectMemberService).removeMember(PROJECT_ID, ASSIGNEE_ID);

        mockMvc.perform(post("/projects/{projectId}/members/{userId}/delete", PROJECT_ID, ASSIGNEE_ID))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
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

    private static ProjectResponse boardProject() {
        return new ProjectResponse(PROJECT_ID, "KAN", "Demo", "First board", UPDATED_AT, UPDATED_AT,
                List.of(
                        new WorkflowStateResponse(BACKLOG_STATE_ID, "Backlog", 0),
                        new WorkflowStateResponse(IN_PROGRESS_STATE_ID, "In Progress", 1),
                        new WorkflowStateResponse(REVIEW_STATE_ID, "Review", 2),
                        new WorkflowStateResponse(DONE_STATE_ID, "Done", 3)));
    }
}
