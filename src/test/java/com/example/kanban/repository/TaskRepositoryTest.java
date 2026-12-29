package com.example.kanban.repository;

import com.example.kanban.model.Priority;
import com.example.kanban.model.Project;
import com.example.kanban.model.Task;
import com.example.kanban.model.TaskType;
import com.example.kanban.model.WorkflowState;
import com.example.kanban.support.AccountFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class TaskRepositoryTest {

    private static final List<String> DEFAULT_STATE_NAMES = List.of(
            "Backlog", "To Do", "In Progress", "Review", "Verification", "Blocked", "Done");

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final WorkflowStateRepository workflowStateRepository;
    private final JdbcTemplate jdbcTemplate;
    private long nextTicketNumber = 1;

    TaskRepositoryTest(ProjectRepository projectRepository, TaskRepository taskRepository,
                       WorkflowStateRepository workflowStateRepository, JdbcTemplate jdbcTemplate) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.workflowStateRepository = workflowStateRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void seedAccount() {
        AccountFixture.insert(jdbcTemplate);
    }

    @Test
    void assignsIdAndCreationTimestampsOnPersist() {
        Project project = project("Board");

        Task saved = taskRepository.saveAndFlush(
                task(project, "Task", stateIdFor(project, "Backlog"), Priority.MEDIUM, 0));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isEqualTo(saved.getCreatedAt());
    }

    @Test
    void findAllForProjectIsOrderedByPositionAndScopedToTheProject() {
        Project project = project("Board");
        Project other = project("Other");
        UUID backlog = stateIdFor(project, "Backlog");
        taskRepository.saveAndFlush(task(project, "second", backlog, Priority.MEDIUM, 1));
        taskRepository.saveAndFlush(task(project, "first", backlog, Priority.MEDIUM, 0));
        taskRepository.saveAndFlush(
                task(other, "other", stateIdFor(other, "Backlog"), Priority.MEDIUM, 0));

        List<Task> tasks = taskRepository.findAllForProject(project.getId());

        assertThat(tasks).extracting(Task::getTitle).containsExactly("first", "second");
        assertThat(tasks).allMatch(task -> task.getProjectId().equals(project.getId()));
    }

    @Test
    void findByProjectIdAndIdHidesTasksFromOtherProjects() {
        Project project = project("Board");
        Project other = project("Other");
        Task task = taskRepository.saveAndFlush(
                task(project, "Write tests", stateIdFor(project, "Backlog"), Priority.HIGH, 0));

        assertThat(taskRepository.findByProjectIdAndId(project.getId(), task.getId())).contains(task);
        assertThat(taskRepository.findByProjectIdAndId(other.getId(), task.getId())).isEmpty();
    }

    @Test
    void findAllForProjectStateReturnsOnlyThatColumnsTasksOrderedByPosition() {
        Project project = project("Board");
        Project other = project("Other");
        UUID backlog = stateIdFor(project, "Backlog");
        UUID review = stateIdFor(project, "Review");
        Task first = taskRepository.saveAndFlush(task(project, "first", backlog, Priority.MEDIUM, 0));
        Task third = taskRepository.saveAndFlush(task(project, "third", backlog, Priority.LOW, 2));
        Task reviewTask = taskRepository.saveAndFlush(task(project, "review", review, Priority.MEDIUM, 0));
        Task otherTask = taskRepository.saveAndFlush(
                task(other, "other", stateIdFor(other, "Backlog"), Priority.MEDIUM, 0));

        List<Task> backlogTasks = taskRepository.findAllForProjectState(project.getId(), backlog);

        assertThat(backlogTasks).extracting(Task::getId).containsExactly(first.getId(), third.getId());
        assertThat(backlogTasks).doesNotContain(reviewTask, otherTask);
        assertThat(taskRepository.findAllForProjectState(project.getId(), review))
                .extracting(Task::getId).containsExactly(reviewTask.getId());
        assertThat(taskRepository.findAllForProjectState(other.getId(), backlog)).isEmpty();
        assertThat(taskRepository.findAllForProjectState(project.getId(), stateIdFor(other, "Backlog")))
                .isEmpty();
    }

    @Test
    void nextPositionStartsAtZeroAndIsScopedByProjectAndStateId() {
        Project project = project("Board");
        Project other = project("Other");
        UUID backlog = stateIdFor(project, "Backlog");
        UUID review = stateIdFor(project, "Review");

        assertThat(taskRepository.nextPosition(project.getId(), backlog)).isZero();

        taskRepository.saveAndFlush(task(project, "one", backlog, Priority.MEDIUM, 0));
        taskRepository.saveAndFlush(task(project, "two", backlog, Priority.MEDIUM, 1));

        assertThat(taskRepository.nextPosition(project.getId(), backlog)).isEqualTo(2);
        assertThat(taskRepository.nextPosition(project.getId(), review)).isZero();
        assertThat(taskRepository.nextPosition(other.getId(), stateIdFor(other, "Backlog"))).isZero();
    }

    @Test
    void countByProjectForOwnerGroupsOnlyTheOwnersProjects() {
        UUID otherOwnerId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        AccountFixture.insert(jdbcTemplate, otherOwnerId, "other", "other@example.test", "USER", true);
        Project first = project("First");
        Project second = project("Second");
        Project otherOwner = projectRepository.saveAndFlush(new Project(otherOwnerId, "OTHER", "Other", null));
        workflowStateRepository.saveAndFlush(new WorkflowState(otherOwner.getId(), "Backlog", 0));
        taskRepository.saveAndFlush(task(first, "one", stateIdFor(first, "Backlog"), Priority.LOW, 0));
        taskRepository.saveAndFlush(task(first, "two", stateIdFor(first, "Done"), Priority.LOW, 0));
        taskRepository.saveAndFlush(task(second, "three", stateIdFor(second, "Review"), Priority.LOW, 0));
        taskRepository.saveAndFlush(task(otherOwner, "four", stateIdFor(otherOwner, "Backlog"), Priority.LOW, 0));

        List<TaskRepository.ProjectTaskCount> counts =
                taskRepository.countByProjectForOwner(AccountFixture.DEFAULT_USER_ID);

        assertThat(counts).hasSize(2);
        assertThat(totalFor(counts, first.getId())).isEqualTo(2);
        assertThat(totalFor(counts, second.getId())).isEqualTo(1);
        assertThat(counts).noneMatch(count -> count.getProjectId().equals(otherOwner.getId()));
    }

    @Test
    void countByProjectIdsAggregatesOnlyTheGivenProjects() {
        Project first = project("First");
        Project second = project("Second");
        Project excluded = project("Excluded");
        taskRepository.saveAndFlush(task(first, "one", stateIdFor(first, "Backlog"), Priority.LOW, 0));
        taskRepository.saveAndFlush(task(first, "two", stateIdFor(first, "Done"), Priority.LOW, 0));
        taskRepository.saveAndFlush(task(second, "three", stateIdFor(second, "Review"), Priority.LOW, 0));
        taskRepository.saveAndFlush(task(excluded, "four", stateIdFor(excluded, "Backlog"), Priority.LOW, 0));

        List<TaskRepository.ProjectTaskCount> counts =
                taskRepository.countByProjectIds(List.of(first.getId(), second.getId()));

        assertThat(counts).hasSize(2);
        assertThat(totalFor(counts, first.getId())).isEqualTo(2);
        assertThat(totalFor(counts, second.getId())).isEqualTo(1);
        assertThat(counts).noneMatch(count -> count.getProjectId().equals(excluded.getId()));
    }

    @Test
    void deleteByProjectIdDeletesOnlyThatProjectsTasks() {
        Project project = project("Board");
        Project other = project("Other");
        UUID backlog = stateIdFor(project, "Backlog");
        taskRepository.saveAndFlush(task(project, "one", backlog, Priority.MEDIUM, 0));
        taskRepository.saveAndFlush(task(project, "two", backlog, Priority.MEDIUM, 1));
        taskRepository.saveAndFlush(
                task(other, "other", stateIdFor(other, "Backlog"), Priority.MEDIUM, 0));

        taskRepository.deleteByProjectId(project.getId());

        assertThat(taskRepository.findAllForProject(project.getId())).isEmpty();
        assertThat(taskRepository.findAllForProject(other.getId())).extracting(Task::getTitle)
                .containsExactly("other");
    }

    @Test
    void ticketNumbersCanRepeatAcrossProjectsButNotWithinOne() {
        Project first = project("First");
        Project second = project("Second");
        UUID firstBacklog = stateIdFor(first, "Backlog");
        UUID secondBacklog = stateIdFor(second, "Backlog");
        taskRepository.saveAndFlush(task(first, "one", firstBacklog, Priority.MEDIUM, 0, 1));
        taskRepository.saveAndFlush(task(second, "one", secondBacklog, Priority.MEDIUM, 0, 1));

        assertThatThrownBy(() -> taskRepository.saveAndFlush(
                task(first, "duplicate", firstBacklog, Priority.MEDIUM, 1, 1)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void taskStateIdMustReferenceAnExistingWorkflowState() {
        Project project = project("Board");
        Task orphan = Task.builder()
                .projectId(project.getId())
                .ticketNumber(99)
                .title("orphan")
                .stateId(UUID.randomUUID())
                .priority(Priority.MEDIUM)
                .position(0)
                .reporterId(AccountFixture.DEFAULT_USER_ID)
                .build();

        assertThatThrownBy(() -> taskRepository.saveAndFlush(orphan))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void taskPersistsTypeStoryPointsAndUserReferences() {
        Project project = project("Board");
        Task task = Task.builder()
                .projectId(project.getId())
                .ticketNumber(1)
                .title("Fix login")
                .type(TaskType.BUG)
                .storyPoints(5)
                .stateId(stateIdFor(project, "Backlog"))
                .priority(Priority.HIGH)
                .position(0)
                .assigneeId(AccountFixture.DEFAULT_USER_ID)
                .reporterId(AccountFixture.DEFAULT_USER_ID)
                .testerId(AccountFixture.DEFAULT_USER_ID)
                .build();

        Task saved = taskRepository.saveAndFlush(task);

        assertThat(saved.getType()).isEqualTo(TaskType.BUG);
        assertThat(saved.getStoryPoints()).isEqualTo(5);
        assertThat(saved.getAssigneeId()).isEqualTo(AccountFixture.DEFAULT_USER_ID);
        assertThat(saved.getReporterId()).isEqualTo(AccountFixture.DEFAULT_USER_ID);
        assertThat(saved.getTesterId()).isEqualTo(AccountFixture.DEFAULT_USER_ID);
    }

    @Test
    void taskRejectsNegativeStoryPointsAtTheDatabase() {
        Project project = project("Board");
        Task invalid = taskBuilder(project, "Backlog", Priority.MEDIUM, 0)
                .storyPoints(-1)
                .build();

        assertThatThrownBy(() -> taskRepository.saveAndFlush(invalid))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void taskAssigneeMustReferenceAnExistingUser() {
        Project project = project("Board");
        Task unknownAssignee = taskBuilder(project, "Backlog", Priority.MEDIUM, 0)
                .assigneeId(UUID.randomUUID())
                .build();

        assertThatThrownBy(() -> taskRepository.saveAndFlush(unknownAssignee))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void taskReporterMustReferenceAnExistingUser() {
        Project project = project("Board");
        Task unknownReporter = taskBuilder(project, "Backlog", Priority.MEDIUM, 0)
                .reporterId(UUID.randomUUID())
                .build();

        assertThatThrownBy(() -> taskRepository.saveAndFlush(unknownReporter))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void taskPersistsItsWorkflowStateReference() {
        Project project = project("Board");
        UUID review = stateIdFor(project, "Review");
        Task saved = taskRepository.saveAndFlush(task(project, "Task", review, Priority.MEDIUM, 0));

        assertThat(saved.getStateId()).isEqualTo(review);
    }

    private long totalFor(List<TaskRepository.ProjectTaskCount> counts, UUID projectId) {
        return counts.stream()
                .filter(count -> count.getProjectId().equals(projectId))
                .mapToLong(TaskRepository.ProjectTaskCount::getTotal)
                .findFirst()
                .orElseThrow();
    }

    private Project project(String name) {
        Project project = projectRepository.saveAndFlush(new Project(AccountFixture.DEFAULT_USER_ID,
                prefixFor(name), name, null));
        List<WorkflowState> states = new ArrayList<>();
        for (int position = 0; position < DEFAULT_STATE_NAMES.size(); position++) {
            states.add(new WorkflowState(project.getId(), DEFAULT_STATE_NAMES.get(position), position));
        }
        workflowStateRepository.saveAllAndFlush(states);
        return project;
    }

    private static String prefixFor(String name) {
        return name.substring(0, Math.min(6, name.length())).toUpperCase();
    }

    private Task task(Project project, String title, UUID stateId, Priority priority, int position) {
        return task(project, title, stateId, priority, position, nextTicketNumber++);
    }

    private Task task(Project project, String title, UUID stateId, Priority priority, int position,
                      long ticketNumber) {
        return taskBuilder(project, title, stateId, priority, position, ticketNumber).build();
    }

    private Task.Builder taskBuilder(Project project, String stateName, Priority priority, int position) {
        return taskBuilder(project, "Task", stateIdFor(project, stateName), priority, position,
                nextTicketNumber++);
    }

    private Task.Builder taskBuilder(Project project, String title, UUID stateId, Priority priority,
                                     int position, long ticketNumber) {
        return Task.builder()
                .projectId(project.getId())
                .ticketNumber(ticketNumber)
                .title(title)
                .stateId(stateId)
                .priority(priority)
                .position(position)
                .reporterId(AccountFixture.DEFAULT_USER_ID);
    }

    private UUID stateIdFor(Project project, String stateName) {
        return workflowStateRepository
                .findByProjectIdAndNameIgnoreCase(project.getId(), stateName)
                .orElseThrow()
                .getId();
    }
}
