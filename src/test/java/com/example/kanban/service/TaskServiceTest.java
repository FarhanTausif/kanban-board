package com.example.kanban.service;

import com.example.kanban.dto.BoardColumnResponse;
import com.example.kanban.dto.BoardResponse;
import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.MoveTaskRequest;
import com.example.kanban.dto.TaskRequest;
import com.example.kanban.dto.TaskResponse;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.TaskNotFoundException;
import com.example.kanban.exception.WorkflowStateNotFoundException;
import com.example.kanban.model.Priority;
import com.example.kanban.model.Project;
import com.example.kanban.model.Task;
import com.example.kanban.model.WorkflowState;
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
    void createTaskAppendsToTheFirstWorkflowStateAllocatesATicketAndDefaultsPriorityToMedium() {
        Project project = project();
        when(projectRepository.findByIdForUpdate(PROJECT_ID)).thenReturn(Optional.of(project));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog(), inProgress(), review(), done()));
        when(taskRepository.nextPosition(PROJECT_ID, BACKLOG_STATE_ID)).thenReturn(4);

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
        assertThat(task.getStateId()).isEqualTo(BACKLOG_STATE_ID);
        assertThat(task.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(task.getPosition()).isEqualTo(4);
        assertThat(task.getCreatedAt()).isBetween(before, after);
        assertThat(task.getUpdatedAt()).isEqualTo(task.getCreatedAt());
    }

    @Test
    void createTaskUsesTheProjectsFirstOrderedStateEvenWhenItIsCustom() {
        Project project = project();
        UUID triageId = UUID.fromString("88888888-8888-8888-8888-888888888888");
        WorkflowState triage = state(triageId, "Triage", 0);
        when(projectRepository.findByIdForUpdate(PROJECT_ID)).thenReturn(Optional.of(project));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(triage, done()));
        when(taskRepository.nextPosition(PROJECT_ID, triageId)).thenReturn(0);

        taskService.createTask(PROJECT_ID, new TaskRequest("Task", null, null));

        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(saved.capture());
        assertThat(saved.getValue().getStateId()).isEqualTo(triageId);
        assertThat(saved.getValue().getPosition()).isZero();
    }

    @Test
    void createTaskKeepsTheRequestedPriority() {
        when(projectRepository.findByIdForUpdate(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));
        when(taskRepository.nextPosition(PROJECT_ID, BACKLOG_STATE_ID)).thenReturn(0);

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
    void createTaskThrowsWhenTheProjectHasNoWorkflowStates() {
        when(projectRepository.findByIdForUpdate(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID)).thenReturn(List.of());

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID, new TaskRequest("Task", null, null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no workflow states");
        verify(taskRepository, never()).nextPosition(any(), any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void createTaskRejectsBlankTitle() {
        when(projectRepository.findByIdForUpdate(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));
        when(taskRepository.nextPosition(PROJECT_ID, BACKLOG_STATE_ID)).thenReturn(0);

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID, new TaskRequest("  ", null, null)))
                .isInstanceOf(IllegalArgumentException.class);
        verify(taskRepository, never()).save(any());
    }

    @Test
    void getTaskUsesTheProjectScopedLookupAndReturnsStateIdNameAndTicketKey() {
        Task task = task(TASK_ID, 1, BACKLOG_STATE_ID, 1, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, BACKLOG_STATE_ID))
                .thenReturn(Optional.of(backlog()));

        TaskResponse response = taskService.getTask(PROJECT_ID, TASK_ID);

        assertThat(response.id()).isEqualTo(TASK_ID);
        assertThat(response.projectId()).isEqualTo(PROJECT_ID);
        assertThat(response.ticketNumber()).isEqualTo(1);
        assertThat(response.ticketKey()).isEqualTo("KAN-1");
        assertThat(response.stateId()).isEqualTo(BACKLOG_STATE_ID);
        assertThat(response.stateName()).isEqualTo("Backlog");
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
    void listTasksKeepsRepositoryOrderAndResolvesStateNames() {
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog(), inProgress(), review(), done()));
        when(taskRepository.findAllForProject(PROJECT_ID)).thenReturn(List.of(
                task(UUID.randomUUID(), 1, BACKLOG_STATE_ID, 0, CREATED_AT),
                task(UUID.randomUUID(), 2, REVIEW_STATE_ID, 1, CREATED_AT)));

        List<TaskResponse> tasks = taskService.listTasks(PROJECT_ID);

        assertThat(tasks).extracting(TaskResponse::position).containsExactly(0, 1);
        assertThat(tasks).extracting(TaskResponse::ticketKey).containsExactly("KAN-1", "KAN-2");
        assertThat(tasks).extracting(TaskResponse::stateName).containsExactly("Backlog", "Review");
    }

    @Test
    void updateTaskChangesOnlyEditableFieldsAndKeepsTheState() {
        Task task = task(TASK_ID, 1, REVIEW_STATE_ID, 2, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, REVIEW_STATE_ID))
                .thenReturn(Optional.of(review()));

        Instant before = Instant.now();
        TaskResponse response = taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("  Renamed  ", "New description", Priority.HIGH));
        Instant after = Instant.now();

        assertThat(response.title()).isEqualTo("Renamed");
        assertThat(response.description()).isEqualTo("New description");
        assertThat(response.priority()).isEqualTo(Priority.HIGH);
        assertThat(response.stateId()).isEqualTo(REVIEW_STATE_ID);
        assertThat(response.stateName()).isEqualTo("Review");
        assertThat(response.position()).isEqualTo(2);
        assertThat(response.ticketKey()).isEqualTo("KAN-1");
        assertThat(response.updatedAt()).isBetween(before, after);
        verify(taskRepository).save(task);
    }

    @Test
    void updateTaskWithNullPriorityKeepsTheCurrentPriority() {
        Task task = task(TASK_ID, 1, REVIEW_STATE_ID, 2, CREATED_AT);
        task.setPriority(Priority.LOW);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, REVIEW_STATE_ID))
                .thenReturn(Optional.of(review()));

        TaskResponse response = taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("Renamed", null, null));

        assertThat(response.priority()).isEqualTo(Priority.LOW);
    }

    @Test
    void deleteTaskDeletesTheScopedTask() {
        Task task = task(TASK_ID, 1, DONE_STATE_ID, 0, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));

        taskService.deleteTask(PROJECT_ID, TASK_ID);

        verify(taskRepository).delete(task);
    }

    @Test
    void movingToTheCurrentStateIsANoOp() {
        Task task = task(TASK_ID, 1, BACKLOG_STATE_ID, 2, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, BACKLOG_STATE_ID))
                .thenReturn(Optional.of(backlog()));

        TaskResponse response = taskService.moveTask(PROJECT_ID, TASK_ID,
                new MoveTaskRequest(BACKLOG_STATE_ID));

        assertThat(response.stateId()).isEqualTo(BACKLOG_STATE_ID);
        assertThat(response.stateName()).isEqualTo("Backlog");
        assertThat(response.ticketKey()).isEqualTo("KAN-1");
        assertThat(response.updatedAt()).isEqualTo(CREATED_AT);
        verify(taskRepository, never()).nextPosition(any(), any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void movingToAnotherStateAppendsToThatColumn() {
        Task task = task(TASK_ID, 1, BACKLOG_STATE_ID, 0, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, REVIEW_STATE_ID))
                .thenReturn(Optional.of(review()));
        when(taskRepository.nextPosition(PROJECT_ID, REVIEW_STATE_ID)).thenReturn(5);

        Instant before = Instant.now();
        TaskResponse response = taskService.moveTask(PROJECT_ID, TASK_ID,
                new MoveTaskRequest(REVIEW_STATE_ID));
        Instant after = Instant.now();

        assertThat(response.stateId()).isEqualTo(REVIEW_STATE_ID);
        assertThat(response.stateName()).isEqualTo("Review");
        assertThat(task.getStateId()).isEqualTo(REVIEW_STATE_ID);
        assertThat(response.position()).isEqualTo(5);
        assertThat(response.updatedAt()).isBetween(before, after);
        verify(taskRepository).save(task);
    }

    @Test
    void movingToAnotherStateReadsTheNextPositionBeforeChangingTheState() {
        Task task = task(TASK_ID, 1, BACKLOG_STATE_ID, 5, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, DONE_STATE_ID))
                .thenReturn(Optional.of(done()));
        when(taskRepository.nextPosition(PROJECT_ID, DONE_STATE_ID)).thenAnswer(invocation -> {
            // The query auto-flushes pending changes, so the task must still be in its source state here.
            assertThat(task.getStateId()).isEqualTo(BACKLOG_STATE_ID);
            assertThat(task.getPosition()).isEqualTo(5);
            return 2;
        });

        TaskResponse response = taskService.moveTask(PROJECT_ID, TASK_ID,
                new MoveTaskRequest(DONE_STATE_ID));

        assertThat(response.stateId()).isEqualTo(DONE_STATE_ID);
        assertThat(response.stateName()).isEqualTo("Done");
        assertThat(task.getStateId()).isEqualTo(DONE_STATE_ID);
        assertThat(response.position()).isEqualTo(2);
    }

    @Test
    void movingToAStateFromAnotherProjectIsReportedAsMissing() {
        Task task = task(TASK_ID, 1, BACKLOG_STATE_ID, 0, CREATED_AT);
        UUID foreignStateId = UUID.randomUUID();
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, foreignStateId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.moveTask(PROJECT_ID, TASK_ID,
                new MoveTaskRequest(foreignStateId)))
                .isInstanceOf(WorkflowStateNotFoundException.class)
                .hasMessageContaining(foreignStateId.toString());
        verify(taskRepository, never()).nextPosition(any(), any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void getBoardReturnsOrderedColumnsWithTheirTasks() {
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog(), inProgress(), review(), done()));
        Task backlogFirst = task(UUID.randomUUID(), 1, BACKLOG_STATE_ID, 0, CREATED_AT);
        Task doneTask = task(UUID.randomUUID(), 2, DONE_STATE_ID, 0, CREATED_AT);
        Task backlogSecond = task(UUID.randomUUID(), 3, BACKLOG_STATE_ID, 1, CREATED_AT);
        when(taskRepository.findAllForProject(PROJECT_ID))
                .thenReturn(List.of(backlogFirst, doneTask, backlogSecond));

        BoardResponse board = taskService.getBoard(PROJECT_ID);

        assertThat(board.projectId()).isEqualTo(PROJECT_ID);
        assertThat(board.projectPrefix()).isEqualTo("KAN");
        assertThat(board.projectName()).isEqualTo("Board");
        assertThat(board.columns()).extracting(BoardColumnResponse::stateId)
                .containsExactly(BACKLOG_STATE_ID, IN_PROGRESS_STATE_ID, REVIEW_STATE_ID, DONE_STATE_ID);
        assertThat(board.columns()).extracting(BoardColumnResponse::stateName)
                .containsExactly("Backlog", "In Progress", "Review", "Done");
        assertThat(board.columns()).extracting(BoardColumnResponse::position)
                .containsExactly(0, 1, 2, 3);
        assertThat(board.columns().get(0).tasks())
                .extracting(TaskResponse::id)
                .containsExactly(backlogFirst.getId(), backlogSecond.getId());
        assertThat(board.columns().get(0).tasks())
                .extracting(TaskResponse::ticketKey)
                .containsExactly("KAN-1", "KAN-3");
        assertThat(board.columns().get(0).tasks())
                .extracting(TaskResponse::stateName)
                .containsOnly("Backlog");
        assertThat(board.columns().get(1).tasks()).isEmpty();
        assertThat(board.columns().get(2).tasks()).isEmpty();
        assertThat(board.columns().get(3).tasks())
                .extracting(TaskResponse::id)
                .containsExactly(doneTask.getId());
        assertThat(board.columns().get(3).tasks())
                .extracting(TaskResponse::stateName)
                .containsExactly("Done");
    }

    @Test
    void getBoardThrowsWhenTheProjectIsMissing() {
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getBoard(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
        verifyNoInteractions(taskRepository, workflowStateRepository);
    }

    private Project project() {
        Project project = new Project(OWNER_ID, "KAN", "Board", null);
        return TestEntities.withAudit(project, PROJECT_ID, CREATED_AT, CREATED_AT);
    }

    private Task task(UUID id, long ticketNumber, UUID stateId, int position, Instant updatedAt) {
        Task task = Task.builder()
                .projectId(PROJECT_ID)
                .ticketNumber(ticketNumber)
                .title("Task")
                .stateId(stateId)
                .priority(Priority.MEDIUM)
                .position(position)
                .build();
        return TestEntities.withAudit(task, id, CREATED_AT, updatedAt);
    }

    private WorkflowState backlog() {
        return state(BACKLOG_STATE_ID, "Backlog", 0);
    }

    private WorkflowState inProgress() {
        return state(IN_PROGRESS_STATE_ID, "In Progress", 1);
    }

    private WorkflowState review() {
        return state(REVIEW_STATE_ID, "Review", 2);
    }

    private WorkflowState done() {
        return state(DONE_STATE_ID, "Done", 3);
    }

    private WorkflowState state(UUID id, String name, int position) {
        return TestEntities.withId(new WorkflowState(PROJECT_ID, name, position), id);
    }
}
