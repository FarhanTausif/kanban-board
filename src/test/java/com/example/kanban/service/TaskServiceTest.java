package com.example.kanban.service;

import com.example.kanban.dto.BoardColumnResponse;
import com.example.kanban.dto.BoardResponse;
import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.MoveTaskRequest;
import com.example.kanban.dto.ReorderTaskRequest;
import com.example.kanban.dto.TaskRequest;
import com.example.kanban.dto.TaskResponse;
import com.example.kanban.exception.ForbiddenOperationException;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.TaskNotFoundException;
import com.example.kanban.exception.WorkflowStateNotFoundException;
import com.example.kanban.model.Priority;
import com.example.kanban.model.Project;
import com.example.kanban.model.ProjectMember;
import com.example.kanban.model.Task;
import com.example.kanban.model.TaskType;
import com.example.kanban.model.User;
import com.example.kanban.model.UserRole;
import com.example.kanban.model.WorkflowState;
import com.example.kanban.repository.ProjectMemberRepository;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.TaskRepository;
import com.example.kanban.repository.UserRepository;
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
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID REPORTER_ID = UUID.fromString("12121212-1212-1212-1212-121212121212");
    private static final UUID ASSIGNEE_ID = UUID.fromString("13131313-1313-1313-1313-131313131313");
    private static final UUID TESTER_ID = UUID.fromString("14141414-1414-1414-1414-141414141414");
    private static final UUID PROJECT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID TASK_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID TASK_ID_2 = UUID.fromString("34343434-3434-3434-3434-343434343434");
    private static final UUID TASK_ID_3 = UUID.fromString("35353535-3535-3535-3535-353535353535");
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

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    private TaskService taskService;

    @BeforeEach
    void setUp() {
        taskService = new TaskService(projectRepository, taskRepository, workflowStateRepository,
                userRepository, projectMemberRepository, currentUserProvider);
        lenient().when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> TestEntities.withId(invocation.getArgument(0), TASK_ID));
        lenient().when(currentUserProvider.currentUserId()).thenReturn(REPORTER_ID);
        lenient().when(currentUserProvider.currentUserRole()).thenReturn(UserRole.USER);
    }

    @Test
    void createTaskAppendsToTheFirstWorkflowStateAllocatesATicketAndDefaultsPriorityToMedium() {
        Project project = project();
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project));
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
        assertThat(task.getType()).isEqualTo(TaskType.TASK);
        assertThat(task.getStoryPoints()).isNull();
        assertThat(task.getStateId()).isEqualTo(BACKLOG_STATE_ID);
        assertThat(task.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(task.getPosition()).isEqualTo(4);
        assertThat(task.getAssigneeId()).isNull();
        assertThat(task.getReporterId()).isEqualTo(REPORTER_ID);
        assertThat(task.getTesterId()).isNull();
        assertThat(task.getCreatedAt()).isBetween(before, after);
        assertThat(task.getUpdatedAt()).isEqualTo(task.getCreatedAt());
    }

    @Test
    void createTaskStoresTypeStoryPointsAndValidatedUserReferences() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));
        when(taskRepository.nextPosition(PROJECT_ID, BACKLOG_STATE_ID)).thenReturn(0);
        when(userRepository.findById(ASSIGNEE_ID)).thenReturn(Optional.of(
                user(ASSIGNEE_ID, "assignee", UserRole.USER, true)));
        when(userRepository.findById(TESTER_ID)).thenReturn(Optional.of(
                user(TESTER_ID, "tester", UserRole.USER, true)));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, ASSIGNEE_ID)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, TESTER_ID)).thenReturn(true);

        taskService.createTask(PROJECT_ID, new TaskRequest("Task", null, Priority.HIGH, TaskType.BUG,
                5, ASSIGNEE_ID, TESTER_ID));

        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(saved.capture());
        Task task = saved.getValue();
        assertThat(task.getType()).isEqualTo(TaskType.BUG);
        assertThat(task.getStoryPoints()).isEqualTo(5);
        assertThat(task.getPriority()).isEqualTo(Priority.HIGH);
        assertThat(task.getAssigneeId()).isEqualTo(ASSIGNEE_ID);
        assertThat(task.getReporterId()).isEqualTo(REPORTER_ID);
        assertThat(task.getTesterId()).isEqualTo(TESTER_ID);
        verify(projectMemberRepository, never()).save(any());
    }

    @Test
    void createTaskUsesTheProjectsFirstOrderedStateEvenWhenItIsCustom() {
        Project project = project();
        UUID triageId = UUID.fromString("88888888-8888-8888-8888-888888888888");
        WorkflowState triage = state(triageId, "Triage", 0);
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project));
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
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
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
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID, new TaskRequest("Task", null, null)))
                .isInstanceOf(ProjectNotFoundException.class);
        verifyNoInteractions(workflowStateRepository);
        verify(taskRepository, never()).nextPosition(any(), any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void createTaskThrowsWhenTheProjectHasNoWorkflowStates() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID)).thenReturn(List.of());

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID, new TaskRequest("Task", null, null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no workflow states");
        verify(taskRepository, never()).nextPosition(any(), any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void createTaskRejectsBlankTitle() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID, new TaskRequest("  ", null, null)))
                .isInstanceOf(InvalidRequestException.class)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("title");
        verify(taskRepository, never()).save(any());
    }

    @Test
    void createTaskRejectsATooLongTitle() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID,
                new TaskRequest("a".repeat(Task.MAX_TITLE_LENGTH + 1), null, null)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at most " + Task.MAX_TITLE_LENGTH)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("title");
        verify(taskRepository, never()).save(any());
    }

    @Test
    void createTaskRejectsATooLongDescription() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID,
                new TaskRequest("Task", "a".repeat(Task.MAX_DESCRIPTION_LENGTH + 1), null)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at most " + Task.MAX_DESCRIPTION_LENGTH)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("description");
        verify(taskRepository, never()).save(any());
    }

    @Test
    void createTaskAcceptsADescriptionAtTheLimit() {
        Project project = project();
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));
        when(taskRepository.nextPosition(PROJECT_ID, BACKLOG_STATE_ID)).thenReturn(0);
        String description = "a".repeat(Task.MAX_DESCRIPTION_LENGTH);

        taskService.createTask(PROJECT_ID, new TaskRequest("Task", description, null));

        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(saved.capture());
        assertThat(saved.getValue().getDescription()).isEqualTo(description);
    }

    @Test
    void createTaskRejectsNegativeStoryPoints() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID,
                new TaskRequest("Task", null, null, TaskType.TASK, -1, null, null)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("storyPoints")
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("storyPoints");
        verify(taskRepository, never()).save(any());
    }

    @Test
    void createTaskRejectsAMissingAssigneeOrTester() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));
        when(userRepository.findById(ASSIGNEE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID,
                new TaskRequest("Task", null, null, TaskType.TASK, null, ASSIGNEE_ID, null)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining(ASSIGNEE_ID.toString())
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("assigneeId");

        when(userRepository.findById(TESTER_ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID,
                new TaskRequest("Task", null, null, TaskType.TASK, null, null, TESTER_ID)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining(TESTER_ID.toString())
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("testerId");
        verify(taskRepository, never()).save(any());
    }

    @Test
    void regularMemberCannotAssignOrTestWithAnOutsideAccount() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));
        when(userRepository.findById(ASSIGNEE_ID)).thenReturn(Optional.of(
                user(ASSIGNEE_ID, "outsider", UserRole.USER, true)));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, ASSIGNEE_ID)).thenReturn(false);

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID,
                new TaskRequest("Task", null, null, TaskType.TASK, null, ASSIGNEE_ID, null)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("must already be a member")
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("assigneeId");

        when(userRepository.findById(TESTER_ID)).thenReturn(Optional.of(
                user(TESTER_ID, "outsider", UserRole.USER, true)));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, TESTER_ID)).thenReturn(false);
        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID,
                new TaskRequest("Task", null, null, TaskType.TASK, null, null, TESTER_ID)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("must already be a member")
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("testerId");

        verify(projectMemberRepository, never()).save(any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void projectManagerAutoAddsOutsiderAssigneeAndTesterAsMembers() {
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.PROJECT_MANAGER);
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));
        when(taskRepository.nextPosition(PROJECT_ID, BACKLOG_STATE_ID)).thenReturn(0);
        when(userRepository.findById(ASSIGNEE_ID)).thenReturn(Optional.of(
                user(ASSIGNEE_ID, "assignee", UserRole.USER, true)));
        when(userRepository.findById(TESTER_ID)).thenReturn(Optional.of(
                user(TESTER_ID, "tester", UserRole.USER, true)));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, ASSIGNEE_ID)).thenReturn(false);
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, TESTER_ID)).thenReturn(false);

        taskService.createTask(PROJECT_ID, new TaskRequest("Task", null, null, TaskType.TASK, null,
                ASSIGNEE_ID, TESTER_ID));

        ArgumentCaptor<ProjectMember> memberships = ArgumentCaptor.forClass(ProjectMember.class);
        verify(projectMemberRepository, times(2)).save(memberships.capture());
        assertThat(memberships.getAllValues())
                .extracting(ProjectMember::getProjectId, ProjectMember::getUserId)
                .containsExactly(
                        tuple(PROJECT_ID, ASSIGNEE_ID),
                        tuple(PROJECT_ID, TESTER_ID));
        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(saved.capture());
        assertThat(saved.getValue().getAssigneeId()).isEqualTo(ASSIGNEE_ID);
        assertThat(saved.getValue().getTesterId()).isEqualTo(TESTER_ID);
    }

    @Test
    void projectManagerAutoAddsTheSameOutsiderOnlyOnceWhenAssigningBothRoles() {
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.PROJECT_MANAGER);
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));
        when(taskRepository.nextPosition(PROJECT_ID, BACKLOG_STATE_ID)).thenReturn(0);
        when(userRepository.findById(ASSIGNEE_ID)).thenReturn(Optional.of(
                user(ASSIGNEE_ID, "assignee", UserRole.USER, true)));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, ASSIGNEE_ID)).thenReturn(false);

        taskService.createTask(PROJECT_ID, new TaskRequest("Task", null, null, TaskType.TASK, null,
                ASSIGNEE_ID, ASSIGNEE_ID));

        verify(projectMemberRepository).save(any(ProjectMember.class));
    }

    @Test
    void managerAssignmentDoesNotCreateMembershipForTheOwnerOrAGlobalAdmin() {
        UUID adminId = UUID.fromString("15151515-1515-1515-1515-151515151515");
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.PROJECT_MANAGER);
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));
        when(taskRepository.nextPosition(PROJECT_ID, BACKLOG_STATE_ID)).thenReturn(0);
        when(userRepository.findById(OWNER_ID)).thenReturn(Optional.of(
                user(OWNER_ID, "owner", UserRole.PROJECT_MANAGER, true)));
        when(userRepository.findById(adminId)).thenReturn(Optional.of(
                user(adminId, "admin", UserRole.ADMIN, true)));

        taskService.createTask(PROJECT_ID, new TaskRequest("Task", null, null, TaskType.TASK, null,
                OWNER_ID, adminId));

        verify(projectMemberRepository, never()).existsByProjectIdAndUserId(any(), any());
        verify(projectMemberRepository, never()).save(any());
    }

    @Test
    void assignmentRejectsDisabledAccountsEvenForProjectManagers() {
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.PROJECT_MANAGER);
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));
        when(userRepository.findById(ASSIGNEE_ID)).thenReturn(Optional.of(
                user(ASSIGNEE_ID, "disabled", UserRole.USER, false)));

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID,
                new TaskRequest("Task", null, null, TaskType.TASK, null, ASSIGNEE_ID, null)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("disabled")
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("assigneeId");

        verify(projectMemberRepository, never()).save(any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void managerAssignmentDoesNotAutoAddAMemberWhenAnotherTargetIsInvalid() {
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.PROJECT_MANAGER);
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog()));
        when(userRepository.findById(ASSIGNEE_ID)).thenReturn(Optional.of(
                user(ASSIGNEE_ID, "outsider", UserRole.USER, true)));
        when(userRepository.findById(TESTER_ID)).thenReturn(Optional.empty());
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, ASSIGNEE_ID)).thenReturn(false);

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID,
                new TaskRequest("Task", null, null, TaskType.TASK, null, ASSIGNEE_ID, TESTER_ID)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining(TESTER_ID.toString())
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("testerId");

        verify(projectMemberRepository, never()).save(any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void getTaskUsesTheProjectScopedLookupAndReturnsStateIdNameAndTicketKey() {
        Task task = task(TASK_ID, 1, BACKLOG_STATE_ID, 1, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findAccessibleByUser(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, BACKLOG_STATE_ID))
                .thenReturn(Optional.of(backlog()));

        TaskResponse response = taskService.getTask(PROJECT_ID, TASK_ID);

        assertThat(response.id()).isEqualTo(TASK_ID);
        assertThat(response.projectId()).isEqualTo(PROJECT_ID);
        assertThat(response.ticketNumber()).isEqualTo(1);
        assertThat(response.ticketKey()).isEqualTo("KAN-1");
        assertThat(response.type()).isEqualTo(TaskType.TASK);
        assertThat(response.storyPoints()).isNull();
        assertThat(response.stateId()).isEqualTo(BACKLOG_STATE_ID);
        assertThat(response.stateName()).isEqualTo("Backlog");
        assertThat(response.priority()).isEqualTo(Priority.MEDIUM);
        assertThat(response.position()).isEqualTo(1);
        assertThat(response.reporterId()).isEqualTo(REPORTER_ID);
        assertThat(response.assigneeId()).isNull();
        assertThat(response.testerId()).isNull();
    }

    @Test
    void getTaskThrowsWhenTheTaskIsInAnotherProjectOrMissing() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getTask(PROJECT_ID, TASK_ID))
                .isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void listTasksKeepsRepositoryOrderAndResolvesStateNames() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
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
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, REVIEW_STATE_ID))
                .thenReturn(Optional.of(review()));

        Instant before = Instant.now();
        TaskResponse response = taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("  Renamed  ", "New description", Priority.HIGH));
        Instant after = Instant.now();

        assertThat(response.title()).isEqualTo("Renamed");
        assertThat(response.description()).isEqualTo("New description");
        assertThat(response.priority()).isEqualTo(Priority.HIGH);
        assertThat(response.type()).isEqualTo(TaskType.TASK);
        assertThat(response.storyPoints()).isNull();
        assertThat(response.assigneeId()).isNull();
        assertThat(response.reporterId()).isEqualTo(REPORTER_ID);
        assertThat(response.testerId()).isNull();
        assertThat(response.stateId()).isEqualTo(REVIEW_STATE_ID);
        assertThat(response.stateName()).isEqualTo("Review");
        assertThat(response.position()).isEqualTo(2);
        assertThat(response.ticketKey()).isEqualTo("KAN-1");
        assertThat(response.updatedAt()).isBetween(before, after);
        verify(taskRepository).save(task);
    }

    @Test
    void updateTaskChangesMetadataUsersAndKeepsReporterImmutable() {
        Task task = task(TASK_ID, 1, REVIEW_STATE_ID, 2, CREATED_AT);
        task.setType(TaskType.STORY);
        task.setStoryPoints(3);
        task.setAssigneeId(OWNER_ID);
        task.setTesterId(OWNER_ID);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, REVIEW_STATE_ID))
                .thenReturn(Optional.of(review()));
        when(userRepository.findById(ASSIGNEE_ID)).thenReturn(Optional.of(
                user(ASSIGNEE_ID, "assignee", UserRole.USER, true)));
        when(userRepository.findById(TESTER_ID)).thenReturn(Optional.of(
                user(TESTER_ID, "tester", UserRole.USER, true)));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, ASSIGNEE_ID)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, TESTER_ID)).thenReturn(true);

        TaskResponse response = taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("Renamed", "Description", Priority.URGENT, TaskType.ENHANCEMENT, 8,
                        ASSIGNEE_ID, TESTER_ID));

        assertThat(response.type()).isEqualTo(TaskType.ENHANCEMENT);
        assertThat(response.storyPoints()).isEqualTo(8);
        assertThat(response.priority()).isEqualTo(Priority.URGENT);
        assertThat(response.assigneeId()).isEqualTo(ASSIGNEE_ID);
        assertThat(response.reporterId()).isEqualTo(REPORTER_ID);
        assertThat(task.getReporterId()).isEqualTo(REPORTER_ID);
        assertThat(response.testerId()).isEqualTo(TESTER_ID);
        verify(projectMemberRepository, never()).save(any());
    }

    @Test
    void adminUpdateAutoAddsAnOutsiderAndUnassignmentKeepsMembership() {
        Task task = task(TASK_ID, 1, REVIEW_STATE_ID, 2, CREATED_AT);
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.ADMIN);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findByIdForUpdate(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, REVIEW_STATE_ID))
                .thenReturn(Optional.of(review()));
        when(userRepository.findById(ASSIGNEE_ID)).thenReturn(Optional.of(
                user(ASSIGNEE_ID, "outsider", UserRole.USER, true)));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, ASSIGNEE_ID)).thenReturn(false);

        TaskResponse assigned = taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("Assigned", null, Priority.HIGH, TaskType.TASK, null, ASSIGNEE_ID, null));

        assertThat(assigned.assigneeId()).isEqualTo(ASSIGNEE_ID);
        ArgumentCaptor<ProjectMember> membership = ArgumentCaptor.forClass(ProjectMember.class);
        verify(projectMemberRepository).save(membership.capture());
        assertThat(membership.getValue().getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(membership.getValue().getUserId()).isEqualTo(ASSIGNEE_ID);

        TaskResponse unassigned = taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("Unassigned", null, Priority.HIGH, TaskType.TASK, null, null, null));

        assertThat(unassigned.assigneeId()).isNull();
        assertThat(unassigned.testerId()).isNull();
        verify(projectMemberRepository, never()).delete(any());
        verify(projectMemberRepository).save(any(ProjectMember.class));
    }

    @Test
    void updateTaskDoesNotReAddARemovedMemberAsAssignee() {
        // An admin edits a ticket whose assignee was removed from the project, leaving the assignee
        // unchanged. The removed person must not regain project access through the ticket edit (H1).
        Task task = task(TASK_ID, 1, REVIEW_STATE_ID, 2, CREATED_AT);
        task.setAssigneeId(ASSIGNEE_ID);
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.ADMIN);
        when(projectRepository.findByIdForUpdate(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, REVIEW_STATE_ID))
                .thenReturn(Optional.of(review()));

        TaskResponse response = taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("Renamed", null, Priority.HIGH, TaskType.TASK, null, ASSIGNEE_ID, null));

        assertThat(response.assigneeId()).isEqualTo(ASSIGNEE_ID);
        assertThat(task.getAssigneeId()).isEqualTo(ASSIGNEE_ID);
        // The unchanged (removed) assignee is not validated and not re-added as a member.
        verify(userRepository, never()).findById(any());
        verify(projectMemberRepository, never()).save(any());
    }

    @Test
    void regularMemberCannotAssignAnOutsiderWhenUpdatingTheirOwnTicket() {
        Task task = task(TASK_ID, 1, REVIEW_STATE_ID, 2, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(userRepository.findById(ASSIGNEE_ID)).thenReturn(Optional.of(
                user(ASSIGNEE_ID, "outsider", UserRole.USER, true)));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, ASSIGNEE_ID)).thenReturn(false);

        assertThatThrownBy(() -> taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("Hijacked assignee", null, Priority.HIGH, TaskType.TASK, null,
                        ASSIGNEE_ID, null)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("must already be a member")
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("assigneeId");
        assertThat(task.getAssigneeId()).isNull();
        verify(projectMemberRepository, never()).save(any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void updateTaskWithNullOptionalFieldsClearsThemButKeepsNullTypePriority() {
        Task task = task(TASK_ID, 1, REVIEW_STATE_ID, 2, CREATED_AT);
        task.setPriority(Priority.LOW);
        task.setType(TaskType.BUG);
        task.setStoryPoints(5);
        task.setAssigneeId(OWNER_ID);
        task.setTesterId(OWNER_ID);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, REVIEW_STATE_ID))
                .thenReturn(Optional.of(review()));

        TaskResponse response = taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("Renamed", null, null));

        assertThat(response.priority()).isEqualTo(Priority.LOW);
        assertThat(response.type()).isEqualTo(TaskType.BUG);
        assertThat(response.storyPoints()).isNull();
        assertThat(response.assigneeId()).isNull();
        assertThat(response.testerId()).isNull();
        assertThat(response.reporterId()).isEqualTo(REPORTER_ID);
    }

    @Test
    void updateTaskRejectsATooLongTitleWithoutMutating() {
        Task task = task(TASK_ID, 1, REVIEW_STATE_ID, 2, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));

        assertThatThrownBy(() -> taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("a".repeat(Task.MAX_TITLE_LENGTH + 1), null, null)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at most " + Task.MAX_TITLE_LENGTH)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("title");
        assertThat(task.getTitle()).isEqualTo("Task");
        verify(taskRepository, never()).save(any());
    }

    @Test
    void updateTaskRejectsATooLongDescriptionWithoutMutating() {
        Task task = task(TASK_ID, 1, REVIEW_STATE_ID, 2, CREATED_AT);
        task.setDescription("Existing");
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));

        assertThatThrownBy(() -> taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("Renamed", "a".repeat(Task.MAX_DESCRIPTION_LENGTH + 1), Priority.LOW)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at most " + Task.MAX_DESCRIPTION_LENGTH)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("description");
        assertThat(task.getDescription()).isEqualTo("Existing");
        verify(taskRepository, never()).save(any());
    }

    @Test
    void updateTaskRejectsMissingUsersAndNegativeStoryPointsWithoutMutating() {
        Task task = task(TASK_ID, 1, REVIEW_STATE_ID, 2, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(userRepository.findById(ASSIGNEE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("Renamed", null, Priority.LOW, TaskType.BUG, 2, ASSIGNEE_ID, null)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining(ASSIGNEE_ID.toString())
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("assigneeId");
        assertThatThrownBy(() -> taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("Renamed", null, Priority.LOW, TaskType.BUG, -1, null, null)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("storyPoints")
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("storyPoints");
        assertThat(task.getTitle()).isEqualTo("Task");
        assertThat(task.getType()).isEqualTo(TaskType.TASK);
        verify(taskRepository, never()).save(any());
    }

    @Test
    void deleteTaskDeletesTheScopedTask() {
        Task task = task(TASK_ID, 1, DONE_STATE_ID, 0, CREATED_AT);
        when(projectRepository.findAccessibleByUser(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));

        taskService.deleteTask(PROJECT_ID, TASK_ID);

        verify(taskRepository).delete(task);
    }

    @Test
    void movingToTheCurrentStateIsANoOp() {
        Task task = task(TASK_ID, 1, BACKLOG_STATE_ID, 2, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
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
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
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
        verify(projectRepository).findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID);
        verify(projectRepository, never()).findById(any());
    }

    @Test
    void movingToAnotherStateReadsTheNextPositionBeforeChangingTheState() {
        Task task = task(TASK_ID, 1, BACKLOG_STATE_ID, 5, CREATED_AT);
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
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
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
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
    void moveTaskThrowsWhenTheProjectIsMissing() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.moveTask(PROJECT_ID, TASK_ID,
                new MoveTaskRequest(REVIEW_STATE_ID)))
                .isInstanceOf(ProjectNotFoundException.class);
        verifyNoInteractions(workflowStateRepository);
        verify(taskRepository, never()).nextPosition(any(), any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void reorderTaskMovesATaskDownAndReindexesTheColumn() {
        Task first = task(TASK_ID, 1, BACKLOG_STATE_ID, 0, CREATED_AT);
        Task second = task(TASK_ID_2, 2, BACKLOG_STATE_ID, 1, CREATED_AT);
        Task third = task(TASK_ID_3, 3, BACKLOG_STATE_ID, 2, CREATED_AT);
        stubReorder(first, first, second, third);

        Instant before = Instant.now();
        TaskResponse response = taskService.reorderTask(PROJECT_ID, TASK_ID,
                new ReorderTaskRequest(2));
        Instant after = Instant.now();

        assertThat(response.id()).isEqualTo(TASK_ID);
        assertThat(response.position()).isEqualTo(2);
        assertThat(response.stateName()).isEqualTo("Backlog");
        assertThat(second.getPosition()).isEqualTo(0);
        assertThat(third.getPosition()).isEqualTo(1);
        assertThat(first.getPosition()).isEqualTo(2);
        assertThat(first.getUpdatedAt()).isBetween(before, after);
        assertThat(second.getUpdatedAt()).isBetween(before, after);
        assertThat(third.getUpdatedAt()).isBetween(before, after);
        verify(taskRepository).saveAll(List.of(second, third, first));
        verify(projectRepository).findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID);
        verify(projectRepository, never()).findById(any());
    }

    @Test
    void reorderTaskMovesATaskUpAndLeavesUnchangedTasksUntouched() {
        Task first = task(TASK_ID, 1, BACKLOG_STATE_ID, 0, CREATED_AT);
        Task second = task(TASK_ID_2, 2, BACKLOG_STATE_ID, 1, CREATED_AT);
        Task third = task(TASK_ID_3, 3, BACKLOG_STATE_ID, 2, CREATED_AT);
        stubReorder(second, first, second, third);

        Instant before = Instant.now();
        TaskResponse response = taskService.reorderTask(PROJECT_ID, TASK_ID_2,
                new ReorderTaskRequest(0));
        Instant after = Instant.now();

        assertThat(response.id()).isEqualTo(TASK_ID_2);
        assertThat(response.position()).isZero();
        assertThat(second.getPosition()).isZero();
        assertThat(first.getPosition()).isEqualTo(1);
        assertThat(third.getPosition()).isEqualTo(2);
        assertThat(second.getUpdatedAt()).isBetween(before, after);
        assertThat(first.getUpdatedAt()).isBetween(before, after);
        assertThat(third.getUpdatedAt()).isEqualTo(CREATED_AT);
        verify(taskRepository).saveAll(List.of(second, first));
    }

    @Test
    void reorderTaskNormalizesGapsToADenseOrdering() {
        Task first = task(TASK_ID, 1, BACKLOG_STATE_ID, 0, CREATED_AT);
        Task second = task(TASK_ID_2, 2, BACKLOG_STATE_ID, 3, CREATED_AT);
        Task third = task(TASK_ID_3, 3, BACKLOG_STATE_ID, 7, CREATED_AT);
        stubReorder(first, first, second, third);

        taskService.reorderTask(PROJECT_ID, TASK_ID, new ReorderTaskRequest(2));

        assertThat(second.getPosition()).isZero();
        assertThat(third.getPosition()).isEqualTo(1);
        assertThat(first.getPosition()).isEqualTo(2);
        verify(taskRepository).saveAll(List.of(second, third, first));
    }

    @Test
    void reorderTaskToItsCurrentIndexIsANoOp() {
        Task first = task(TASK_ID, 1, BACKLOG_STATE_ID, 0, CREATED_AT);
        Task second = task(TASK_ID_2, 2, BACKLOG_STATE_ID, 1, CREATED_AT);
        stubReorder(first, first, second);

        TaskResponse response = taskService.reorderTask(PROJECT_ID, TASK_ID,
                new ReorderTaskRequest(0));

        assertThat(response.id()).isEqualTo(TASK_ID);
        assertThat(response.position()).isZero();
        assertThat(response.stateName()).isEqualTo("Backlog");
        assertThat(response.updatedAt()).isEqualTo(CREATED_AT);
        assertThat(first.getUpdatedAt()).isEqualTo(CREATED_AT);
        assertThat(second.getUpdatedAt()).isEqualTo(CREATED_AT);
        verify(taskRepository, never()).saveAll(any());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void reorderTaskRejectsNullNegativeAndOutOfRangePositions() {
        Task first = task(TASK_ID, 1, BACKLOG_STATE_ID, 0, CREATED_AT);
        Task second = task(TASK_ID_2, 2, BACKLOG_STATE_ID, 1, CREATED_AT);
        stubReorder(first, first, second);

        assertThatThrownBy(() -> taskService.reorderTask(PROJECT_ID, TASK_ID,
                new ReorderTaskRequest(null)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("position");
        assertThatThrownBy(() -> taskService.reorderTask(PROJECT_ID, TASK_ID,
                new ReorderTaskRequest(-1)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("position");
        assertThatThrownBy(() -> taskService.reorderTask(PROJECT_ID, TASK_ID,
                new ReorderTaskRequest(2)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("position");
        assertThat(first.getPosition()).isZero();
        assertThat(second.getPosition()).isEqualTo(1);
        verify(taskRepository, never()).saveAll(any());
    }

    @Test
    void reorderTaskThrowsWhenTheTaskIsMissingOrBelongsToAnotherProject() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.reorderTask(PROJECT_ID, TASK_ID,
                new ReorderTaskRequest(0)))
                .isInstanceOf(TaskNotFoundException.class);
        verify(projectRepository).findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID);
        verifyNoInteractions(workflowStateRepository);
        verify(taskRepository, never()).saveAll(any());
    }

    @Test
    void reorderTaskThrowsWhenTheProjectIsMissing() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.reorderTask(PROJECT_ID, TASK_ID,
                new ReorderTaskRequest(0)))
                .isInstanceOf(ProjectNotFoundException.class);
        verifyNoInteractions(workflowStateRepository);
        verify(taskRepository, never()).saveAll(any());
    }

    @Test
    void getBoardReturnsOrderedColumnsWithTheirTasks() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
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
        when(projectRepository.findAccessibleByUser(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getBoard(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
        verifyNoInteractions(taskRepository, workflowStateRepository);
    }

    @Test
    void projectOperationsResolveTheProjectThroughTheCurrentOwner() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getBoard(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
        verify(projectRepository).findAccessibleByUser(PROJECT_ID, REPORTER_ID);
        verify(projectRepository, never()).findById(any());
        verifyNoInteractions(taskRepository, workflowStateRepository);
    }

    @Test
    void regularUserCannotModifyDeleteMoveOrReorderAnotherUsersTicket() {
        Task task = taskReportedBy(OWNER_ID, TASK_ID, 1, BACKLOG_STATE_ID, 0, CREATED_AT);
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(projectRepository.findAccessibleByUser(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));

        assertThatThrownBy(() -> taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("Hijacked", null, Priority.HIGH)))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("tickets you created");
        assertThatThrownBy(() -> taskService.deleteTask(PROJECT_ID, TASK_ID))
                .isInstanceOf(ForbiddenOperationException.class);
        verify(taskRepository, never()).save(any());
        verify(taskRepository, never()).delete(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void regularUserCannotModifyMoveOrReorderAnotherUsersTicket() {
        Task task = taskReportedBy(OWNER_ID, TASK_ID, 1, BACKLOG_STATE_ID, 0, CREATED_AT);
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));

        assertThatThrownBy(() -> taskService.moveTask(PROJECT_ID, TASK_ID,
                new MoveTaskRequest(REVIEW_STATE_ID)))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> taskService.reorderTask(PROJECT_ID, TASK_ID,
                new ReorderTaskRequest(0)))
                .isInstanceOf(ForbiddenOperationException.class);
        verify(taskRepository, never()).save(any());
        verify(taskRepository, never()).saveAll(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void projectManagerAndAdminCanModifyAnotherUsersTicketInAnAccessibleProject() {
        Task task = taskReportedBy(OWNER_ID, TASK_ID, 1, REVIEW_STATE_ID, 0, CREATED_AT);
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID))
                .thenReturn(Optional.of(project()));
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, REVIEW_STATE_ID))
                .thenReturn(Optional.of(review()));
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.PROJECT_MANAGER);

        TaskResponse response = taskService.updateTask(PROJECT_ID, TASK_ID,
                new TaskRequest("Managed", null, Priority.HIGH));

        assertThat(response.title()).isEqualTo("Managed");
        assertThat(response.reporterId()).isEqualTo(OWNER_ID);
        assertThat(task.getReporterId()).isEqualTo(OWNER_ID);
    }

    @Test
    void adminResolvesAndLocksAnyProjectById() {
        Task task = taskReportedBy(OWNER_ID, TASK_ID, 1, BACKLOG_STATE_ID, 0, CREATED_AT);
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.ADMIN);
        when(projectRepository.findByIdForUpdate(PROJECT_ID)).thenReturn(Optional.of(project()));
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, BACKLOG_STATE_ID))
                .thenReturn(Optional.of(backlog()));

        taskService.moveTask(PROJECT_ID, TASK_ID, new MoveTaskRequest(BACKLOG_STATE_ID));

        verify(projectRepository).findByIdForUpdate(PROJECT_ID);
        verify(projectRepository, never()).findAccessibleByUserForUpdate(any(), any());
    }

    private Project project() {
        Project project = new Project(OWNER_ID, "KAN", "Board", null);
        return TestEntities.withAudit(project, PROJECT_ID, CREATED_AT, CREATED_AT);
    }

    private void stubReorder(Task requested, Task... column) {
        when(taskRepository.findByProjectIdAndId(PROJECT_ID, requested.getId()))
                .thenReturn(Optional.of(requested));
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, REPORTER_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdAndId(PROJECT_ID, BACKLOG_STATE_ID))
                .thenReturn(Optional.of(backlog()));
        when(taskRepository.findAllForProjectState(PROJECT_ID, BACKLOG_STATE_ID))
                .thenReturn(List.of(column));
    }

    private Task task(UUID id, long ticketNumber, UUID stateId, int position, Instant updatedAt) {
        return taskReportedBy(REPORTER_ID, id, ticketNumber, stateId, position, updatedAt);
    }

    private User user(UUID id, String username, UserRole role, boolean enabled) {
        return TestEntities.withId(new User(username, username + "@example.test", "hash", role, enabled), id);
    }

    private Task taskReportedBy(UUID reporterId, UUID id, long ticketNumber, UUID stateId, int position,
                                Instant updatedAt) {
        Task task = Task.builder()
                .projectId(PROJECT_ID)
                .ticketNumber(ticketNumber)
                .title("Task")
                .stateId(stateId)
                .priority(Priority.MEDIUM)
                .position(position)
                .reporterId(reporterId)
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
