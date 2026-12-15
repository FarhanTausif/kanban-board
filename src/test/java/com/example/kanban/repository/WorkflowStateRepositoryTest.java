package com.example.kanban.repository;

import com.example.kanban.model.Project;
import com.example.kanban.model.WorkflowState;
import com.example.kanban.support.LocalUserFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class WorkflowStateRepositoryTest {

    private final ProjectRepository projectRepository;
    private final WorkflowStateRepository workflowStateRepository;
    private final JdbcTemplate jdbcTemplate;

    WorkflowStateRepositoryTest(ProjectRepository projectRepository,
                                 WorkflowStateRepository workflowStateRepository,
                                 JdbcTemplate jdbcTemplate) {
        this.projectRepository = projectRepository;
        this.workflowStateRepository = workflowStateRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void seedLocalUser() {
        LocalUserFixture.insert(jdbcTemplate);
    }

    @Test
    void findsStatesInPositionOrderScopedToTheProject() {
        Project project = project("Board");
        Project other = project("Other");
        workflowStateRepository.saveAllAndFlush(List.of(
                new WorkflowState(project.getId(), "Review", 2),
                new WorkflowState(project.getId(), "Backlog", 0),
                new WorkflowState(project.getId(), "To Do", 1),
                new WorkflowState(other.getId(), "Backlog", 0)));

        List<WorkflowState> states =
                workflowStateRepository.findByProjectIdOrderByPositionAsc(project.getId());

        assertThat(states).extracting(WorkflowState::getName)
                .containsExactly("Backlog", "To Do", "Review");
        assertThat(states).allMatch(state -> state.getProjectId().equals(project.getId()));
    }

    @Test
    void namesAreUniqueCaseInsensitivelyWithinAProject() {
        Project project = project("Board");
        workflowStateRepository.saveAndFlush(new WorkflowState(project.getId(), "Backlog", 0));

        assertThatThrownBy(() -> workflowStateRepository.saveAndFlush(
                new WorkflowState(project.getId(), "backlog", 1)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theSameNameIsAllowedInDifferentProjects() {
        Project first = project("First");
        Project second = project("Second");
        workflowStateRepository.saveAndFlush(new WorkflowState(first.getId(), "Backlog", 0));

        WorkflowState saved =
                workflowStateRepository.saveAndFlush(new WorkflowState(second.getId(), "Backlog", 0));

        assertThat(saved.getId()).isNotNull();
    }

    @Test
    void lookupByIdIsProjectScoped() {
        Project project = project("Board");
        Project other = project("Other");
        WorkflowState state =
                workflowStateRepository.saveAndFlush(new WorkflowState(project.getId(), "Backlog", 0));

        assertThat(workflowStateRepository.findByProjectIdAndId(project.getId(), state.getId())).contains(state);
        assertThat(workflowStateRepository.findByProjectIdAndId(other.getId(), state.getId())).isEmpty();
    }

    @Test
    void lookupByNameIgnoresCaseAndIsProjectScoped() {
        Project project = project("Board");
        Project other = project("Other");
        WorkflowState state =
                workflowStateRepository.saveAndFlush(new WorkflowState(project.getId(), "Backlog", 0));

        assertThat(workflowStateRepository.findByProjectIdAndNameIgnoreCase(project.getId(), "backlog"))
                .contains(state);
        assertThat(workflowStateRepository.existsByProjectIdAndNameIgnoreCase(project.getId(), "BACKLOG"))
                .isTrue();
        assertThat(workflowStateRepository.findByProjectIdAndNameIgnoreCase(other.getId(), "Backlog"))
                .isEmpty();
    }

    @Test
    void deleteByProjectIdDeletesOnlyThatProjectsStates() {
        Project project = project("Board");
        Project other = project("Other");
        workflowStateRepository.saveAndFlush(new WorkflowState(project.getId(), "Backlog", 0));
        workflowStateRepository.saveAndFlush(new WorkflowState(other.getId(), "Backlog", 0));

        workflowStateRepository.deleteByProjectId(project.getId());

        assertThat(workflowStateRepository.findByProjectIdOrderByPositionAsc(project.getId())).isEmpty();
        assertThat(workflowStateRepository.findByProjectIdOrderByPositionAsc(other.getId())).hasSize(1);
    }

    @Test
    void aStateMustReferenceAnExistingProject() {
        assertThatThrownBy(() -> workflowStateRepository.saveAndFlush(
                new WorkflowState(UUID.randomUUID(), "Backlog", 0)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aProjectWithStatesCannotBeDeletedDirectly() {
        Project project = project("Board");
        workflowStateRepository.saveAndFlush(new WorkflowState(project.getId(), "Backlog", 0));

        projectRepository.deleteById(project.getId());

        assertThatThrownBy(projectRepository::flush)
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Project project(String name) {
        return projectRepository.saveAndFlush(new Project(LocalUserFixture.LOCAL_USER_ID, prefixFor(name),
                name, null));
    }

    private static String prefixFor(String name) {
        return name.substring(0, Math.min(6, name.length())).toUpperCase();
    }
}
