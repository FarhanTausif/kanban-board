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

import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class ProjectRepositoryTest {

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
    void roundTripsAllFieldsAndGeneratesIdAndTimestamps() {
        Project saved = projectRepository.saveAndFlush(
                new Project(LocalUserFixture.LOCAL_USER_ID, "Board", "Description"));

        Project found = projectRepository.findById(saved.getId()).orElseThrow();

        assertThat(saved.getId()).isNotNull();
        assertThat(found.getOwnerId()).isEqualTo(LocalUserFixture.LOCAL_USER_ID);
        assertThat(found.getName()).isEqualTo("Board");
        assertThat(found.getDescription()).isEqualTo("Description");
        assertThat(found.getCreatedAt()).isNotNull();
        assertThat(found.getCreatedAt().truncatedTo(ChronoUnit.MICROS))
                .isEqualTo(saved.getCreatedAt().truncatedTo(ChronoUnit.MICROS));
        assertThat(found.getUpdatedAt()).isEqualTo(found.getCreatedAt());
    }

    private Project project(String name) {
        return projectRepository.saveAndFlush(new Project(LocalUserFixture.LOCAL_USER_ID, name, null));
    }
}
