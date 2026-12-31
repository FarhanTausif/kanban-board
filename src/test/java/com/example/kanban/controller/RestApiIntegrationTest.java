package com.example.kanban.controller;

import com.example.kanban.config.KanbanUserDetails;
import com.example.kanban.model.UserRole;
import com.example.kanban.support.AccountFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static com.example.kanban.support.TestCsrf.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * One full-path test: real controllers, services, repositories, Flyway schema, Spring Security, and Jackson
 * over the test database. Requests authenticate as a concrete {@link KanbanUserDetails} principal and send a
 * valid CSRF token, matching the production filter chain.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RestApiIntegrationTest {

    private static final UUID OTHER_USER_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final String OTHER_USERNAME = "other";
    private static final String OTHER_EMAIL = "other@example.test";
    private static final UUID ADMIN_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_EMAIL = "admin@example.test";
    private static final UUID SECOND_MANAGER_ID = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
    private static final String SECOND_MANAGER_USERNAME = "manager";
    private static final String SECOND_MANAGER_EMAIL = "manager@example.test";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void seedAccounts() {
        AccountFixture.insert(jdbcTemplate, AccountFixture.DEFAULT_USER_ID, AccountFixture.DEFAULT_USERNAME,
                AccountFixture.DEFAULT_EMAIL, "PROJECT_MANAGER", true);
        AccountFixture.insert(jdbcTemplate, OTHER_USER_ID, OTHER_USERNAME, OTHER_EMAIL, "USER", true);
        AccountFixture.insert(jdbcTemplate, ADMIN_ID, ADMIN_USERNAME, ADMIN_EMAIL, "ADMIN", true);
        AccountFixture.insert(jdbcTemplate, SECOND_MANAGER_ID, SECOND_MANAGER_USERNAME,
                SECOND_MANAGER_EMAIL, "PROJECT_MANAGER", true);
    }

    @Test
    void projectAndTaskLifecycleRunsThroughTheRealServiceLayer() throws Exception {
        String projectId = idFrom(mockMvc.perform(post("/api/v1/projects")
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Integration", "description": "Full path", "projectPrefix": "INT"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andReturn().getResponse().getHeader("Location"));

        mockMvc.perform(get("/api/v1/projects").with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(projectId)))
                .andExpect(jsonPath("$[?(@.id == '" + projectId + "')].name", hasItem("Integration")));

        String taskId = idFrom(mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Write the API", "priority": "HIGH"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));

        mockMvc.perform(get("/api/v1/projects/{projectId}/board", projectId).with(owner()))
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
                        .value(AccountFixture.DEFAULT_USER_ID.toString()))
                .andExpect(jsonPath("$.columns[0].tasks[0].priority").value("HIGH"))
                .andExpect(jsonPath("$.columns[6].stateName").value("Done"));

        String doneStateId = stateId(projectId, "Done");
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/state", projectId, taskId)
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"stateId": "%s"}
                                """.formatted(doneStateId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stateId").value(doneStateId))
                .andExpect(jsonPath("$.stateName").value("Done"))
                .andExpect(jsonPath("$.position").value(0));

        mockMvc.perform(delete("/api/v1/projects/{projectId}", projectId).with(owner()).with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/projects/{projectId}", projectId).with(owner()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void unauthenticatedApiRequestsGetA401ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/unauthorized"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.instance").value("/api/v1/projects"));
    }

    @Test
    void apiMutationsRequireACsrfToken() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .with(owner())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "No CSRF", "projectPrefix": "NOCSRF"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/forbidden"))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void projectsAndTasksAreIsolatedBetweenOwners() throws Exception {
        String ownerProjectId = createProject("Owner board");
        String ownerTaskId = createTask(ownerProjectId, "Owner task");

        mockMvc.perform(get("/api/v1/projects").with(other()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", org.hamcrest.Matchers.not(hasItem(ownerProjectId))));

        mockMvc.perform(get("/api/v1/projects/{projectId}", ownerProjectId).with(other()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/not-found"));

        mockMvc.perform(get("/api/v1/projects/{projectId}/board", ownerProjectId).with(other()))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}", ownerProjectId, ownerTaskId)
                        .with(other()))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/projects/{projectId}", ownerProjectId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Hijacked"}
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/projects/{projectId}", ownerProjectId).with(other()).with(csrf()))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/projects/{projectId}", ownerProjectId).with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Owner board"));
    }

    @Test
    void taskFromAnotherProjectIsReportedAsMissing() throws Exception {
        String firstProjectId = createProject("First");
        String secondProjectId = createProject("Second");
        String taskId = createTask(firstProjectId, "Scoped task");

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}", secondProjectId, taskId)
                        .with(owner()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/not-found"));
    }

    @Test
    void userDirectoryExposesSeededAccountsWithoutCredentials() throws Exception {
        mockMvc.perform(get("/api/v1/users").with(owner()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[?(@.id == '" + AccountFixture.DEFAULT_USER_ID + "')].username",
                        hasItem(AccountFixture.DEFAULT_USERNAME)))
                .andExpect(jsonPath("$[?(@.id == '" + OTHER_USER_ID + "')].username",
                        hasItem(OTHER_USERNAME)))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$[0].email").doesNotExist());
    }

    @Test
    void projectWorkflowStatesCanBeConfiguredEditedAndProtectedWhileInUse() throws Exception {
        String projectId = idFrom(mockMvc.perform(post("/api/v1/projects")
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Custom", "projectPrefix": "CST",
                                 "workflowStates": ["Triage", "Doing", "Done"]}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));

        mockMvc.perform(get("/api/v1/projects/{projectId}", projectId).with(owner()))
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

        String taskId = createTask(projectId, "Triage me");

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stateId").value(triageId))
                .andExpect(jsonPath("$.stateName").value("Triage"));

        mockMvc.perform(put("/api/v1/projects/{projectId}", projectId)
                        .with(owner()).with(csrf())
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

        mockMvc.perform(get("/api/v1/projects/{projectId}/board", projectId).with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns", hasSize(3)))
                .andExpect(jsonPath("$.columns[0].stateName").value("Completed"))
                .andExpect(jsonPath("$.columns[1].stateId").value(triageId))
                .andExpect(jsonPath("$.columns[1].stateName").value("Intake"))
                .andExpect(jsonPath("$.columns[1].tasks[0].stateName").value("Intake"))
                .andExpect(jsonPath("$.columns[2].stateName").value("Blocked"));

        mockMvc.perform(put("/api/v1/projects/{projectId}", projectId)
                        .with(owner()).with(csrf())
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

        mockMvc.perform(get("/api/v1/projects/{projectId}", projectId).with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Custom"))
                .andExpect(jsonPath("$.workflowStates", hasSize(3)))
                .andExpect(jsonPath("$.workflowStates[1].name").value("Intake"));

        mockMvc.perform(put("/api/v1/projects/{projectId}", projectId)
                        .with(owner()).with(csrf())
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
                        .with(owner()).with(csrf())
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
        String projectId = createProject("Metadata");
        String ownerId = AccountFixture.DEFAULT_USER_ID.toString();

        String taskId = idFrom(mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Fix login", "type": "BUG", "storyPoints": 5,
                                 "assigneeId": "%s", "testerId": "%s"}
                                """.formatted(ownerId, ownerId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("BUG"))
                .andExpect(jsonPath("$.storyPoints").value(5))
                .andExpect(jsonPath("$.assigneeId").value(ownerId))
                .andExpect(jsonPath("$.reporterId").value(ownerId))
                .andExpect(jsonPath("$.testerId").value(ownerId));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Fix login", "priority": "HIGH", "type": "STORY",
                                 "storyPoints": 8, "assigneeId": null, "testerId": null}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("STORY"))
                .andExpect(jsonPath("$.storyPoints").value(8))
                .andExpect(jsonPath("$.assigneeId").value(nullValue()))
                .andExpect(jsonPath("$.reporterId").value(ownerId))
                .andExpect(jsonPath("$.testerId").value(nullValue()));

        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .with(owner()).with(csrf())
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
                        .with(owner()).with(csrf())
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

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks", projectId).with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].id").value(first))
                .andExpect(jsonPath("$[0].position").value(0))
                .andExpect(jsonPath("$[1].id").value(second))
                .andExpect(jsonPath("$[1].position").value(1))
                .andExpect(jsonPath("$[2].id").value(third))
                .andExpect(jsonPath("$[2].position").value(2));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/position", projectId, third)
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"position": 0}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(third))
                .andExpect(jsonPath("$.position").value(0));

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks", projectId).with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(third))
                .andExpect(jsonPath("$[0].position").value(0))
                .andExpect(jsonPath("$[1].id").value(first))
                .andExpect(jsonPath("$[1].position").value(1))
                .andExpect(jsonPath("$[2].id").value(second))
                .andExpect(jsonPath("$[2].position").value(2));

        mockMvc.perform(get("/api/v1/projects/{projectId}/board", projectId).with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns[0].tasks[0].id").value(third))
                .andExpect(jsonPath("$.columns[0].tasks[0].position").value(0))
                .andExpect(jsonPath("$.columns[0].tasks[1].id").value(first))
                .andExpect(jsonPath("$.columns[0].tasks[2].id").value(second));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/position", projectId, first)
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"position": 9}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"));

        String otherProjectId = createProject("ReorderOther");
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/position", otherProjectId, first)
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"position": 0}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/not-found"));
    }

    @Test
    void regularUserCannotCreateProjectsAndCannotModifyAccessibleProjects() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Member project", "projectPrefix": "MEMBER"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/forbidden"));

        String projectId = createProject("Owned by manager");

        mockMvc.perform(put("/api/v1/projects/{projectId}", projectId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Inaccessible"}
                                """))
                .andExpect(status().isNotFound());

        addMember(owner(), projectId, OTHER_USER_ID);

        mockMvc.perform(get("/api/v1/projects/{projectId}", projectId).with(other()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Owned by manager"));

        mockMvc.perform(put("/api/v1/projects/{projectId}", projectId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Forbidden rename"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/forbidden"));

        mockMvc.perform(delete("/api/v1/projects/{projectId}", projectId).with(other()).with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/forbidden"));
    }

    @Test
    void projectManagerMustBeAMemberToManageAProject() throws Exception {
        String projectId = createProject("Manager scoped");

        mockMvc.perform(get("/api/v1/projects/{projectId}", projectId).with(secondManager()))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/v1/projects/{projectId}", projectId)
                        .with(secondManager()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Denied"}
                                """))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/projects/{projectId}/members", projectId)
                        .with(secondManager()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": \"" + OTHER_USER_ID + "\"}"))
                .andExpect(status().isNotFound());

        addMember(owner(), projectId, SECOND_MANAGER_ID);

        mockMvc.perform(get("/api/v1/projects/{projectId}", projectId).with(secondManager()))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/projects/{projectId}", projectId)
                        .with(secondManager()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Managed"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Managed"));
        mockMvc.perform(post("/api/v1/projects/{projectId}/members", projectId)
                        .with(secondManager()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": \"" + OTHER_USER_ID + "\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void projectMemberCanWorkWithTicketsButOnlyModifiesOwnTickets() throws Exception {
        String projectId = createProject("Shared board");
        String ownerTaskId = createTask(projectId, "Owner ticket");
        String doneStateId = stateId(projectId, "Done");
        addMember(owner(), projectId, OTHER_USER_ID);

        mockMvc.perform(get("/api/v1/projects/{projectId}/board", projectId).with(other()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns[0].tasks[0].id").value(ownerTaskId));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, ownerTaskId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Hijacked", "priority": "HIGH"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/forbidden"));
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/state", projectId, ownerTaskId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stateId\": \"" + doneStateId + "\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/position", projectId, ownerTaskId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"position\": 0}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, ownerTaskId)
                        .with(other()).with(csrf()))
                .andExpect(status().isForbidden());

        String memberTaskId = idFrom(mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Member ticket\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, memberTaskId)
                        .with(other()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reporterId").value(OTHER_USER_ID.toString()));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, memberTaskId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Member edited", "priority": "HIGH"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Member edited"));
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/position", projectId, memberTaskId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"position\": 0}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/projects/{projectId}/members", projectId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": \"" + ADMIN_ID + "\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/projects/{projectId}/members/{userId}", projectId, OTHER_USER_ID)
                        .with(other()).with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, memberTaskId)
                        .with(other()).with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    void ownerManagesMembershipAndManagersCanModifyAnyAccessibleTicket() throws Exception {
        String projectId = createProject("Membership");
        String ownerTaskId = createTask(projectId, "Owner ticket");

        String memberLocation = mockMvc.perform(post("/api/v1/projects/{projectId}/members", projectId)
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": \"" + OTHER_USER_ID + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andReturn().getResponse().getHeader("Location");
        assertThat(memberLocation).endsWith("/api/v1/projects/" + projectId + "/members/" + OTHER_USER_ID);

        mockMvc.perform(get("/api/v1/projects/{projectId}/members", projectId).with(other()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].userId").value(OTHER_USER_ID.toString()))
                .andExpect(jsonPath("$[0].username").value(OTHER_USERNAME))
                .andExpect(jsonPath("$[0].projectId").value(projectId))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());

        mockMvc.perform(post("/api/v1/projects/{projectId}/members", projectId)
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": \"" + OTHER_USER_ID + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"));
        mockMvc.perform(post("/api/v1/projects/{projectId}/members", projectId)
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": \"" + AccountFixture.DEFAULT_USER_ID + "\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/projects/{projectId}/members", projectId)
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": \"" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isBadRequest());

        addMember(owner(), projectId, SECOND_MANAGER_ID);
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, ownerTaskId)
                        .with(secondManager()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Manager edit", "priority": "HIGH"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Manager edit"));

        mockMvc.perform(delete("/api/v1/projects/{projectId}/members/{userId}", projectId, OTHER_USER_ID)
                        .with(owner()).with(csrf()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/projects/{projectId}", projectId).with(other()))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/projects/{projectId}/members/{userId}", projectId, OTHER_USER_ID)
                        .with(owner()).with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/not-found"));
    }

    @Test
    void regularMemberCanOnlyAssignOrTestProjectAccessibleAccounts() throws Exception {
        String projectId = createProject("Assignment access");
        addMember(owner(), projectId, OTHER_USER_ID);

        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Outside assignee", "assigneeId": "%s"}
                                """.formatted(SECOND_MANAGER_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"));
        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Outside tester", "testerId": "%s"}
                                """.formatted(SECOND_MANAGER_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"));

        String taskId = idFrom(mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Member ticket\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Member ticket", "priority": "MEDIUM", "assigneeId": "%s"}
                                """.formatted(SECOND_MANAGER_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"));
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Member ticket", "priority": "MEDIUM", "testerId": "%s"}
                                """.formatted(SECOND_MANAGER_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/validation"));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .with(other()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Member ticket", "priority": "MEDIUM",
                                 "assigneeId": "%s", "testerId": "%s"}
                                """.formatted(OTHER_USER_ID, AccountFixture.DEFAULT_USER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").value(OTHER_USER_ID.toString()))
                .andExpect(jsonPath("$.testerId").value(AccountFixture.DEFAULT_USER_ID.toString()));

        mockMvc.perform(get("/api/v1/projects/{projectId}/members", projectId).with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].userId").value(OTHER_USER_ID.toString()));
        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks", projectId).with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void managerAndAdminAutoAddOutsidersAndUnassignmentKeepsMembership() throws Exception {
        UUID outsiderId = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee");
        AccountFixture.insert(jdbcTemplate, outsiderId, "outsider", "outsider@example.test", "USER", true);
        String projectId = createProject("Auto membership");

        String taskId = idFrom(mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Auto members", "assigneeId": "%s", "testerId": "%s"}
                                """.formatted(SECOND_MANAGER_ID, outsiderId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));

        mockMvc.perform(get("/api/v1/projects/{projectId}/members", projectId).with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.userId == '" + SECOND_MANAGER_ID + "')]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.userId == '" + outsiderId + "')]", hasSize(1)));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Unassigned assignee", "priority": "MEDIUM",
                                 "assigneeId": null, "testerId": "%s"}
                                """.formatted(outsiderId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").value(nullValue()))
                .andExpect(jsonPath("$.testerId").value(outsiderId.toString()));

        mockMvc.perform(get("/api/v1/projects/{projectId}/members", projectId).with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.userId == '" + SECOND_MANAGER_ID + "')]", hasSize(1)));
        mockMvc.perform(get("/api/v1/projects/{projectId}/board", projectId).with(secondManager()))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/projects/{projectId}/members/{userId}", projectId, outsiderId)
                        .with(owner()).with(csrf()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/projects/{projectId}/board", projectId)
                        .with(account(outsiderId, "outsider", "outsider@example.test", UserRole.USER)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.testerId").value(outsiderId.toString()));

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .with(admin()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Admin reassigns", "priority": "HIGH",
                                 "assigneeId": "%s", "testerId": "%s"}
                                """.formatted(SECOND_MANAGER_ID, outsiderId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").value(SECOND_MANAGER_ID.toString()))
                .andExpect(jsonPath("$.testerId").value(outsiderId.toString()));

        // H1: re-assigning a removed outsider on a ticket edit must NOT resurrect their membership.
        mockMvc.perform(get("/api/v1/projects/{projectId}/members", projectId).with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[?(@.userId == '" + SECOND_MANAGER_ID + "')]", hasSize(1)));
        mockMvc.perform(get("/api/v1/projects/{projectId}/board", projectId)
                        .with(account(outsiderId, "outsider", "outsider@example.test", UserRole.USER)))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminHasGlobalAccessToProjectsTicketsAndMembership() throws Exception {
        String projectId = createProject("Admin access");
        String taskId = createTask(projectId, "Owner ticket");

        mockMvc.perform(get("/api/v1/projects").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(projectId)));
        mockMvc.perform(get("/api/v1/projects/{projectId}/board", projectId).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columns[0].tasks[0].id").value(taskId));
        mockMvc.perform(put("/api/v1/projects/{projectId}", projectId)
                        .with(admin()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Admin renamed"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Admin renamed"));
        mockMvc.perform(post("/api/v1/projects/{projectId}/members", projectId)
                        .with(admin()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": \"" + OTHER_USER_ID + "\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .with(admin()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Admin edit", "priority": "LOW"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Admin edit"));
        mockMvc.perform(delete("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .with(admin()).with(csrf()))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/projects/{projectId}", projectId).with(admin()).with(csrf()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/projects/{projectId}", projectId).with(owner()))
                .andExpect(status().isNotFound());
    }

    private RequestPostProcessor owner() {
        return user(details(AccountFixture.DEFAULT_USER_ID, AccountFixture.DEFAULT_USERNAME,
                AccountFixture.DEFAULT_EMAIL, UserRole.PROJECT_MANAGER));
    }

    private RequestPostProcessor other() {
        return user(details(OTHER_USER_ID, OTHER_USERNAME, OTHER_EMAIL, UserRole.USER));
    }

    private RequestPostProcessor admin() {
        return user(details(ADMIN_ID, ADMIN_USERNAME, ADMIN_EMAIL, UserRole.ADMIN));
    }

    private RequestPostProcessor secondManager() {
        return user(details(SECOND_MANAGER_ID, SECOND_MANAGER_USERNAME, SECOND_MANAGER_EMAIL,
                UserRole.PROJECT_MANAGER));
    }

    private RequestPostProcessor account(UUID id, String username, String email, UserRole role) {
        return user(details(id, username, email, role));
    }

    private void addMember(RequestPostProcessor caller, String projectId, UUID userId) throws Exception {
        mockMvc.perform(post("/api/v1/projects/{projectId}/members", projectId)
                        .with(caller).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": \"" + userId + "\"}"))
                .andExpect(status().isCreated());
    }

    private static KanbanUserDetails details(UUID id, String username, String email, UserRole role) {
        return new KanbanUserDetails(id, username, email, AccountFixture.defaultPasswordHash(), role, true);
    }

    private String createTask(String projectId, String title) throws Exception {
        return idFrom(mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .with(owner()).with(csrf())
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
                        .with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"" + name + "\", \"projectPrefix\": \""
                                + prefixFor(name) + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location"));
    }

    private static String prefixFor(String name) {
        String prefix = name.replaceAll("[^A-Za-z0-9]", "").toUpperCase();
        return prefix.substring(0, Math.min(10, prefix.length()));
    }

    private static String idFrom(String location) {
        assertThat(location).as("Location header").isNotNull();
        return location.substring(location.lastIndexOf('/') + 1);
    }
}
