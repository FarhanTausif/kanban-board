package com.example.kanban.controller;

import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.ProjectSummaryResponse;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.ProjectPrefixAlreadyUsedException;
import com.example.kanban.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(ProjectPageController.class)
class ProjectPageControllerTest {

    private static final UUID PROJECT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Instant UPDATED_AT = Instant.parse("2026-02-02T10:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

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
                .andExpect(content().string(containsString("/vendor/bootstrap/bootstrap.min.css")))
                .andExpect(content().string(not(containsString("cdn.jsdelivr.net"))));
    }

    @Test
    void vendoredBootstrapAssetsAreServedLocally() throws Exception {
        mockMvc.perform(get("/vendor/bootstrap/bootstrap.min.css"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/css"))
                .andExpect(content().string(containsString("Bootstrap  v5.3.9")));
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
                        .param("projectPrefix", "kan"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"));

        verify(projectService).createProject(eq(new ProjectRequest("Demo", "First board", "kan")));
        verify(projectService, never()).listProjects();
    }

    @Test
    void invalidCreateProjectRerendersWithFieldErrorAndOpenModal() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());

        mockMvc.perform(post("/projects")
                        .param("name", "   ")
                        .param("description", "First board")
                        .param("projectPrefix", "KAN"))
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
                        .param("projectPrefix", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("createProjectForm", "projectPrefix"))
                .andExpect(model().attribute("openProjectModal", "create"));

        verify(projectService, never()).createProject(any());
    }

    @Test
    void duplicatePrefixRerendersTheCreateModalWithAnError() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());
        when(projectService.createProject(any(ProjectRequest.class)))
                .thenThrow(new ProjectPrefixAlreadyUsedException("KAN"));

        mockMvc.perform(post("/projects")
                        .param("name", "Demo")
                        .param("projectPrefix", "KAN"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("createProjectForm", "projectPrefix"))
                .andExpect(model().attribute("openProjectModal", "create"))
                .andExpect(content().string(containsString("already used by another project")));
    }

    @Test
    void updateProjectRedirectsToProjects() throws Exception {
        mockMvc.perform(post("/projects/{projectId}", PROJECT_ID)
                        .param("name", "Renamed")
                        .param("description", "Second board"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"));

        verify(projectService).updateProject(eq(PROJECT_ID),
                eq(new ProjectRequest("Renamed", "Second board", null)));
    }

    @Test
    void invalidUpdateProjectRerendersWithFieldErrorAndOpenEditModal() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of());

        mockMvc.perform(post("/projects/{projectId}", PROJECT_ID)
                        .param("name", "")
                        .param("description", "Second board"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeHasFieldErrors("editProjectForm", "name"))
                .andExpect(model().attribute("openProjectModal", "edit"))
                .andExpect(model().attribute("editingProjectId", PROJECT_ID));

        verify(projectService, never()).updateProject(any(), any());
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

        mockMvc.perform(post("/projects/{projectId}", PROJECT_ID).param("name", "Demo"))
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
}
