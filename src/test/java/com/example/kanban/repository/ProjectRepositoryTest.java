package com.example.kanban.repository;

import com.example.kanban.model.Project;
import com.example.kanban.support.AccountFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class ProjectRepositoryTest {

    private static final UUID OTHER_OWNER_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    private final ProjectRepository projectRepository;
    private final JdbcTemplate jdbcTemplate;

    ProjectRepositoryTest(ProjectRepository projectRepository, JdbcTemplate jdbcTemplate) {
        this.projectRepository = projectRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void seedAccounts() {
        AccountFixture.insert(jdbcTemplate);
        AccountFixture.insert(jdbcTemplate, OTHER_OWNER_ID, "other", "other@example.test", "USER", true);
    }

    @Test
    void findsOnlyTheOwnersProjectsOrderedByNameIgnoringCase() {
        projectRepository.saveAndFlush(project("banana"));
        projectRepository.saveAndFlush(project("Apple"));
        projectRepository.saveAndFlush(project("cherry"));
        projectRepository.saveAndFlush(new Project(OTHER_OWNER_ID, "OTHER", "Other", null));

        List<Project> projects = projectRepository.findOrderedByOwner(AccountFixture.DEFAULT_USER_ID);

        assertThat(projects).extracting(Project::getName).containsExactly("Apple", "banana", "cherry");
        assertThat(projects).allMatch(project -> project.getOwnerId().equals(AccountFixture.DEFAULT_USER_ID));
    }

    @Test
    void roundTripsAllFieldsAndGeneratesIdAndTimestamps() {
        Project saved = projectRepository.saveAndFlush(
                new Project(AccountFixture.DEFAULT_USER_ID, "KAN", "Board", "Description"));

        Project found = projectRepository.findById(saved.getId()).orElseThrow();

        assertThat(saved.getId()).isNotNull();
        assertThat(found.getOwnerId()).isEqualTo(AccountFixture.DEFAULT_USER_ID);
        assertThat(found.getProjectPrefix()).isEqualTo("KAN");
        assertThat(found.getTicketCounter()).isZero();
        assertThat(found.getName()).isEqualTo("Board");
        assertThat(found.getDescription()).isEqualTo("Description");
        assertThat(found.getCreatedAt()).isNotNull();
        assertThat(found.getCreatedAt().truncatedTo(ChronoUnit.MICROS))
                .isEqualTo(saved.getCreatedAt().truncatedTo(ChronoUnit.MICROS));
        assertThat(found.getUpdatedAt()).isEqualTo(found.getCreatedAt());
    }

    @Test
    void projectPrefixesAreUnique() {
        projectRepository.saveAndFlush(
                new Project(AccountFixture.DEFAULT_USER_ID, "KAN", "First", null));

        assertThatThrownBy(() -> projectRepository.saveAndFlush(
                new Project(AccountFixture.DEFAULT_USER_ID, "KAN", "Second", null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void reportsWhetherAPrefixIsTaken() {
        projectRepository.saveAndFlush(
                new Project(AccountFixture.DEFAULT_USER_ID, "KAN", "Board", null));

        assertThat(projectRepository.existsByProjectPrefix("KAN")).isTrue();
        assertThat(projectRepository.existsByProjectPrefix("OTHER")).isFalse();
    }

    @Test
    void ownerScopedLookupsHideAnotherOwnersProject() {
        Project saved = project("Owned");

        assertThat(projectRepository.findByOwnerIdAndId(AccountFixture.DEFAULT_USER_ID, saved.getId()))
                .contains(saved);
        assertThat(projectRepository.findByOwnerIdAndId(OTHER_OWNER_ID, saved.getId())).isEmpty();
        assertThat(projectRepository.existsByOwnerIdAndId(OTHER_OWNER_ID, saved.getId())).isFalse();
    }

    @Test
    void findByIdAndOwnerIdForUpdateFindsOnlyTheOwnersProjectInsideATransaction() {
        Project saved = project("Locked");

        assertThat(projectRepository.findByIdAndOwnerIdForUpdate(saved.getId(),
                AccountFixture.DEFAULT_USER_ID)).get().extracting(Project::getId).isEqualTo(saved.getId());
        assertThat(projectRepository.findByIdAndOwnerIdForUpdate(saved.getId(), OTHER_OWNER_ID)).isEmpty();
    }

    @Test
    void reassignOwnerMovesOnlyTheGivenOwnersProjects() {
        Project legacy = projectRepository.saveAndFlush(
                new Project(AccountFixture.DEFAULT_USER_ID, "LEG", "Legacy", null));
        Project other = projectRepository.saveAndFlush(
                new Project(OTHER_OWNER_ID, "OTH", "Other", null));

        int updated = projectRepository.reassignOwner(List.of(AccountFixture.DEFAULT_USER_ID), OTHER_OWNER_ID);

        assertThat(updated).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT owner_id FROM projects WHERE id = ?", UUID.class,
                legacy.getId())).isEqualTo(OTHER_OWNER_ID);
        assertThat(jdbcTemplate.queryForObject("SELECT owner_id FROM projects WHERE id = ?", UUID.class,
                other.getId())).isEqualTo(OTHER_OWNER_ID);
    }

    private Project project(String name) {
        return projectRepository.saveAndFlush(new Project(AccountFixture.DEFAULT_USER_ID, prefixFor(name),
                name, null));
    }

    private static String prefixFor(String name) {
        return name.substring(0, Math.min(6, name.length())).toUpperCase();
    }
}
