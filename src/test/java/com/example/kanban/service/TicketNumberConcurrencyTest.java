package com.example.kanban.service;

import com.example.kanban.config.KanbanUserDetails;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.TaskRequest;
import com.example.kanban.model.Task;
import com.example.kanban.model.UserRole;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.TaskRepository;
import com.example.kanban.support.AccountFixture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves ticket allocation is serialized by the pessimistic project lock (ADR-0020). This test commits rows on
 * purpose, so it runs outside the test transaction and cleans up after itself. Each thread authenticates the
 * fixture account because services resolve the current user through the security context (ADR-0026).
 */
@SpringBootTest
@ActiveProfiles("test")
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class TicketNumberConcurrencyTest {

    private final TaskService taskService;
    private final ProjectService projectService;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final JdbcTemplate jdbcTemplate;

    private UUID projectId;

    TicketNumberConcurrencyTest(TaskService taskService, ProjectService projectService,
                                ProjectRepository projectRepository, TaskRepository taskRepository,
                                JdbcTemplate jdbcTemplate) {
        this.taskService = taskService;
        this.projectService = projectService;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void createProject() {
        AccountFixture.insert(jdbcTemplate, AccountFixture.DEFAULT_USER_ID,
                AccountFixture.DEFAULT_USERNAME, AccountFixture.DEFAULT_EMAIL, "PROJECT_MANAGER", true);
        authenticate();
        projectId = projectService.createProject(new ProjectRequest("Concurrent creates", null, "CONC")).id();
    }

    @AfterEach
    void deleteProject() {
        try {
            authenticate();
            if (projectId != null) {
                projectService.deleteProject(projectId);
            }
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void concurrentCreatesAllocateUniqueSequentialTicketNumbers() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<?> first = pool.submit(() -> {
                createAfter(start, "First");
                return null;
            });
            Future<?> second = pool.submit(() -> {
                createAfter(start, "Second");
                return null;
            });
            start.countDown();

            first.get(10, TimeUnit.SECONDS);
            second.get(10, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }

        List<Task> tasks = taskRepository.findAllForProject(projectId);

        assertThat(tasks).extracting(Task::getTicketNumber).containsExactlyInAnyOrder(1L, 2L);
        assertThat(tasks).extracting(Task::getPosition).containsExactlyInAnyOrder(0, 1);
        assertThat(projectRepository.findById(projectId).orElseThrow().getTicketCounter()).isEqualTo(2);
    }

    private void createAfter(CountDownLatch start, String title) throws InterruptedException {
        start.await(5, TimeUnit.SECONDS);
        authenticate();
        try {
            taskService.createTask(projectId, new TaskRequest(title.toUpperCase(Locale.ROOT), null, null));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private static void authenticate() {
        KanbanUserDetails details = new KanbanUserDetails(AccountFixture.DEFAULT_USER_ID,
                AccountFixture.DEFAULT_USERNAME, AccountFixture.DEFAULT_EMAIL,
                AccountFixture.defaultPasswordHash(), UserRole.PROJECT_MANAGER, true);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities()));
    }
}
