package com.example.kanban.repository;

import com.example.kanban.model.Priority;
import com.example.kanban.model.Project;
import com.example.kanban.model.Task;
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
class TaskRepositoryTest {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final JdbcTemplate jdbcTemplate;
    private long nextTicketNumber = 1;

    TaskRepositoryTest(ProjectRepository projectRepository, TaskRepository taskRepository, JdbcTemplate jdbcTemplate) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void seedLocalUser() {
        LocalUserFixture.insert(jdbcTemplate);
    }

    @Test
    void assignsIdAndCreationTimestampsOnPersist() {
        Project project = project("Board");

        Task saved = taskRepository.saveAndFlush(task(project, "Task", WorkflowState.BACKLOG, Priority.MEDIUM, 0));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isEqualTo(saved.getCreatedAt());
    }

    @Test
    void findAllForProjectIsOrderedByPositionAndScopedToTheProject() {
        Project project = project("Board");
        Project other = project("Other");
        taskRepository.saveAndFlush(task(project, "second", WorkflowState.BACKLOG, Priority.MEDIUM, 1));
        taskRepository.saveAndFlush(task(project, "first", WorkflowState.BACKLOG, Priority.MEDIUM, 0));
        taskRepository.saveAndFlush(task(other, "other", WorkflowState.BACKLOG, Priority.MEDIUM, 0));

        List<Task> tasks = taskRepository.findAllForProject(project.getId());

        assertThat(tasks).extracting(Task::getTitle).containsExactly("first", "second");
        assertThat(tasks).allMatch(task -> task.getProjectId().equals(project.getId()));
    }

    @Test
    void findByProjectIdAndIdHidesTasksFromOtherProjects() {
        Project project = project("Board");
        Project other = project("Other");
        Task task = taskRepository.saveAndFlush(
                task(project, "Write tests", WorkflowState.BACKLOG, Priority.HIGH, 0));

        assertThat(taskRepository.findByProjectIdAndId(project.getId(), task.getId())).contains(task);
        assertThat(taskRepository.findByProjectIdAndId(other.getId(), task.getId())).isEmpty();
    }

    @Test
    void nextPositionStartsAtZeroAndIsScopedByProjectAndState() {
        Project project = project("Board");
        Project other = project("Other");

        assertThat(taskRepository.nextPosition(project.getId(), WorkflowState.BACKLOG)).isZero();

        taskRepository.saveAndFlush(task(project, "one", WorkflowState.BACKLOG, Priority.MEDIUM, 0));
        taskRepository.saveAndFlush(task(project, "two", WorkflowState.BACKLOG, Priority.MEDIUM, 1));

        assertThat(taskRepository.nextPosition(project.getId(), WorkflowState.BACKLOG)).isEqualTo(2);
        assertThat(taskRepository.nextPosition(project.getId(), WorkflowState.REVIEW)).isZero();
        assertThat(taskRepository.nextPosition(other.getId(), WorkflowState.BACKLOG)).isZero();
    }

    @Test
    void countByProjectGroupsTasksPerProject() {
        Project first = project("First");
        Project second = project("Second");
        taskRepository.saveAndFlush(task(first, "one", WorkflowState.BACKLOG, Priority.LOW, 0));
        taskRepository.saveAndFlush(task(first, "two", WorkflowState.DONE, Priority.LOW, 0));
        taskRepository.saveAndFlush(task(second, "three", WorkflowState.REVIEW, Priority.LOW, 0));

        List<TaskRepository.ProjectTaskCount> counts = taskRepository.countByProject();

        assertThat(counts).hasSize(2);
        assertThat(totalFor(counts, first.getId())).isEqualTo(2);
        assertThat(totalFor(counts, second.getId())).isEqualTo(1);
    }

    @Test
    void deleteByProjectIdDeletesOnlyThatProjectsTasks() {
        Project project = project("Board");
        Project other = project("Other");
        taskRepository.saveAndFlush(task(project, "one", WorkflowState.BACKLOG, Priority.MEDIUM, 0));
        taskRepository.saveAndFlush(task(project, "two", WorkflowState.BACKLOG, Priority.MEDIUM, 1));
        taskRepository.saveAndFlush(task(other, "other", WorkflowState.BACKLOG, Priority.MEDIUM, 0));

        taskRepository.deleteByProjectId(project.getId());

        assertThat(taskRepository.findAllForProject(project.getId())).isEmpty();
        assertThat(taskRepository.findAllForProject(other.getId())).extracting(Task::getTitle)
                .containsExactly("other");
    }

    @Test
    void ticketNumbersCanRepeatAcrossProjectsButNotWithinOne() {
        Project first = project("First");
        Project second = project("Second");
        taskRepository.saveAndFlush(task(first, "one", WorkflowState.BACKLOG, Priority.MEDIUM, 0, 1));
        taskRepository.saveAndFlush(task(second, "one", WorkflowState.BACKLOG, Priority.MEDIUM, 0, 1));

        assertThatThrownBy(() -> taskRepository.saveAndFlush(
                task(first, "duplicate", WorkflowState.BACKLOG, Priority.MEDIUM, 1, 1)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private long totalFor(List<TaskRepository.ProjectTaskCount> counts, UUID projectId) {
        return counts.stream()
                .filter(count -> count.getProjectId().equals(projectId))
                .mapToLong(TaskRepository.ProjectTaskCount::getTotal)
                .findFirst()
                .orElseThrow();
    }

    private Project project(String name) {
        return projectRepository.saveAndFlush(new Project(LocalUserFixture.LOCAL_USER_ID, prefixFor(name),
                name, null));
    }

    private static String prefixFor(String name) {
        return name.substring(0, Math.min(6, name.length())).toUpperCase();
    }

    private Task task(Project project, String title, WorkflowState state, Priority priority, int position) {
        return task(project, title, state, priority, position, nextTicketNumber++);
    }

    private Task task(Project project, String title, WorkflowState state, Priority priority, int position,
                      long ticketNumber) {
        return Task.builder()
                .projectId(project.getId())
                .ticketNumber(ticketNumber)
                .title(title)
                .state(state)
                .priority(priority)
                .position(position)
                .build();
    }
}
