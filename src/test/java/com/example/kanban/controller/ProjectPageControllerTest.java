package com.example.kanban.controller;

import com.example.kanban.dto.AccountResponse;
import com.example.kanban.dto.ProjectEditForm;
import com.example.kanban.dto.ProjectForm;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.ProjectResponse;
import com.example.kanban.dto.ProjectSummaryResponse;
import com.example.kanban.dto.WorkflowStateRequest;
import com.example.kanban.dto.WorkflowStateResponse;
import com.example.kanban.exception.ForbiddenOperationException;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.ProjectPrefixAlreadyUsedException;
import com.example.kanban.exception.WorkflowStateInUseException;
import com.example.kanban.exception.WorkflowStateNotFoundException;
import com.example.kanban.model.UserRole;
import com.example.kanban.service.AccountService;
import com.example.kanban.service.ProjectService;
import com.example.kanban.service.WorkflowStateDefaults;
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
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(ProjectPageController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProjectPageControllerTest {

    private static final UUID PROJECT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID BACKLOG_STATE_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID REVIEW_STATE_ID = UUID.fromString("66666666-6666-6666-6666-666666666666");
    private static final UUID MANAGER_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final Instant CREATED_AT = Instant.parse("2026-02-01T09:00:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-02-02T10:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private AccountService accountService;

    @TestConfiguration
    static class PrincipalConfig {
        @Bean
        MockMvcBuilderCustomizer principalCustomizer() {
            return builder -> builder.defaultRequest(get("/").principal(() -> "manager"));
        }
    }

    @BeforeEach
    void stubCurrentUser() {
        lenient().when(accountService.currentAccount()).thenReturn(new AccountResponse(
                MANAGER_ID, "manager", "manager@example.test", UserRole.PROJECT_MANAGER, true, CREATED_AT));
    }

    @Test
    void getProjectsRendersPageWithProjects() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of(
                new ProjectSummaryResponse(PROJECT_ID, "KAN", "Demo", "First board", 2, UPDATED_AT)));

        mockMvc.perform(get("/projects"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(model().attribute("projects", hasSize(1)))
                .andExpect(content().string(containsString("Demo")))
                .andExpect(content().string(containsString("KAN")))
                .andExpect(content().string(containsString("First board")))
                .andExpect(content().string(containsString("id=\"project-create-prefix\"")))
                .andExpect(content().string(containsString("id=\"project-create-modal\"")))
                .andExpect(content().string(containsString("id=\"project-edit-modal\"")))
                .andExpect(content().string(containsString("href=\"/projects?edit=" + PROJECT_ID + "\"")))
                .andExpect(content().string(containsString("/vendor/bootstrap/bootstrap.min.css")))
                .andExpect(content().string(containsString("href=\"/css/app.css?v=4\"")))
                .andExpect(content().string(containsString("src=\"/js/app.js?v=3\"")))
                .andExpect(content().string(not(containsString("cdn.jsdelivr.net"))));
    }

    @Test
    void getProjectsRendersDefaultStateBuilderAndPredefinedPresets() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());

        mockMvc.perform(get("/projects"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(content().string(containsString("id=\"workflow-state-presets\"")))
                .andExpect(content().string(containsString("<option value=\"Backlog\"></option>")))
                .andExpect(content().string(containsString("<option value=\"To Do\"></option>")))
                .andExpect(content().string(containsString("<option value=\"In Progress\"></option>")))
                .andExpect(content().string(containsString("<option value=\"Review\"></option>")))
                .andExpect(content().string(containsString("<option value=\"Verification\"></option>")))
                .andExpect(content().string(containsString("<option value=\"Blocked\"></option>")))
                .andExpect(content().string(containsString("<option value=\"Done\"></option>")))
                .andExpect(content().string(containsString("id=\"workflow-state-row-template\"")))
                .andExpect(content().string(containsString("data-state-builder")))
                .andExpect(content().string(containsString("data-state-list")))
                .andExpect(content().string(containsString("data-state-row")))
                .andExpect(content().string(containsString("data-add-state")))
                .andExpect(content().string(containsString("data-move-state=\"up\"")))
                .andExpect(content().string(containsString("data-move-state=\"down\"")))
                .andExpect(content().string(containsString("data-remove-state")))
                .andExpect(content().string(containsString("data-state-id")))
                .andExpect(content().string(containsString("data-state-name")))
                .andExpect(content().string(containsString("data-state-label")))
                .andExpect(content().string(containsString("data-state-position")))
                .andExpect(content().string(containsString("name=\"workflowStateNames[0]\"")))
                .andExpect(content().string(containsString("value=\"Backlog\"")))
                .andExpect(content().string(containsString("name=\"workflowStateNames[6]\"")))
                .andExpect(content().string(containsString("value=\"Done\"")));
    }

    @Test
    void getProjectsSeedsTheCreateFormWithTheSharedDefaultStateNames() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());

        mockMvc.perform(get("/projects"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("createProjectForm",
                        new ProjectForm("", "", "", WorkflowStateDefaults.NAMES)));
    }

    @Test
    void vendoredBootstrapAssetsAreServedLocally() throws Exception {
        mockMvc.perform(get("/vendor/bootstrap/bootstrap.min.css"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/css"))
                .andExpect(content().string(containsString("Bootstrap  v5.3.9")))
                .andExpect(header().string("Cache-Control", containsString("no-cache")))
                .andExpect(header().string("Cache-Control", containsString("must-revalidate")));
    }

    @Test
    void servedAssetsRequireBrowserRevalidation() throws Exception {
        for (String asset : List.of("/css/app.css", "/js/app.js",
                "/vendor/bootstrap/bootstrap.min.css", "/vendor/bootstrap/bootstrap.bundle.min.js")) {
            mockMvc.perform(get(asset))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Cache-Control", containsString("no-cache")))
                    .andExpect(header().string("Cache-Control", containsString("must-revalidate")));
        }
    }

    @Test
    void getProjectsRendersEmptyState() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());

        mockMvc.perform(get("/projects"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(content().string(containsString("No projects yet.")));
    }

    @Test
    void rootRedirectsToProjects() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"));

        verifyNoInteractions(projectService);
    }

    @Test
    void createProjectRedirectsToProjects() throws Exception {
        mockMvc.perform(post("/projects")
                        .param("name", "Demo")
                        .param("description", "First board")
                        .param("projectPrefix", "kan")
                        .param("workflowStateNames", "Backlog", "Doing"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"));

        verify(projectService).createProject(eq(new ProjectRequest("Demo", "First board", "kan",
                List.of(new WorkflowStateRequest(null, "Backlog"), new WorkflowStateRequest(null, "Doing")))));
        verify(projectService, never()).listProjects();
    }

    @Test
    void invalidCreateProjectRerendersWithFieldErrorAndOpenModal() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());

        mockMvc.perform(post("/projects")
                        .param("name", "   ")
                        .param("description", "First board")
                        .param("projectPrefix", "KAN")
                        .param("workflowStateNames", "Backlog"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("createProjectForm", "name"))
                .andExpect(model().attribute("openProjectModal", "create"))
                .andExpect(content().string(containsString("is-invalid")))
                .andExpect(content().string(containsString("data-open=\"true\"")));

        verify(projectService, never()).createProject(any());
    }

    @Test
    void invalidPrefixRerendersWithPrefixFieldErrorAndOpenModal() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());

        mockMvc.perform(post("/projects")
                        .param("name", "Demo")
                        .param("projectPrefix", "1")
                        .param("workflowStateNames", "Backlog"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("createProjectForm", "projectPrefix"))
                .andExpect(model().attribute("openProjectModal", "create"));

        verify(projectService, never()).createProject(any());
    }

    @Test
    void createProjectRejectsTooLongDescriptionAndTooManyStates() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());
        String[] tooManyStates = java.util.Collections.nCopies(21, "State").toArray(String[]::new);

        mockMvc.perform(post("/projects")
                        .param("name", "Demo")
                        .param("description", "a".repeat(2001))
                        .param("projectPrefix", "KAN")
                        .param("workflowStateNames", "Backlog"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("createProjectForm", "description"))
                .andExpect(model().attribute("openProjectModal", "create"))
                .andExpect(content().string(containsString("Description must be at most 2000 characters.")));

        mockMvc.perform(post("/projects")
                        .param("name", "Demo")
                        .param("projectPrefix", "KAN")
                        .param("workflowStateNames", tooManyStates))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("createProjectForm", "workflowStateNames"))
                .andExpect(model().attribute("openProjectModal", "create"))
                .andExpect(content().string(containsString("Add at most 20 workflow states.")));

        verify(projectService, never()).createProject(any());
    }

    @Test
    void duplicatePrefixRerendersTheCreateModalWithAnError() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());
        when(projectService.createProject(any(ProjectRequest.class)))
                .thenThrow(new ProjectPrefixAlreadyUsedException("KAN"));

        mockMvc.perform(post("/projects")
                        .param("name", "Demo")
                        .param("projectPrefix", "KAN")
                        .param("workflowStateNames", "Backlog"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("createProjectForm", "projectPrefix"))
                .andExpect(model().attribute("openProjectModal", "create"))
                .andExpect(content().string(containsString("already used by another project")));
    }

    @Test
    void createProjectRejectsBlankStateNameAndPreservesRows() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());

        mockMvc.perform(post("/projects")
                        .param("name", "Demo")
                        .param("projectPrefix", "KAN")
                        .param("workflowStateNames", "   ", "Doing"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("createProjectForm",
                        "workflowStateNames[0]"))
                .andExpect(model().attribute("openProjectModal", "create"))
                .andExpect(content().string(containsString("name=\"workflowStateNames[1]\"")))
                .andExpect(content().string(containsString("value=\"Doing\"")))
                .andExpect(content().string(containsString("State name is required.")))
                .andExpect(content().string(containsString("is-invalid")));

        verify(projectService, never()).createProject(any());
    }

    @Test
    void createProjectRejectsEmptyStateList() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());

        mockMvc.perform(post("/projects")
                        .param("name", "Demo")
                        .param("projectPrefix", "KAN"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("createProjectForm", "workflowStateNames"))
                .andExpect(model().attribute("openProjectModal", "create"))
                .andExpect(content().string(containsString("Add at least one workflow state.")));

        verify(projectService, never()).createProject(any());
    }

    @Test
    void duplicateStateNamesFromServiceRerenderTheCreateModalWithAnError() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());
        when(projectService.createProject(any(ProjectRequest.class)))
                .thenThrow(new InvalidRequestException("workflow state names must be unique: Doing"));

        mockMvc.perform(post("/projects")
                        .param("name", "Demo")
                        .param("projectPrefix", "KAN")
                        .param("workflowStateNames", "Backlog", "Doing"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("createProjectForm", "workflowStateNames"))
                .andExpect(model().attribute("openProjectModal", "create"))
                .andExpect(content().string(containsString("workflow state names must be unique: Doing")))
                .andExpect(content().string(containsString("value=\"Doing\"")));
    }

    @Test
    void serviceProgrammingErrorsAreNotRenderedAsBadRequests() {
        when(projectService.listProjects()).thenReturn(List.of());
        when(projectService.createProject(any(ProjectRequest.class)))
                .thenThrow(new IllegalArgumentException("simulated programming error"));

        assertThatThrownBy(() -> mockMvc.perform(post("/projects")
                        .param("name", "Demo")
                        .param("projectPrefix", "KAN")
                        .param("workflowStateNames", "Backlog")))
                .hasRootCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getProjectsWithEditIdPrefillsEditFormAndOpensModal() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());
        when(projectService.getProject(PROJECT_ID)).thenReturn(projectResponse(
                new WorkflowStateResponse(BACKLOG_STATE_ID, "Backlog", 0),
                new WorkflowStateResponse(REVIEW_STATE_ID, "Review", 1)));

        mockMvc.perform(get("/projects").param("edit", PROJECT_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attribute("openProjectModal", "edit"))
                .andExpect(model().attribute("editingProjectId", PROJECT_ID))
                .andExpect(model().attribute("editProjectForm", new ProjectEditForm(
                        "Demo", "First board", "KAN",
                        List.of(new ProjectEditForm.WorkflowStateRow(BACKLOG_STATE_ID.toString(), "Backlog"),
                                new ProjectEditForm.WorkflowStateRow(REVIEW_STATE_ID.toString(), "Review")))))
                .andExpect(content().string(containsString("action=\"/projects/" + PROJECT_ID + "\"")))
                .andExpect(content().string(containsString("data-open=\"true\"")))
                .andExpect(content().string(containsString("name=\"states[0].id\"")))
                .andExpect(content().string(containsString("value=\"" + BACKLOG_STATE_ID + "\"")))
                .andExpect(content().string(containsString("name=\"states[1].id\"")))
                .andExpect(content().string(containsString("value=\"" + REVIEW_STATE_ID + "\"")))
                .andExpect(content().string(containsString("name=\"states[0].name\"")))
                .andExpect(content().string(containsString("value=\"Backlog\"")))
                .andExpect(content().string(containsString("name=\"states[1].name\"")))
                .andExpect(content().string(containsString("value=\"Review\"")));
    }

    @Test
    void getProjectsWithMissingEditProjectRendersNotFoundPage() throws Exception {
        when(projectService.getProject(PROJECT_ID)).thenThrow(new ProjectNotFoundException(PROJECT_ID));

        mockMvc.perform(get("/projects").param("edit", PROJECT_ID.toString()))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));

        verify(projectService, never()).listProjects();
    }

    @Test
    void updateProjectRedirectsToProjectsAndMapsStateRowsInOrder() throws Exception {
        mockMvc.perform(post("/projects/{projectId}", PROJECT_ID)
                        .param("name", "Renamed")
                        .param("description", "Second board")
                        .param("states[0].id", BACKLOG_STATE_ID.toString())
                        .param("states[0].name", "Backlog")
                        .param("states[1].id", "")
                        .param("states[1].name", "New State"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"));

        verify(projectService).updateProject(eq(PROJECT_ID),
                eq(new ProjectRequest("Renamed", "Second board", null, List.of(
                        new WorkflowStateRequest(BACKLOG_STATE_ID, "Backlog"),
                        new WorkflowStateRequest(null, "New State")))));
    }

    @Test
    void updateProjectKeepsEachStateIdPairedWithItsRow() throws Exception {
        mockMvc.perform(post("/projects/{projectId}", PROJECT_ID)
                        .param("name", "Renamed")
                        .param("states[0].name", "New State")
                        .param("states[1].id", BACKLOG_STATE_ID.toString())
                        .param("states[1].name", "Backlog"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"));

        verify(projectService).updateProject(eq(PROJECT_ID),
                eq(new ProjectRequest("Renamed", null, null, List.of(
                        new WorkflowStateRequest(null, "New State"),
                        new WorkflowStateRequest(BACKLOG_STATE_ID, "Backlog")))));
    }

    @Test
    void invalidUpdateProjectRerendersWithFieldErrorAndOpenEditModal() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());

        mockMvc.perform(post("/projects/{projectId}", PROJECT_ID)
                        .param("name", "")
                        .param("description", "Second board")
                        .param("states[0].id", BACKLOG_STATE_ID.toString())
                        .param("states[0].name", "Backlog"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("editProjectForm", "name"))
                .andExpect(model().attribute("openProjectModal", "edit"))
                .andExpect(model().attribute("editingProjectId", PROJECT_ID));

        verify(projectService, never()).updateProject(any(), any());
    }

    @Test
    void updateProjectRejectsTooLongDescriptionAndTooManyStates() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());

        mockMvc.perform(post("/projects/{projectId}", PROJECT_ID)
                        .param("name", "Renamed")
                        .param("description", "a".repeat(2001))
                        .param("states[0].id", BACKLOG_STATE_ID.toString())
                        .param("states[0].name", "Backlog"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("editProjectForm", "description"))
                .andExpect(model().attribute("openProjectModal", "edit"))
                .andExpect(model().attribute("editingProjectId", PROJECT_ID));

        var request = post("/projects/{projectId}", PROJECT_ID)
                .param("name", "Renamed");
        for (int i = 0; i < 21; i++) {
            request.param("states[" + i + "].id", "");
            request.param("states[" + i + "].name", "State " + i);
        }
        mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("editProjectForm", "states"))
                .andExpect(model().attribute("openProjectModal", "edit"))
                .andExpect(model().attribute("editingProjectId", PROJECT_ID));

        verify(projectService, never()).updateProject(any(), any());
    }

    @Test
    void updateProjectRejectsBlankStateNameAndPreservesRows() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());

        mockMvc.perform(post("/projects/{projectId}", PROJECT_ID)
                        .param("name", "Renamed")
                        .param("states[0].id", BACKLOG_STATE_ID.toString())
                        .param("states[0].name", "   ")
                        .param("states[1].id", "")
                        .param("states[1].name", "New State"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("editProjectForm",
                        "states[0].name"))
                .andExpect(model().attribute("openProjectModal", "edit"))
                .andExpect(model().attribute("editingProjectId", PROJECT_ID))
                .andExpect(content().string(containsString("data-open=\"true\"")))
                .andExpect(content().string(containsString("value=\"" + BACKLOG_STATE_ID + "\"")))
                .andExpect(content().string(containsString("value=\"New State\"")))
                .andExpect(content().string(containsString("State name is required.")));

        verify(projectService, never()).updateProject(any(), any());
    }

    @Test
    void updateProjectRejectsInvalidStateIdString() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());

        mockMvc.perform(post("/projects/{projectId}", PROJECT_ID)
                        .param("name", "Renamed")
                        .param("states[0].id", "not-a-uuid")
                        .param("states[0].name", "Review"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("editProjectForm", "states[0].id"))
                .andExpect(model().attribute("openProjectModal", "edit"))
                .andExpect(model().attribute("editingProjectId", PROJECT_ID))
                .andExpect(content().string(containsString("Workflow state id is invalid.")))
                .andExpect(content().string(containsString("value=\"Review\"")));

        verify(projectService, never()).updateProject(any(), any());
    }

    @Test
    void updateProjectReportsAStateStillInUseInTheEditModal() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());
        when(projectService.updateProject(eq(PROJECT_ID), any(ProjectRequest.class)))
                .thenThrow(new WorkflowStateInUseException(PROJECT_ID, BACKLOG_STATE_ID));

        mockMvc.perform(post("/projects/{projectId}", PROJECT_ID)
                        .param("name", "Renamed")
                        .param("states[0].id", REVIEW_STATE_ID.toString())
                        .param("states[0].name", "Review"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("editProjectForm", "states"))
                .andExpect(model().attribute("openProjectModal", "edit"))
                .andExpect(model().attribute("editingProjectId", PROJECT_ID))
                .andExpect(content().string(containsString("still contains tasks")))
                .andExpect(content().string(containsString("value=\"" + REVIEW_STATE_ID + "\"")))
                .andExpect(content().string(containsString("value=\"Review\"")));
    }

    @Test
    void updateProjectReportsUnknownStateAsNotFoundPage() throws Exception {
        when(projectService.updateProject(eq(PROJECT_ID), any(ProjectRequest.class)))
                .thenThrow(new WorkflowStateNotFoundException(PROJECT_ID, REVIEW_STATE_ID));

        mockMvc.perform(post("/projects/{projectId}", PROJECT_ID)
                        .param("name", "Renamed")
                        .param("states[0].id", REVIEW_STATE_ID.toString())
                        .param("states[0].name", "Review"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
    }

    @Test
    void deleteProjectRedirectsToProjects() throws Exception {
        mockMvc.perform(post("/projects/{projectId}/delete", PROJECT_ID))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"));

        verify(projectService).deleteProject(PROJECT_ID);
    }

    @Test
    void missingProjectRendersNotFoundPage() throws Exception {
        when(projectService.updateProject(eq(PROJECT_ID), any(ProjectRequest.class)))
                .thenThrow(new ProjectNotFoundException(PROJECT_ID));

        mockMvc.perform(post("/projects/{projectId}", PROJECT_ID)
                        .param("name", "Demo")
                        .param("states[0].id", BACKLOG_STATE_ID.toString())
                        .param("states[0].name", "Backlog"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
    }

    @Test
    void nonUuidPathSegmentRendersBadRequestPage() throws Exception {
        mockMvc.perform(post("/projects/not-a-uuid").param("name", "Demo"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"));
    }

    @Test
    void projectContentIsEscaped() throws Exception {
        String hostile = "<script>alert('x')</script>";
        when(projectService.listProjects()).thenReturn(List.of(
                new ProjectSummaryResponse(PROJECT_ID, "KAN", hostile, hostile, 0, UPDATED_AT)));

        mockMvc.perform(get("/projects"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;script&gt;alert")))
                .andExpect(content().string(not(containsString(hostile))));
    }

    @Test
    void workflowStateNamesAreEscapedInEditModal() throws Exception {
        String hostile = "<script>alert('x')</script>";
        when(projectService.listProjects()).thenReturn(List.of());
        when(projectService.getProject(PROJECT_ID)).thenReturn(projectResponse(
                new WorkflowStateResponse(BACKLOG_STATE_ID, hostile, 0)));

        mockMvc.perform(get("/projects").param("edit", PROJECT_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;script&gt;alert")))
                .andExpect(content().string(not(containsString(hostile))));
    }

    @Test
    void regularUserDoesNotSeeProjectMutationControls() throws Exception {
        when(accountService.currentAccount()).thenReturn(new AccountResponse(
                MANAGER_ID, "member", "member@example.test", UserRole.USER, true, CREATED_AT));
        when(projectService.listProjects()).thenReturn(List.of(
                new ProjectSummaryResponse(PROJECT_ID, "KAN", "Demo", "First board", 2, UPDATED_AT)));

        mockMvc.perform(get("/projects"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Demo")))
                .andExpect(content().string(containsString("Open board")))
                .andExpect(content().string(not(containsString("New project"))))
                .andExpect(content().string(not(containsString("Create your first project"))))
                .andExpect(content().string(not(containsString("id=\"project-create-modal\""))))
                .andExpect(content().string(not(containsString("href=\"/projects?edit=" + PROJECT_ID + "\""))))
                .andExpect(content().string(not(containsString("action=\"/projects/" + PROJECT_ID + "/delete\""))));
    }

    @Test
    void regularUserCannotCreateProjectThroughThePage() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());
        when(projectService.createProject(any(ProjectRequest.class)))
                .thenThrow(new ForbiddenOperationException(
                        "Only administrators and project managers can create projects."));

        mockMvc.perform(post("/projects")
                        .param("name", "Demo")
                        .param("projectPrefix", "KAN")
                        .param("workflowStateNames", "Backlog"))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));
    }

    @Test
    void regularUserCannotDeleteProjectThroughThePage() throws Exception {
        org.mockito.Mockito.doThrow(new ForbiddenOperationException(
                        "Only administrators and project managers can modify or delete projects."))
                .when(projectService).deleteProject(PROJECT_ID);

        mockMvc.perform(post("/projects/{projectId}/delete", PROJECT_ID))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));
    }

    private static ProjectResponse projectResponse(WorkflowStateResponse... states) {
        return new ProjectResponse(PROJECT_ID, "KAN", "Demo", "First board", CREATED_AT, UPDATED_AT,
                List.of(states));
    }
}
