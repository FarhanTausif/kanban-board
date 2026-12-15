package com.example.kanban.controller;

import com.example.kanban.support.LocalUserFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * One full-path test: real controllers, services, repositories, Flyway schema, and Jackson over the test
 * database. The slice tests cover the HTTP contract in detail; this proves the pieces are wired together.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RestApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void seedLocalUser() {
        LocalUserFixture.insert(jdbcTemplate);
    }

    @Test
    void projectAndTaskLifecycleRunsThroughTheRealServiceLayer() throws Exception {
        String projectId = idFrom(mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Integration", "description": "Full path", "projectPrefix": "INT"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andReturn().getResponse().getHeader("Location"));

        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(projectId)))
                .andExpect(jsonPath("$[?(@.id == '" + projectId + "')].name", hasItem("Integration")));

        String taskId = idFrom(mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Write the API", "priority": "HIGH"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));

        mockMvc.perform(get("/api/v1/projects/{projectId}/board", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectPrefix").value("INT"))
                .andExpect(jsonPath("$.projectName").value("Integration"))
                .andExpect(jsonPath("$.columns[0].stateName").value("Backlog"))
                .andExpect(jsonPath("$.columns[0].position").value(0))
                .andExpect(jsonPath("$.columns[0].tasks[0].id").value(taskId))
                .andExpect(jsonPath("$.columns[0].tasks[0].ticketKey").value("INT-1"))
                .andExpect(jsonPath("$.columns[0].tasks[0].stateName").value("Backlog"))
                .andExpect(jsonPath("$.columns[0].tasks[0].priority").value("HIGH"))
                .andExpect(jsonPath("$.columns[6].stateName").value("Done"));

        String doneStateId = stateId(projectId, "Done");
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/state", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"stateId": "%s"}
                                """.formatted(doneStateId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stateId").value(doneStateId))
                .andExpect(jsonPath("$.stateName").value("Done"))
                .andExpect(jsonPath("$.position").value(0));

        mockMvc.perform(delete("/api/v1/projects/{projectId}", projectId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/projects/{projectId}", projectId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void taskFromAnotherProjectIsReportedAsMissing() throws Exception {
        String firstProjectId = createProject("First");
        String secondProjectId = createProject("Second");
        String taskId = idFrom(mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", firstProjectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Scoped task"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}", secondProjectId, taskId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/not-found"));
    }

    @Test
    void userDirectoryExposesSeededAccountsWithoutCredentials() throws Exception {
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[?(@.id == '" + LocalUserFixture.LOCAL_USER_ID + "')].username",
                        hasItem(LocalUserFixture.LOCAL_USERNAME)))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    void duplicateProjectPrefixIsRejectedAsConflict() throws Exception {
        createProject("KAN");

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Second", "projectPrefix": "KAN"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/conflict"));
    }

    private String stateId(String projectId, String name) {
        return jdbcTemplate.queryForObject(
                "SELECT id::text FROM workflow_states WHERE project_id = ?::uuid AND lower(name) = lower(?)",
                String.class, UUID.fromString(projectId), name);
    }

    private String createProject(String name) throws Exception {
        return idFrom(mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"" + name + "\", \"projectPrefix\": \""
                                + prefixFor(name) + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));
    }

    private static String prefixFor(String name) {
        return name.substring(0, Math.min(10, name.length())).toUpperCase();
    }

    private static String idFrom(String location) {
        assertThat(location).as("Location header").isNotNull();
        return location.substring(location.lastIndexOf('/') + 1);
    }
}
