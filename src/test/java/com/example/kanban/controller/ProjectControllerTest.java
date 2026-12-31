package com.example.kanban.controller;

import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.AddProjectMemberRequest;
import com.example.kanban.dto.ProjectMemberResponse;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.ProjectResponse;
import com.example.kanban.dto.ProjectSummaryResponse;
import com.example.kanban.dto.WorkflowStateRequest;
import com.example.kanban.dto.WorkflowStateResponse;
import com.example.kanban.exception.ForbiddenOperationException;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.ProjectMemberNotFoundException;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.ProjectPrefixAlreadyUsedException;
import com.example.kanban.exception.WorkflowStateInUseException;
import com.example.kanban.exception.WorkflowStateNotFoundException;
import com.example.kanban.service.AccountService;
import com.example.kanban.service.ProjectMemberService;
import com.example.kanban.service.ProjectService;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

@WebMvcTest(ProjectController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProjectControllerTest {

    private static final UUID PROJECT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID BACKLOG_STATE_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID REVIEW_STATE_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final Instant CREATED_AT = Instant.parse("2026-02-01T09:00:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-02-02T10:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private AccountService accountService;

    @MockitoBean
    private ProjectMemberService projectMemberService;

    @Test
    void listProjectsReturnsJsonSummaries() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of(
                new ProjectSummaryResponse(PROJECT_ID, "KAN", "Demo", "First board", 3, UPDATED_AT)));

        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(PROJECT_ID.toString()))
                .andExpect(jsonPath("$[0].projectPrefix").value("KAN"))
                .andExpect(jsonPath("$[0].name").value("Demo"))
                .andExpect(jsonPath("$[0].description").value("First board"))
                .andExpect(jsonPath("$[0].taskCount").value(3))
                .andExpect(jsonPath("$[0].updatedAt").value("2026-02-02T10:30:00Z"));
    }

    @Test
    void createProjectReturnsCreatedIdAndLocation() throws Exception {
        when(projectService.createProject(any(ProjectRequest.class)))
                .thenReturn(new CreatedResponse(PROJECT_ID));

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Demo", "description": "First board", "projectPrefix": "kan"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string("Location", "http://localhost/api/v1/projects/" + PROJECT_ID))
                .andExpect(jsonPath("$.id").value(PROJECT_ID.toString()));

        ArgumentCaptor<ProjectRequest> request = ArgumentCaptor.forClass(ProjectRequest.class);
        verify(projectService).createProject(request.capture());
        assertThat(request.getValue().name()).isEqualTo("Demo");
        assertThat(request.getValue().description()).isEqualTo("First board");
        assertThat(request.getValue().projectPrefix()).isEqualTo("kan");
        assertThat(request.getValue().workflowStates()).isNull();
    }

    @Test
    void createProjectMapsExplicitWorkflowStateNamesInOrder() throws Exception {
        when(projectService.createProject(any(ProjectRequest.class)))
                .thenReturn(new CreatedResponse(PROJECT_ID));

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Demo", "projectPrefix": "KAN",
                                 "workflowStates": ["  Triage  ", "Doing", "Done"]}
                                """))
                .andExpect(status().isCreated());

        ArgumentCaptor<ProjectRequest> request = ArgumentCaptor.forClass(ProjectRequest.class);
        verify(projectService).createProject(request.capture());
        assertThat(request.getValue().workflowStates())
                .extracting(WorkflowStateRequest::name)
                .containsExactly("  Triage  ", "Doing", "Done");
        assertThat(request.getValue().workflowStates())
                .extracting(WorkflowStateRequest::id)
                .containsOnlyNulls();
    }

    @Test
    void createProjectRejectsBlankAndEmptyWorkflowStateLists() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Demo", "projectPrefix": "KAN", "workflowStates": ["   "]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors[0].field").value("workflowStates[0]"));

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Demo", "projectPrefix": "KAN", "workflowStates": []}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors[0].field").value("workflowStates"));

        verifyNoInteractions(projectService);
    }

    @Test
    void createProjectRejectsTooLongDescriptionAndTooManyWorkflowStates() throws Exception {
        String tooManyStates = String.join(",", java.util.Collections.nCopies(21, "\"State\""));

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Demo", "projectPrefix": "KAN", "description": "%s"}
                                """.formatted("a".repeat(2001))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors[0].field").value("description"));

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Demo", "projectPrefix": "KAN", "workflowStates": [%s]}
                                """.formatted(tooManyStates)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors[0].field").value("workflowStates"));

        verifyNoInteractions(projectService);
    }

    @Test
    void createProjectReportsADuplicatePrefixAsConflict() throws Exception {
        when(projectService.createProject(any(ProjectRequest.class)))
                .thenThrow(new ProjectPrefixAlreadyUsedException("KAN"));

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Demo", "projectPrefix": "KAN"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/conflict"))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("Project prefix KAN is already in use"));
    }

    @Test
    void createProjectRejectsAnInvalidPrefix() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Demo", "projectPrefix": "1"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].field").value("projectPrefix"));

        verifyNoInteractions(projectService);
    }

    @Test
    void getProjectReturnsProjectBodyWithOrderedWorkflowStates() throws Exception {
        when(projectService.getProject(PROJECT_ID)).thenReturn(projectResponse("Demo", "First board"));

        mockMvc.perform(get("/api/v1/projects/{projectId}", PROJECT_ID))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(PROJECT_ID.toString()))
                .andExpect(jsonPath("$.projectPrefix").value("KAN"))
                .andExpect(jsonPath("$.name").value("Demo"))
                .andExpect(jsonPath("$.createdAt").value("2026-02-01T09:00:00Z"))
                .andExpect(jsonPath("$.updatedAt").value("2026-02-02T10:30:00Z"))
                .andExpect(jsonPath("$.workflowStates", hasSize(2)))
                .andExpect(jsonPath("$.workflowStates[0].id").value(BACKLOG_STATE_ID.toString()))
                .andExpect(jsonPath("$.workflowStates[0].name").value("Backlog"))
                .andExpect(jsonPath("$.workflowStates[0].position").value(0))
                .andExpect(jsonPath("$.workflowStates[1].id").value(REVIEW_STATE_ID.toString()))
                .andExpect(jsonPath("$.workflowStates[1].name").value("Review"))
                .andExpect(jsonPath("$.workflowStates[1].position").value(1));
    }

    @Test
    void updateProjectReturnsUpdatedBodyAndMapsWorkflowStateEdits() throws Exception {
        when(projectService.updateProject(eq(PROJECT_ID), any(ProjectRequest.class)))
                .thenReturn(projectResponse("Renamed", "Second board"));

        mockMvc.perform(put("/api/v1/projects/{projectId}", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Renamed", "description": "Second board",
                                 "workflowStates": [
                                   {"id": "%s", "name": "Backlog"},
                                   {"name": "Blocked"}
                                 ]}
                                """.formatted(BACKLOG_STATE_ID)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.name").value("Renamed"))
                .andExpect(jsonPath("$.description").value("Second board"))
                .andExpect(jsonPath("$.workflowStates", hasSize(2)))
                .andExpect(jsonPath("$.workflowStates[0].name").value("Backlog"))
                .andExpect(jsonPath("$.workflowStates[1].name").value("Review"));

        ArgumentCaptor<ProjectRequest> request = ArgumentCaptor.forClass(ProjectRequest.class);
        verify(projectService).updateProject(eq(PROJECT_ID), request.capture());
        assertThat(request.getValue().projectPrefix()).isNull();
        assertThat(request.getValue().workflowStates()).containsExactly(
                new WorkflowStateRequest(BACKLOG_STATE_ID, "Backlog"),
                new WorkflowStateRequest(null, "Blocked"));
    }

    @Test
    void updateProjectWithoutWorkflowStatesLeavesThemNull() throws Exception {
        when(projectService.updateProject(eq(PROJECT_ID), any(ProjectRequest.class)))
                .thenReturn(projectResponse("Renamed", null));

        mockMvc.perform(put("/api/v1/projects/{projectId}", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Renamed"}
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<ProjectRequest> request = ArgumentCaptor.forClass(ProjectRequest.class);
        verify(projectService).updateProject(eq(PROJECT_ID), request.capture());
        assertThat(request.getValue().workflowStates()).isNull();
    }

    @Test
    void updateProjectRejectsBlankStateNameAndEmptyStateList() throws Exception {
        mockMvc.perform(put("/api/v1/projects/{projectId}", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Renamed", "workflowStates": [{"id": "%s", "name": "   "}]}
                                """.formatted(BACKLOG_STATE_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors[0].field").value("workflowStates[0].name"));

        mockMvc.perform(put("/api/v1/projects/{projectId}", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Renamed", "workflowStates": []}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors[0].field").value("workflowStates"));

        verifyNoInteractions(projectService);
    }

    @Test
    void updateProjectRejectsTooLongDescriptionAndTooManyWorkflowStates() throws Exception {
        String tooManyStates = String.join(",", java.util.Collections.nCopies(21, "{\"name\": \"State\"}"));

        mockMvc.perform(put("/api/v1/projects/{projectId}", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Renamed", "description": "%s"}
                                """.formatted("a".repeat(2001))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors[0].field").value("description"));

        mockMvc.perform(put("/api/v1/projects/{projectId}", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Renamed", "workflowStates": [%s]}
                                """.formatted(tooManyStates)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors[0].field").value("workflowStates"));

        verifyNoInteractions(projectService);
    }

    @Test
    void updateProjectReportsAStateStillInUseAsConflict() throws Exception {
        when(projectService.updateProject(eq(PROJECT_ID), any(ProjectRequest.class)))
                .thenThrow(new WorkflowStateInUseException(PROJECT_ID, BACKLOG_STATE_ID));

        mockMvc.perform(put("/api/v1/projects/{projectId}", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Renamed", "workflowStates": [{"id": "%s", "name": "Review"}]}
                                """.formatted(REVIEW_STATE_ID)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/conflict"))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(
                        "Workflow state " + BACKLOG_STATE_ID + " in project " + PROJECT_ID
                                + " still contains tasks"))
                .andExpect(jsonPath("$.instance").value("/api/v1/projects/" + PROJECT_ID));
    }

    @Test
    void updateProjectReportsAnUnknownStateIdAsNotFound() throws Exception {
        UUID missingStateId = UUID.fromString("99999999-9999-9999-9999-999999999999");
        when(projectService.updateProject(eq(PROJECT_ID), any(ProjectRequest.class)))
                .thenThrow(new WorkflowStateNotFoundException(PROJECT_ID, missingStateId));

        mockMvc.perform(put("/api/v1/projects/{projectId}", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Renamed", "workflowStates": [{"id": "%s", "name": "Review"}]}
                                """.formatted(missingStateId)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/not-found"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void updateProjectReportsServiceStateValidationFailureAsValidationProblem() throws Exception {
        when(projectService.updateProject(eq(PROJECT_ID), any(ProjectRequest.class)))
                .thenThrow(new InvalidRequestException("workflow state names must be unique: Done"));

        mockMvc.perform(put("/api/v1/projects/{projectId}", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Renamed", "workflowStates": [{"name": "Done"}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("workflow state names must be unique: Done"));
    }

    @Test
    void updateProjectDoesNotReportProgrammingErrorsAsValidationProblems() {
        when(projectService.updateProject(eq(PROJECT_ID), any(ProjectRequest.class)))
                .thenThrow(new IllegalArgumentException("simulated programming error"));

        assertThatThrownBy(() -> mockMvc.perform(put("/api/v1/projects/{projectId}", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Renamed", "workflowStates": [{"name": "Done"}]}
                                """)))
                .hasRootCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteProjectReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/projects/{projectId}", PROJECT_ID))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(projectService).deleteProject(PROJECT_ID);
    }

    @Test
    void getProjectReturnsNotFoundProblemWhenProjectIsMissing() throws Exception {
        when(projectService.getProject(PROJECT_ID)).thenThrow(new ProjectNotFoundException(PROJECT_ID));

        mockMvc.perform(get("/api/v1/projects/{projectId}", PROJECT_ID))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/not-found"))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Project " + PROJECT_ID + " was not found"))
                .andExpect(jsonPath("$.instance").value("/api/v1/projects/" + PROJECT_ID));
    }

    @Test
    void createProjectRejectsBlankNameWithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "   ", "projectPrefix": "KAN"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.instance").value("/api/v1/projects"))
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[0].message").value("must not be blank"));

        verifyNoInteractions(projectService);
    }

    @Test
    void createProjectRejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": "))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/malformed-request"))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(projectService);
    }

    @Test
    void createProjectRejectsUnsupportedMediaType() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("Demo"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(projectService);
    }

    @Test
    void createProjectRejectsMissingContentType() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .content("""
                                {"name": "Demo"}
                                """))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(projectService);
    }

    @Test
    void getProjectRejectsNonUuidProjectId() throws Exception {
        mockMvc.perform(get("/api/v1/projects/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(projectService);
    }

    @Test
    void listMembersReturnsMembers() throws Exception {
        UUID memberId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        UUID userId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
        when(projectMemberService.listMembers(PROJECT_ID)).thenReturn(List.of(
                new ProjectMemberResponse(memberId, PROJECT_ID, userId, "bob", UPDATED_AT)));

        mockMvc.perform(get("/api/v1/projects/{projectId}/members", PROJECT_ID))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(memberId.toString()))
                .andExpect(jsonPath("$[0].projectId").value(PROJECT_ID.toString()))
                .andExpect(jsonPath("$[0].userId").value(userId.toString()))
                .andExpect(jsonPath("$[0].username").value("bob"));
    }

    @Test
    void addMemberReturnsCreatedIdAndLocation() throws Exception {
        UUID memberId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        UUID userId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
        when(projectMemberService.addMember(eq(PROJECT_ID), eq(new AddProjectMemberRequest(userId))))
                .thenReturn(new ProjectMemberResponse(memberId, PROJECT_ID, userId, "bob", UPDATED_AT));

        mockMvc.perform(post("/api/v1/projects/{projectId}/members", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": \"" + userId + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location",
                        "http://localhost/api/v1/projects/" + PROJECT_ID + "/members/" + userId))
                .andExpect(jsonPath("$.id").value(memberId.toString()));
    }

    @Test
    void addMemberRejectsMissingUserId() throws Exception {
        mockMvc.perform(post("/api/v1/projects/{projectId}/members", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"))
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0].field").value("userId"));

        verifyNoInteractions(projectMemberService);
    }

    @Test
    void removeMemberReturnsNoContent() throws Exception {
        UUID userId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

        mockMvc.perform(delete("/api/v1/projects/{projectId}/members/{userId}", PROJECT_ID, userId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(projectMemberService).removeMember(PROJECT_ID, userId);
    }

    @Test
    void forbiddenMemberActionReturnsForbiddenProblem() throws Exception {
        UUID userId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
        org.mockito.Mockito.doThrow(new ForbiddenOperationException(
                        "Only the project owner, administrators, and project managers can manage members."))
                .when(projectMemberService).removeMember(PROJECT_ID, userId);

        mockMvc.perform(delete("/api/v1/projects/{projectId}/members/{userId}", PROJECT_ID, userId))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/forbidden"))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void missingMemberReturnsNotFoundProblem() throws Exception {
        UUID userId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
        org.mockito.Mockito.doThrow(new ProjectMemberNotFoundException(PROJECT_ID, userId))
                .when(projectMemberService).removeMember(PROJECT_ID, userId);

        mockMvc.perform(delete("/api/v1/projects/{projectId}/members/{userId}", PROJECT_ID, userId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/not-found"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void regularUserCannotCreateProjectAndGetsForbiddenProblem() throws Exception {
        when(projectService.createProject(any(ProjectRequest.class)))
                .thenThrow(new ForbiddenOperationException(
                        "Only administrators and project managers can create projects."));

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Demo", "projectPrefix": "KAN"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/forbidden"))
                .andExpect(jsonPath("$.status").value(403));
    }

    private static ProjectResponse projectResponse(String name, String description) {
        return new ProjectResponse(PROJECT_ID, "KAN", name, description, CREATED_AT, UPDATED_AT,
                List.of(new WorkflowStateResponse(BACKLOG_STATE_ID, "Backlog", 0),
                        new WorkflowStateResponse(REVIEW_STATE_ID, "Review", 1)));
    }
}
