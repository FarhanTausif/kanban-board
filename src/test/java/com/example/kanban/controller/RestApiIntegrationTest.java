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
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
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
                .andExpect(jsonPath("$.columns[0].tasks[0].type").value("TASK"))
                .andExpect(jsonPath("$.columns[0].tasks[0].reporterId")
                        .value(LocalUserFixture.LOCAL_USER_ID.toString()))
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
    void projectWorkflowStatesCanBeConfiguredEditedAndProtectedWhileInUse() throws Exception {
        String projectId = idFrom(mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Custom", "projectPrefix": "CST",
                                 "workflowStates": ["Triage", "Doing", "Done"]}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));

        mockMvc.perform(get("/api/v1/projects/{projectId}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workflowStates", hasSize(3)))
                .andExpect(jsonPath("$.workflowStates[0].id").exists())
                .andExpect(jsonPath("$.workflowStates[0].name").value("Triage"))
                .andExpect(jsonPath("$.workflowStates[0].position").value(0))
                .andExpect(jsonPath("$.workflowStates[1].id").exists())
                .andExpect(jsonPath("$.workflowStates[1].name").value("Doing"))
                .andExpect(jsonPath("$.workflowStates[1].position").value(1))
                .andExpect(jsonPath("$.workflowStates[2].id").exists())
                .andExpect(jsonPath("$.workflowStates[2].name").value("Done"))
                .andExpect(jsonPath("$.workflowStates[2].position").value(2));

        String triageId = stateId(projectId, "Triage");
        String doneId = stateId(projectId, "Done");

        String taskId = idFrom(mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Triage me"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stateId").value(triageId))
                .andExpect(jsonPath("$.stateName").value("Triage"));

        mockMvc.perform(put("/api/v1/projects/{projectId}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Custom", "description": "Reordered",
                                 "workflowStates": [
                                   {"id": "%s", "name": "Completed"},
                                   {"id": "%s", "name": "Intake"},
                                   {"name": "Blocked"}
                                 ]}
                                """.formatted(doneId, triageId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Reordered"))
                .andExpect(jsonPath("$.workflowStates", hasSize(3)))
                .andExpect(jsonPath("$.workflowStates[0].id").value(doneId))
                .andExpect(jsonPath("$.workflowStates[0].name").value("Completed"))
                .andExpect(jsonPath("$.workflowStates[0].position").value(0))
                .andExpect(jsonPath("$.workflowStates[1].id").value(triageId))
                .andExpect(jsonPath("$.workflowStates[1].name").value("Intake"))
                .andExpect(jsonPath("$.workflowStates[1].position").value(1))
                .andExpect(jsonPath("$.workflowStates[2].id").exists())
                .andExpect(jsonPath("$.workflowStates[2].name").value("Blocked"))
                .andExpect(jsonPath("$.workflowStates[2].position").value(2));

        mockMvc.perform(get("/api/v1/projects/{projectId}/board", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns", hasSize(3)))
                .andExpect(jsonPath("$.columns[0].stateName").value("Completed"))
                .andExpect(jsonPath("$.columns[1].stateId").value(triageId))
                .andExpect(jsonPath("$.columns[1].stateName").value("Intake"))
                .andExpect(jsonPath("$.columns[1].tasks[0].stateName").value("Intake"))
                .andExpect(jsonPath("$.columns[2].stateName").value("Blocked"));

        mockMvc.perform(put("/api/v1/projects/{projectId}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Changed",
                                 "workflowStates": [
                                   {"id": "%s", "name": "Completed"},
                                   {"name": "New"}
                                 ]}
                                """.formatted(doneId)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/conflict"))
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(get("/api/v1/projects/{projectId}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Custom"))
                .andExpect(jsonPath("$.workflowStates", hasSize(3)))
                .andExpect(jsonPath("$.workflowStates[1].name").value("Intake"));

        mockMvc.perform(put("/api/v1/projects/{projectId}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Custom",
                                 "workflowStates": [{"id": "%s", "name": "Completed"}]}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/not-found"));

        String blockedId = stateId(projectId, "Blocked");
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/state", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"stateId": "%s"}
                                """.formatted(blockedId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stateId").value(blockedId))
                .andExpect(jsonPath("$.stateName").value("Blocked"));
    }

    @Test
    void ticketMetadataAndUserReferencesRoundTripAcrossCreateAndUpdate() throws Exception {
        String projectId = idFrom(mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Metadata", "projectPrefix": "META"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));
        String localUserId = LocalUserFixture.LOCAL_USER_ID.toString();

        String taskId = idFrom(mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Fix login", "type": "BUG", "storyPoints": 5,
                                 "assigneeId": "%s", "testerId": "%s"}
                                """.formatted(localUserId, localUserId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("BUG"))
                .andExpect(jsonPath("$.storyPoints").value(5))
                .andExpect(jsonPath("$.assigneeId").value(localUserId))
                .andExpect(jsonPath("$.reporterId").value(localUserId))
                .andExpect(jsonPath("$.testerId").value(localUserId));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Fix login", "priority": "HIGH", "type": "STORY",
                                 "storyPoints": 8, "assigneeId": null, "testerId": null}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("STORY"))
                .andExpect(jsonPath("$.storyPoints").value(8))
                .andExpect(jsonPath("$.assigneeId").value(nullValue()))
                .andExpect(jsonPath("$.reporterId").value(localUserId))
                .andExpect(jsonPath("$.testerId").value(nullValue()));

        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Missing assignee", "assigneeId": "%s"}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"));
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

    @Test
    void tasksCanBeReorderedWithinAColumnAndInvalidPositionsAreRejected() throws Exception {
        String projectId = createProject("Reorder");
        String first = createTask(projectId, "First");
        String second = createTask(projectId, "Second");
        String third = createTask(projectId, "Third");

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].id").value(first))
                .andExpect(jsonPath("$[0].position").value(0))
                .andExpect(jsonPath("$[1].id").value(second))
                .andExpect(jsonPath("$[1].position").value(1))
                .andExpect(jsonPath("$[2].id").value(third))
                .andExpect(jsonPath("$[2].position").value(2));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/position", projectId, third)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"position": 0}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(third))
                .andExpect(jsonPath("$.position").value(0));

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(third))
                .andExpect(jsonPath("$[0].position").value(0))
                .andExpect(jsonPath("$[1].id").value(first))
                .andExpect(jsonPath("$[1].position").value(1))
                .andExpect(jsonPath("$[2].id").value(second))
                .andExpect(jsonPath("$[2].position").value(2));

        mockMvc.perform(get("/api/v1/projects/{projectId}/board", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns[0].tasks[0].id").value(third))
                .andExpect(jsonPath("$.columns[0].tasks[0].position").value(0))
                .andExpect(jsonPath("$.columns[0].tasks[1].id").value(first))
                .andExpect(jsonPath("$.columns[0].tasks[2].id").value(second));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/position", projectId, first)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"position": 9}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"));

        String otherProjectId = createProject("ReorderOther");
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/position", otherProjectId, first)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"position": 0}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/not-found"));
    }

    private String createTask(String projectId, String title) throws Exception {
        return idFrom(mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"" + title + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));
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
