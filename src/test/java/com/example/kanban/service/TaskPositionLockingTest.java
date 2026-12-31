package com.example.kanban.service;

import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.MoveTaskRequest;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.ProjectResponse;
import com.example.kanban.dto.ReorderTaskRequest;
import com.example.kanban.dto.TaskRequest;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.config.KanbanUserDetails;
import com.example.kanban.model.UserRole;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves {@link TaskService#moveTask} and {@link TaskService#reorderTask} wait for the project row lock before
 * reading or changing column positions (ADR-0023). A separate transaction holds the lock; the task operation is
 * observed waiting in PostgreSQL before the lock is released. This test commits rows on purpose, so it runs
 * outside the test transaction and cleans up after itself.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class TaskPositionLockingTest {

    private final TaskService taskService;
    private final ProjectService projectService;
    private final ProjectRepository projectRepository;
    private final JdbcTemplate jdbcTemplate;
    private final PlatformTransactionManager transactionManager;

    private UUID projectId;
    private UUID backlogStateId;
    private UUID reviewStateId;
    private UUID firstTaskId;
    private UUID secondTaskId;

    TaskPositionLockingTest(TaskService taskService, ProjectService projectService,
                            ProjectRepository projectRepository, JdbcTemplate jdbcTemplate,
                            PlatformTransactionManager transactionManager) {
        this.taskService = taskService;
        this.projectService = projectService;
        this.projectRepository = projectRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.transactionManager = transactionManager;
    }

    @BeforeEach
    void createProjectAndTasks() {
        AccountFixture.insert(jdbcTemplate, AccountFixture.DEFAULT_USER_ID,
                AccountFixture.DEFAULT_USERNAME, AccountFixture.DEFAULT_EMAIL, "PROJECT_MANAGER", true);
        authenticate();
        projectId = projectService.createProject(new ProjectRequest("Position locks", null, "LOCK")).id();
        ProjectResponse project = projectService.getProject(projectId);
        backlogStateId = project.workflowStates().get(0).id();
        reviewStateId = project.workflowStates().get(3).id();
        CreatedResponse first = taskService.createTask(projectId, new TaskRequest("First", null, null));
        CreatedResponse second = taskService.createTask(projectId, new TaskRequest("Second", null, null));
        firstTaskId = first.id();
        secondTaskId = second.id();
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
    void moveTaskWaitsForTheProjectRowLockBeforeAppending() throws Exception {
        assertBlocksUntilProjectLockReleased(
                () -> taskService.moveTask(projectId, firstTaskId, new MoveTaskRequest(reviewStateId)));

        assertThat(taskService.getTask(projectId, firstTaskId).stateId()).isEqualTo(reviewStateId);
        assertThat(taskService.getTask(projectId, firstTaskId).position()).isZero();
        assertThat(taskService.getTask(projectId, secondTaskId).stateId()).isEqualTo(backlogStateId);
    }

    @Test
    void reorderTaskWaitsForTheProjectRowLockBeforeReadingTheColumn() throws Exception {
        assertBlocksUntilProjectLockReleased(
                () -> taskService.reorderTask(projectId, firstTaskId, new ReorderTaskRequest(1)));

        assertThat(taskService.getTask(projectId, firstTaskId).position()).isEqualTo(1);
        assertThat(taskService.getTask(projectId, secondTaskId).position()).isZero();
    }

    private void assertBlocksUntilProjectLockReleased(Runnable action) throws Exception {
        CountDownLatch lockHeld = new CountDownLatch(1);
        CountDownLatch releaseLock = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> lockHolder = pool.submit(() -> {
                TransactionTemplate transaction = new TransactionTemplate(transactionManager);
                transaction.executeWithoutResult(status -> {
                    projectRepository.findByIdAndOwnerIdForUpdate(projectId, AccountFixture.DEFAULT_USER_ID)
                            .orElseThrow();
                    lockHeld.countDown();
                    await(releaseLock);
                });
            });
            assertThat(lockHeld.await(5, TimeUnit.SECONDS)).isTrue();

            CountDownLatch actionStarted = new CountDownLatch(1);
            Future<?> actionFuture = pool.submit(() -> {
                authenticate();
                actionStarted.countDown();
                try {
                    action.run();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
            assertThat(actionStarted.await(5, TimeUnit.SECONDS)).isTrue();
            awaitProjectLockWaiter();
            assertThat(actionFuture.isDone()).isFalse();

            releaseLock.countDown();
            actionFuture.get(5, TimeUnit.SECONDS);
            lockHolder.get(5, TimeUnit.SECONDS);
        } finally {
            releaseLock.countDown();
            pool.shutdownNow();
        }
    }

    private void awaitProjectLockWaiter() throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            Integer waiters = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*) FROM pg_stat_activity
                    WHERE datname = current_database() AND wait_event_type = 'Lock'
                    """, Integer.class);
            if (waiters != null && waiters > 0) {
                return;
            }
            Thread.sleep(10);
        }
        throw new AssertionError("Expected the task operation to wait on the project row lock");
    }

    private static void authenticate() {
        KanbanUserDetails details = new KanbanUserDetails(AccountFixture.DEFAULT_USER_ID,
                AccountFixture.DEFAULT_USERNAME, AccountFixture.DEFAULT_EMAIL,
                AccountFixture.defaultPasswordHash(), UserRole.PROJECT_MANAGER, true);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities()));
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while holding the project lock", exception);
        }
    }
}
