package com.example.kanban.service;

import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.exception.ProjectPrefixAlreadyUsedException;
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

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves the check-then-act race in project creation ends as a duplicate-prefix conflict rather than a server
 * error. Both creates can pass {@code existsByProjectPrefix}; the loser then violates
 * {@code uq_projects_project_prefix}, which {@link ProjectService} translates into
 * {@link ProjectPrefixAlreadyUsedException}. This test commits rows on purpose, so it runs outside the test
 * transaction and cleans up after itself.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class ProjectPrefixConcurrencyTest {

    private static final String PREFIX = "RACE";

    private final ProjectService projectService;
    private final ProjectRepository projectRepository;
    private final JdbcTemplate jdbcTemplate;

    ProjectPrefixConcurrencyTest(ProjectService projectService, ProjectRepository projectRepository,
                                 JdbcTemplate jdbcTemplate) {
        this.projectService = projectService;
        this.projectRepository = projectRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void seedAccount() {
        AccountFixture.insert(jdbcTemplate, AccountFixture.DEFAULT_USER_ID,
                AccountFixture.DEFAULT_USERNAME, AccountFixture.DEFAULT_EMAIL, "PROJECT_MANAGER", true);
        authenticate();
    }

    @AfterEach
    void deleteCreatedProjects() {
        try {
            authenticate();
            projectRepository.findOrderedByOwner(AccountFixture.DEFAULT_USER_ID).stream()
                    .filter(project -> PREFIX.equals(project.getProjectPrefix()))
                    .forEach(project -> projectService.deleteProject(project.getId()));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void concurrentCreatesWithTheSamePrefixYieldOneWinnerAndOneConflict() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<String> first = pool.submit(() -> createAfter(start));
            Future<String> second = pool.submit(() -> createAfter(start));
            start.countDown();

            assertThat(List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder("created", "conflict");
        } finally {
            pool.shutdownNow();
        }

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM projects WHERE project_prefix = ?", Integer.class, PREFIX)).isEqualTo(1);
    }

    private String createAfter(CountDownLatch start) throws InterruptedException {
        start.await(5, TimeUnit.SECONDS);
        authenticate();
        try {
            projectService.createProject(new ProjectRequest("Racing", null, PREFIX));
            return "created";
        } catch (ProjectPrefixAlreadyUsedException exception) {
            return "conflict";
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
