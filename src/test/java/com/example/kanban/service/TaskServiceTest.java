package com.example.kanban.service;

import com.example.kanban.dto.BoardResponse;
import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.MoveTaskRequest;
import com.example.kanban.dto.TaskRequest;
import com.example.kanban.dto.TaskResponse;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.TaskNotFoundException;
import com.example.kanban.model.Priority;
import com.example.kanban.model.Project;
import com.example.kanban.model.Task;
import com.example.kanban.model.WorkflowState;
import com.example.kanban.model.WorkflowStateDefinition;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.TaskRepository;
import com.example.kanban.repository.WorkflowStateRepository;
import com.example.kanban.support.TestEntities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PROJECT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID TASK_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID BACKLOG_STATE_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID IN_PROGRESS_STATE_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID REVIEW_STATE_ID = UUID.fromString("66666666-6666-6666-6666-666666666666");
    private static final UUID DONE_STATE_ID = UUID.fromString("77777777-7777-7777-7777-777777777777");
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T09:00:00Z");

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private WorkflowStateRepository workflowStateRepository;

    private TaskService taskService;

    @BeforeEach
    void setUp() {
        taskService = new TaskService(projectRepository, taskRepository, workflowStateRepository);
        lenient().when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> TestEntities.withId(invocation.getArgument(0), TASK_ID));
    }

    @Test
    void createTaskAppendsToBacklogAllocatesATicketAndDefaultsPriorityToMedium() {
        Project project = project();
        when(projectRepository.findByIdForUpdate(PROJECT_ID)).thenReturn(Optional.of(project));
        stubState(WorkflowState.BACKLOG);
        when(taskRepository.nextPosition(PROJECT_ID, WorkflowState.BACKLOG)).thenReturn(4);

        Instant before = Instant.now();
        CreatedResponse response = taskService.createTask(PROJECT_ID,
                new TaskRequest("  Write tests  ", "Description", null));
        Instant after = Instant.now();

        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(saved.capture());
        Task task = saved.getValue();
        assertThat(response.id()).isEqualTo(TASK_ID);
        assertThat(task.getId()).isEqualTo(response.id());
        assertThat(task.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(task.getTicketNumber()).isEqualTo(1);
        assertThat(project.getTicketCounter()).isEqualTo(1);
        assertThat(task.getTitle()).isEqualTo("Write tests");
        assertThat(task.getDescription()).isEqualTo("Description");
        assertThat(task.getState()).isEqualTo(WorkflowState.BACKLOG);
        assertThat(task.getStateId()).isEqualTo(BACKLOG_STATE_ID);
        assertThat(task.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(task.getPosition()).isEqualTo(4);
        assertThat(task.getCreatedAt()).isBetween(before, after);
        assertThat(task.getUpdatedAt()).isEqualTo(task.getCreatedAt());
    }

    @Test
    void createTaskKeepsTheRequestedPriority() {
        when(projectRepository.findByIdForUpdate(PROJECT_ID)).thenReturn(Optional.of(project()));
        stubState(WorkflowState.BACKLOG);
        when(taskRepository.nextPosition(PROJECT_ID, WorkflowState.BACKLOG)).thenReturn(0);

        taskService.createTask(PROJECT_ID, new TaskRequest("Task", null, Priority.URGENT));

        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(saved.capture());
        assertThat(saved.getValue().getPriority()).isEqualTo(Priority.URGENT);
    }

    @Test
    void createTaskThrowsWhenTheProjectIsMissing() {
        when(projectRepository.findByIdForUpdate(PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID, new TaskRequest("Task", null, null)))
                .isInstanceOf(ProjectNotFoundException.class);
        verifyNoInteractions(workflowStateRepository);
        verify(taskRepository, never()).nextPosition(any(), any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void createTaskRejectsBlankTitle() {
        when(projectRepository.findByIdForUpdate(PROJECT_ID)).thenReturn(Optional.of(project()));
        stubState(WorkflowState.BACKLOG);
        when(taskRepository.nextPosition(PROJECT_ID, WorkflowState.BACKLOG)).thenReturn(0);

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID, new TaskRequest("  ", null, null)))
                .isInstanceOf(IllegalArgumentException.class);
        verify(taskRepository, never()).save(any());
    }

    @Test
    void createTaskThrowsWhenTheBacklogWorkflowStateIsMissing() {
        when(projectRepository.findByIdForUpdate(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdAndNameIgnoreCase(PROJECT_ID, "Backlog"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID, new TaskRequest("Task", null, null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Backlog");
        verify(taskRepository, never()).nextPosition(any(), any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void getTaskUsesTheProjectScopedLookupAndReturnsTheTicketKey() {
        Task task = task(TASK_ID, 1, WorkflowState.BACKLOG, 1, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        TaskResponse response = taskService.getTask(PROJECT_ID, TASK_ID);

        assertThat(response.id()).isEqualTo(TASK_ID);
        assertThat(response.projectId()).isEqualTo(PROJECT_ID);
        assertThat(response.ticketNumber()).isEqualTo(1);
        assertThat(response.ticketKey()).isEqualTo("KAN-1");
        assertThat(response.state()).isEqualTo(WorkflowState.BACKLOG);
        assertThat(response.priority()).isEqualTo(Priority.MEDIUM);
        assertThat(response.position()).isEqualTo(1);
    }

    @Test
    void getTaskThrowsWhenTheTaskIsInAnotherProjectOrMissing() {
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getTask(PROJECT_ID, TASK_ID))
                .isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void listTasksKeepsRepositoryOrder() {
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(taskRepository.findAllForProject(PROJECT_ID)).thenReturn(List.of(
                task(UUID.randomUUID(), 1, WorkflowState.BACKLOG, 0, CREATED_AT),
                task(UUID.randomUUID(), 2, WorkflowState.BACKLOG, 1, CREATED_AT)));

        List<TaskResponse> tasks = taskService.listTasks(PROJECT_ID);

        assertThat(tasks).extracting(TaskResponse::position).containsExactly(0, 1);
        assertThat(tasks).extracting(TaskResponse::ticketKey).containsExactly("KAN-1", "KAN-2");
    }

    @Test
    void updateTaskChangesOnlyEditableFields() {
        Task task = task(TASK_ID, 1, WorkflowState.REVIEW, 2, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        Instant before = Instant.now();
        TaskResponse response = taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("  Renamed  ", "New description", Priority.HIGH));
        Instant after = Instant.now();

        assertThat(response.title()).isEqualTo("Renamed");
        assertThat(response.description()).isEqualTo("New description");
        assertThat(response.priority()).isEqualTo(Priority.HIGH);
        assertThat(response.state()).isEqualTo(WorkflowState.REVIEW);
        assertThat(response.position()).isEqualTo(2);
        assertThat(response.ticketKey()).isEqualTo("KAN-1");
        assertThat(response.updatedAt()).isBetween(before, after);
        verify(taskRepository).save(task);
    }

    @Test
    void updateTaskWithNullPriorityKeepsTheCurrentPriority() {
        Task task = task(TASK_ID, 1, WorkflowState.REVIEW, 2, CREATED_AT);
        task.setPriority(Priority.LOW);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        TaskResponse response = taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("Renamed", null, null));

        assertThat(response.priority()).isEqualTo(Priority.LOW);
    }

    @Test
    void deleteTaskDeletesTheScopedTask() {
        Task task = task(TASK_ID, 1, WorkflowState.DONE, 0, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));

        taskService.deleteTask(PROJECT_ID, TASK_ID);

        verify(taskRepository).delete(task);
    }

    @Test
    void movingToTheCurrentStateIsANoOp() {
        Task task = task(TASK_ID, 1, WorkflowState.BACKLOG, 2, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        TaskResponse response = taskService.moveTask(PROJECT_ID, TASK_ID,
                new MoveTaskRequest(WorkflowState.BACKLOG));

        assertThat(response.state()).isEqualTo(WorkflowState.BACKLOG);
        assertThat(response.ticketKey()).isEqualTo("KAN-1");
        assertThat(response.updatedAt()).isEqualTo(CREATED_AT);
        verifyNoInteractions(workflowStateRepository);
        verify(taskRepository, never()).nextPosition(any(), any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void movingToAnotherStateAppendsToThatColumn() {
        Task task = task(TASK_ID, 1, WorkflowState.BACKLOG, 0, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        stubState(WorkflowState.REVIEW);
        when(taskRepository.nextPosition(PROJECT_ID, WorkflowState.REVIEW)).thenReturn(5);

        Instant before = Instant.now();
        TaskResponse response = taskService.moveTask(PROJECT_ID, TASK_ID,
                new MoveTaskRequest(WorkflowState.REVIEW));
        Instant after = Instant.now();

        assertThat(response.state()).isEqualTo(WorkflowState.REVIEW);
        assertThat(task.getStateId()).isEqualTo(REVIEW_STATE_ID);
        assertThat(response.position()).isEqualTo(5);
        assertThat(response.updatedAt()).isBetween(before, after);
        verify(taskRepository).save(task);
    }

    @Test
    void movingToAnotherStateReadsTheNextPositionBeforeChangingTheState() {
        Task task = task(TASK_ID, 1, WorkflowState.BACKLOG, 5, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        stubState(WorkflowState.DONE);
        when(taskRepository.nextPosition(PROJECT_ID, WorkflowState.DONE)).thenAnswer(invocation -> {
            // The query auto-flushes pending changes, so the task must still be in its source state here.
            assertThat(task.getState()).isEqualTo(WorkflowState.BACKLOG);
            assertThat(task.getStateId()).isEqualTo(BACKLOG_STATE_ID);
            assertThat(task.getPosition()).isEqualTo(5);
            return 2;
        });

        TaskResponse response = taskService.moveTask(PROJECT_ID, TASK_ID,
                new MoveTaskRequest(WorkflowState.DONE));

        assertThat(response.state()).isEqualTo(WorkflowState.DONE);
        assertThat(task.getStateId()).isEqualTo(DONE_STATE_ID);
        assertThat(response.position()).isEqualTo(2);
    }

    @Test
    void getBoardGroupsTasksIntoEnumOrderedColumns() {
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        Task backlogFirst = task(UUID.randomUUID(), 1, WorkflowState.BACKLOG, 0, CREATED_AT);
        Task done = task(UUID.randomUUID(), 2, WorkflowState.DONE, 0, CREATED_AT);
        Task backlogSecond = task(UUID.randomUUID(), 3, WorkflowState.BACKLOG, 1, CREATED_AT);
        when(taskRepository.findAllForProject(PROJECT_ID)).thenReturn(List.of(backlogFirst, done, backlogSecond));

        BoardResponse board = taskService.getBoard(PROJECT_ID);

        assertThat(board.projectId()).isEqualTo(PROJECT_ID);
        assertThat(board.projectPrefix()).isEqualTo("KAN");
        assertThat(board.projectName()).isEqualTo("Board");
        assertThat(board.columns().keySet())
                .containsExactly(WorkflowState.BACKLOG, WorkflowState.IN_PROGRESS, WorkflowState.REVIEW,
                        WorkflowState.DONE);
        assertThat(board.columns().get(WorkflowState.BACKLOG))
                .extracting(TaskResponse::id)
                .containsExactly(backlogFirst.getId(), backlogSecond.getId());
        assertThat(board.columns().get(WorkflowState.BACKLOG))
                .extracting(TaskResponse::ticketKey)
                .containsExactly("KAN-1", "KAN-3");
        assertThat(board.columns().get(WorkflowState.IN_PROGRESS)).isEmpty();
        assertThat(board.columns().get(WorkflowState.REVIEW)).isEmpty();
        assertThat(board.columns().get(WorkflowState.DONE))
                .extracting(TaskResponse::id)
                .containsExactly(done.getId());
    }

    @Test
    void getBoardThrowsWhenTheProjectIsMissing() {
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getBoard(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
        verifyNoInteractions(taskRepository);
    }

    private Project project() {
        Project project = new Project(OWNER_ID, "KAN", "Board", null);
        return TestEntities.withAudit(project, PROJECT_ID, CREATED_AT, CREATED_AT);
    }

    private Task task(UUID id, long ticketNumber, WorkflowState state, int position, Instant updatedAt) {
        Task task = Task.builder()
                .projectId(PROJECT_ID)
                .ticketNumber(ticketNumber)
                .title("Task")
                .state(state)
                .stateId(stateIdFor(state))
                .priority(Priority.MEDIUM)
                .position(position)
                .build();
        return TestEntities.withAudit(task, id, CREATED_AT, updatedAt);
    }

    private WorkflowStateDefinition stubState(WorkflowState state) {
        WorkflowStateDefinition definition = TestEntities.withId(
                new WorkflowStateDefinition(PROJECT_ID, state.defaultStateName(), state.ordinal()),
                stateIdFor(state));
        when(workflowStateRepository.findByProjectIdAndNameIgnoreCase(PROJECT_ID, state.defaultStateName()))
                .thenReturn(Optional.of(definition));
        return definition;
    }

    private static UUID stateIdFor(WorkflowState state) {
        return switch (state) {
            case BACKLOG -> BACKLOG_STATE_ID;
            case IN_PROGRESS -> IN_PROGRESS_STATE_ID;
            case REVIEW -> REVIEW_STATE_ID;
            case DONE -> DONE_STATE_ID;
        };
    }
}
