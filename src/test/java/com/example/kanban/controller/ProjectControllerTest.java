package com.example.kanban.controller;

import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.ProjectResponse;
import com.example.kanban.dto.ProjectSummaryResponse;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.ProjectPrefixAlreadyUsedException;
import com.example.kanban.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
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

@WebMvcTest(ProjectController.class)
class ProjectControllerTest {

    private static final UUID PROJECT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Instant CREATED_AT = Instant.parse("2026-02-01T09:00:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-02-02T10:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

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
    void getProjectReturnsProjectBody() throws Exception {
        when(projectService.getProject(PROJECT_ID)).thenReturn(
                new ProjectResponse(PROJECT_ID, "KAN", "Demo", "First board", CREATED_AT, UPDATED_AT));

        mockMvc.perform(get("/api/v1/projects/{projectId}", PROJECT_ID))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(PROJECT_ID.toString()))
                .andExpect(jsonPath("$.projectPrefix").value("KAN"))
                .andExpect(jsonPath("$.name").value("Demo"))
                .andExpect(jsonPath("$.createdAt").value("2026-02-01T09:00:00Z"))
                .andExpect(jsonPath("$.updatedAt").value("2026-02-02T10:30:00Z"));
    }

    @Test
    void updateProjectReturnsUpdatedBody() throws Exception {
        when(projectService.updateProject(eq(PROJECT_ID), any(ProjectRequest.class))).thenReturn(
                new ProjectResponse(PROJECT_ID, "KAN", "Renamed", "Second board", CREATED_AT, UPDATED_AT));

        mockMvc.perform(put("/api/v1/projects/{projectId}", PROJECT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Renamed", "description": "Second board"}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.name").value("Renamed"))
                .andExpect(jsonPath("$.description").value("Second board"));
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
}
