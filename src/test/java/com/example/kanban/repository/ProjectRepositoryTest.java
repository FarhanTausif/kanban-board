package com.example.kanban.repository;

import com.example.kanban.model.Project;
import com.example.kanban.support.LocalUserFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class ProjectRepositoryTest {

    private static final Instant CREATED_AT = Instant.parse("2026-01-02T10:00:00Z");

    private final ProjectRepository projectRepository;
    private final JdbcTemplate jdbcTemplate;

    ProjectRepositoryTest(ProjectRepository projectRepository, JdbcTemplate jdbcTemplate) {
        this.projectRepository = projectRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void seedLocalUser() {
        LocalUserFixture.insert(jdbcTemplate);
    }

    @Test
    void findsAllProjectsOrderedByNameIgnoringCase() {
        projectRepository.saveAndFlush(project("banana"));
        projectRepository.saveAndFlush(project("Apple"));
        projectRepository.saveAndFlush(project("cherry"));

        List<Project> projects = projectRepository.findAllOrderedByName();

        assertThat(projects).extracting(Project::getName).containsExactly("Apple", "banana", "cherry");
    }

    @Test
    void roundTripsAllFields() {
        Project saved = projectRepository.saveAndFlush(
                new Project(UUID.randomUUID(), LocalUserFixture.LOCAL_USER_ID, "Board", "Description",
                        CREATED_AT, CREATED_AT));

        Project found = projectRepository.findById(saved.getId()).orElseThrow();

        assertThat(found.getOwnerId()).isEqualTo(LocalUserFixture.LOCAL_USER_ID);
        assertThat(found.getName()).isEqualTo("Board");
        assertThat(found.getDescription()).isEqualTo("Description");
        assertThat(found.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(found.getUpdatedAt()).isEqualTo(CREATED_AT);
    }

    private Project project(String name) {
        return new Project(UUID.randomUUID(), LocalUserFixture.LOCAL_USER_ID, name, null, CREATED_AT, CREATED_AT);
    }
}
