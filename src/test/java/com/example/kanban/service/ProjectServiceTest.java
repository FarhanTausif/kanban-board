package com.example.kanban.service;

import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.ProjectResponse;
import com.example.kanban.dto.ProjectSummaryResponse;
import com.example.kanban.dto.WorkflowStateRequest;
import com.example.kanban.dto.WorkflowStateResponse;
import com.example.kanban.exception.ForbiddenOperationException;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.ProjectPrefixAlreadyUsedException;
import com.example.kanban.exception.WorkflowStateInUseException;
import com.example.kanban.exception.WorkflowStateNotFoundException;
import com.example.kanban.model.Project;
import com.example.kanban.model.UserRole;
import com.example.kanban.model.WorkflowState;
import com.example.kanban.repository.ProjectMemberRepository;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.TaskRepository;
import com.example.kanban.repository.WorkflowStateRepository;
import com.example.kanban.support.TestEntities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PROJECT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID OTHER_PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID BACKLOG_STATE_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID REVIEW_STATE_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final Instant NOW = Instant.parse("2026-02-01T09:00:00Z");

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private WorkflowStateRepository workflowStateRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    private ProjectService projectService;

    @BeforeEach
    void setUp() {
        projectService = new ProjectService(projectRepository, taskRepository, workflowStateRepository,
                projectMemberRepository, currentUserProvider);
        lenient().when(projectRepository.saveAndFlush(any(Project.class)))
                .thenAnswer(invocation -> TestEntities.withId(invocation.getArgument(0), PROJECT_ID));
        lenient().when(currentUserProvider.currentUserId()).thenReturn(OWNER_ID);
        lenient().when(currentUserProvider.currentUserRole()).thenReturn(UserRole.PROJECT_MANAGER);
        lenient().when(workflowStateRepository.saveAllAndFlush(anyList())).thenAnswer(invocation -> {
            List<WorkflowState> states = invocation.getArgument(0);
            for (WorkflowState state : states) {
                if (state.getId() == null) {
                    TestEntities.withId(state, UUID.randomUUID());
                }
            }
            return states;
        });
    }

    @Test
    void createProjectResolvesOwnerFromProviderAndNormalizesPrefixAndName() {
        when(currentUserProvider.currentUserId()).thenReturn(OWNER_ID);

        Instant before = Instant.now();
        CreatedResponse response = projectService.createProject(
                new ProjectRequest("  Board  ", "Description", "  kan  "));
        Instant after = Instant.now();

        ArgumentCaptor<Project> saved = ArgumentCaptor.forClass(Project.class);
        verify(projectRepository).saveAndFlush(saved.capture());
        Project project = saved.getValue();
        assertThat(response.id()).isEqualTo(PROJECT_ID);
        assertThat(project.getId()).isEqualTo(response.id());
        assertThat(project.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(project.getProjectPrefix()).isEqualTo("KAN");
        assertThat(project.getTicketCounter()).isZero();
        assertThat(project.getName()).isEqualTo("Board");
        assertThat(project.getDescription()).isEqualTo("Description");
        assertThat(project.getCreatedAt()).isBetween(before, after);
        assertThat(project.getUpdatedAt()).isEqualTo(project.getCreatedAt());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<WorkflowState>> states = ArgumentCaptor.forClass(List.class);
        verify(workflowStateRepository).saveAll(states.capture());
        assertThat(states.getValue()).extracting(WorkflowState::getProjectId)
                .containsOnly(PROJECT_ID);
        assertThat(states.getValue()).extracting(WorkflowState::getName)
                .containsExactly("Backlog", "To Do", "In Progress", "Review", "Verification", "Blocked", "Done");
        assertThat(states.getValue()).extracting(WorkflowState::getPosition)
                .containsExactly(0, 1, 2, 3, 4, 5, 6);
    }

    @Test
    void createProjectUsesExplicitTrimmedStatesInRequestOrder() {
        when(currentUserProvider.currentUserId()).thenReturn(OWNER_ID);

        projectService.createProject(new ProjectRequest("Board", null, "KAN", List.of(
                new WorkflowStateRequest(null, "  Triage  "),
                new WorkflowStateRequest(null, "Doing"),
                new WorkflowStateRequest(null, "Done"))));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<WorkflowState>> states = ArgumentCaptor.forClass(List.class);
        verify(workflowStateRepository).saveAll(states.capture());
        assertThat(states.getValue()).extracting(WorkflowState::getProjectId).containsOnly(PROJECT_ID);
        assertThat(states.getValue()).extracting(WorkflowState::getName)
                .containsExactly("Triage", "Doing", "Done");
        assertThat(states.getValue()).extracting(WorkflowState::getPosition).containsExactly(0, 1, 2);
    }

    @Test
    void createProjectRejectsBlankName() {
        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest("   ", null, "KAN")))
                .isInstanceOf(InvalidRequestException.class)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("name");
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void createProjectRejectsATooLongName() {
        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest(
                "a".repeat(Project.MAX_NAME_LENGTH + 1), null, "KAN")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at most " + Project.MAX_NAME_LENGTH)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("name");
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void createProjectRejectsATooLongDescription() {
        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest(
                "Board", "a".repeat(Project.MAX_DESCRIPTION_LENGTH + 1), "KAN")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at most " + Project.MAX_DESCRIPTION_LENGTH)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("description");
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void createProjectAcceptsADescriptionAtTheLimit() {
        String description = "a".repeat(Project.MAX_DESCRIPTION_LENGTH);

        projectService.createProject(new ProjectRequest("Board", description, "KAN"));

        ArgumentCaptor<Project> saved = ArgumentCaptor.forClass(Project.class);
        verify(projectRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getDescription()).isEqualTo(description);
    }

    @Test
    void createProjectRejectsTooManyWorkflowStates() {
        List<WorkflowStateRequest> states = java.util.stream.IntStream
                .rangeClosed(1, WorkflowState.MAX_STATES_PER_PROJECT + 1)
                .mapToObj(index -> new WorkflowStateRequest(null, "State " + index))
                .toList();

        assertThatThrownBy(() -> projectService.createProject(
                new ProjectRequest("Board", null, "KAN", states)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at most " + WorkflowState.MAX_STATES_PER_PROJECT)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("workflowStates");
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void createProjectRejectsAnInvalidPrefix() {
        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest("Board", null, "1")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("projectPrefix");
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void createProjectRejectsAnAlreadyUsedPrefix() {
        when(projectRepository.existsByProjectPrefix("KAN")).thenReturn(true);

        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest("Board", null, "kan")))
                .isInstanceOf(ProjectPrefixAlreadyUsedException.class);
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void createProjectTranslatesAConcurrentPrefixConstraintViolation() {
        DataIntegrityViolationException violation = new DataIntegrityViolationException(
                "could not execute statement",
                new SQLException("duplicate key value violates unique constraint \"uq_projects_project_prefix\""));
        when(projectRepository.saveAndFlush(any(Project.class))).thenThrow(violation);

        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest("Board", null, "KAN")))
                .isInstanceOf(ProjectPrefixAlreadyUsedException.class)
                .hasMessageContaining("KAN")
                .hasCauseInstanceOf(DataIntegrityViolationException.class);
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void createProjectRethrowsUnrelatedIntegrityViolations() {
        DataIntegrityViolationException violation = new DataIntegrityViolationException(
                "could not execute statement",
                new SQLException("insert or update on table \"projects\" violates foreign key constraint "
                        + "\"projects_owner_id_fkey\""));
        when(projectRepository.saveAndFlush(any(Project.class))).thenThrow(violation);

        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest("Board", null, "KAN")))
                .isSameAs(violation);
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void createProjectRejectsAnEmptyExplicitStateList() {
        assertThatThrownBy(() -> projectService.createProject(
                new ProjectRequest("Board", null, "KAN", List.of())))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at least one workflow state")
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("workflowStates");
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void createProjectRejectsCaseInsensitiveDuplicateStateNames() {
        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest("Board", null, "KAN",
                List.of(new WorkflowStateRequest(null, "Done"), new WorkflowStateRequest(null, " done ")))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("unique");
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void createProjectRejectsBlankAndTooLongStateNames() {
        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest("Board", null, "KAN",
                List.of(new WorkflowStateRequest(null, "   ")))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("must not be blank");
        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest("Board", null, "KAN",
                List.of(new WorkflowStateRequest(null, "a".repeat(WorkflowState.MAX_NAME_LENGTH + 1))))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at most " + WorkflowState.MAX_NAME_LENGTH);
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void createProjectRejectsStateIdsBecauseEveryNewStateIsCreated() {
        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest("Board", null, "KAN",
                List.of(new WorkflowStateRequest(BACKLOG_STATE_ID, "Triage")))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("must not have an id");
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void getProjectMapsEntityAndOrderedWorkflowStatesToResponse() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(state(BACKLOG_STATE_ID, "Backlog", 0), state(REVIEW_STATE_ID, "Review", 1)));

        ProjectResponse response = projectService.getProject(PROJECT_ID);

        assertThat(response.id()).isEqualTo(PROJECT_ID);
        assertThat(response.projectPrefix()).isEqualTo("BOARD");
        assertThat(response.name()).isEqualTo("Board");
        assertThat(response.description()).isEqualTo("Description");
        assertThat(response.createdAt()).isEqualTo(NOW.minusSeconds(60));
        assertThat(response.updatedAt()).isEqualTo(NOW);
        assertThat(response.workflowStates()).containsExactly(
                new WorkflowStateResponse(BACKLOG_STATE_ID, "Backlog", 0),
                new WorkflowStateResponse(REVIEW_STATE_ID, "Review", 1));
    }

    @Test
    void getProjectThrowsWhenMissing() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.getProject(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void updateProjectChangesMutableFieldsAndKeepsStatesWhenListIsOmitted() {
        Project project = project();
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(state(BACKLOG_STATE_ID, "Backlog", 0)));

        Instant before = Instant.now();
        ProjectResponse response = projectService.updateProject(PROJECT_ID,
                new ProjectRequest("  Renamed  ", "New description", null));
        Instant after = Instant.now();

        assertThat(response.name()).isEqualTo("Renamed");
        assertThat(response.description()).isEqualTo("New description");
        assertThat(response.projectPrefix()).isEqualTo("BOARD");
        assertThat(response.createdAt()).isEqualTo(NOW.minusSeconds(60));
        assertThat(response.updatedAt()).isBetween(before, after);
        assertThat(response.workflowStates()).containsExactly(
                new WorkflowStateResponse(BACKLOG_STATE_ID, "Backlog", 0));
        verify(projectRepository).save(project);
        verify(workflowStateRepository, never()).deleteAll(any());
        verify(workflowStateRepository, never()).saveAllAndFlush(anyList());
    }

    @Test
    void updateProjectRenamesReordersAddsAndRemovesEmptyStates() {
        Project project = project();
        WorkflowState backlog = state(BACKLOG_STATE_ID, "Backlog", 0);
        WorkflowState review = state(REVIEW_STATE_ID, "Review", 1);
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog, review));
        when(taskRepository.existsByProjectIdAndStateId(PROJECT_ID, BACKLOG_STATE_ID)).thenReturn(false);

        ProjectResponse response = projectService.updateProject(PROJECT_ID,
                new ProjectRequest("Board", "Description", null, List.of(
                        new WorkflowStateRequest(REVIEW_STATE_ID, "  Code Review  "),
                        new WorkflowStateRequest(null, "Done"))));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<WorkflowState>> saved = ArgumentCaptor.forClass(List.class);
        verify(workflowStateRepository).saveAllAndFlush(saved.capture());
        assertThat(saved.getValue()).hasSize(2);
        assertThat(saved.getValue().get(0).getId()).isEqualTo(REVIEW_STATE_ID);
        assertThat(saved.getValue().get(0).getName()).isEqualTo("Code Review");
        assertThat(saved.getValue().get(0).getPosition()).isZero();
        assertThat(saved.getValue().get(1).getId()).isNotNull();
        assertThat(saved.getValue().get(1).getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(saved.getValue().get(1).getName()).isEqualTo("Done");
        assertThat(saved.getValue().get(1).getPosition()).isEqualTo(1);
        verify(workflowStateRepository).deleteAll(List.of(backlog));
        verify(taskRepository).existsByProjectIdAndStateId(PROJECT_ID, BACKLOG_STATE_ID);
        verify(projectRepository).save(project);

        assertThat(response.name()).isEqualTo("Board");
        assertThat(response.workflowStates()).hasSize(2);
        assertThat(response.workflowStates().get(0))
                .isEqualTo(new WorkflowStateResponse(REVIEW_STATE_ID, "Code Review", 0));
        assertThat(response.workflowStates().get(1).id()).isNotNull();
        assertThat(response.workflowStates().get(1).name()).isEqualTo("Done");
        assertThat(response.workflowStates().get(1).position()).isEqualTo(1);
    }

    @Test
    void updateProjectStagesRenamesThroughTemporaryNamesBeforeFinalFlush() {
        Project project = project();
        WorkflowState backlog = state(BACKLOG_STATE_ID, "Backlog", 0);
        WorkflowState review = state(REVIEW_STATE_ID, "Review", 1);
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog, review));
        doAnswer(invocation -> {
            assertThat(backlog.getName()).startsWith("__renaming_");
            assertThat(review.getName()).startsWith("__renaming_");
            assertThat(backlog.getName()).isNotEqualTo(review.getName());
            return null;
        }).when(workflowStateRepository).flush();

        projectService.updateProject(PROJECT_ID,
                new ProjectRequest("Board", null, null, List.of(
                        new WorkflowStateRequest(REVIEW_STATE_ID, "Backlog"),
                        new WorkflowStateRequest(BACKLOG_STATE_ID, "Review"))));

        assertThat(review.getName()).isEqualTo("Backlog");
        assertThat(review.getPosition()).isZero();
        assertThat(backlog.getName()).isEqualTo("Review");
        assertThat(backlog.getPosition()).isEqualTo(1);
        verify(workflowStateRepository).flush();
        verify(workflowStateRepository).saveAllAndFlush(List.of(review, backlog));
    }

    @Test
    void updateProjectRejectsRemovingAStateThatStillContainsTasks() {
        Project project = project();
        WorkflowState backlog = state(BACKLOG_STATE_ID, "Backlog", 0);
        WorkflowState review = state(REVIEW_STATE_ID, "Review", 1);
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog, review));
        when(taskRepository.existsByProjectIdAndStateId(PROJECT_ID, BACKLOG_STATE_ID)).thenReturn(true);

        assertThatThrownBy(() -> projectService.updateProject(PROJECT_ID,
                new ProjectRequest("Changed", null, null, List.of(
                        new WorkflowStateRequest(REVIEW_STATE_ID, "Review")))))
                .isInstanceOf(WorkflowStateInUseException.class)
                .hasMessageContaining(BACKLOG_STATE_ID.toString())
                .hasMessageContaining(PROJECT_ID.toString());
        assertThat(project.getName()).isEqualTo("Board");
        verify(projectRepository, never()).save(any());
        verify(workflowStateRepository, never()).deleteAll(any());
        verify(workflowStateRepository, never()).saveAllAndFlush(anyList());
    }

    @Test
    void updateProjectReportsAStateFromAnotherProjectAsMissing() {
        UUID foreignStateId = UUID.randomUUID();
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(state(BACKLOG_STATE_ID, "Backlog", 0)));

        assertThatThrownBy(() -> projectService.updateProject(PROJECT_ID,
                new ProjectRequest("Board", null, null, List.of(
                        new WorkflowStateRequest(foreignStateId, "Foreign")))))
                .isInstanceOf(WorkflowStateNotFoundException.class)
                .hasMessageContaining(foreignStateId.toString())
                .hasMessageContaining(PROJECT_ID.toString());
        verify(taskRepository, never()).existsByProjectIdAndStateId(any(), any());
        verify(projectRepository, never()).save(any());
    }

    @Test
    void updateProjectRejectsEmptyStateList() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project()));

        assertThatThrownBy(() -> projectService.updateProject(PROJECT_ID,
                new ProjectRequest("Board", null, null, List.of())))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at least one workflow state");
        verifyNoInteractions(workflowStateRepository, taskRepository);
        verify(projectRepository, never()).save(any());
    }

    @Test
    void updateProjectRejectsDuplicateStateIdsAndDuplicateNames() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(state(BACKLOG_STATE_ID, "Backlog", 0),
                        state(REVIEW_STATE_ID, "Review", 1)));

        assertThatThrownBy(() -> projectService.updateProject(PROJECT_ID,
                new ProjectRequest("Board", null, null, List.of(
                        new WorkflowStateRequest(REVIEW_STATE_ID, "First"),
                        new WorkflowStateRequest(REVIEW_STATE_ID, "Second")))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("ids must be unique");
        assertThatThrownBy(() -> projectService.updateProject(PROJECT_ID,
                new ProjectRequest("Board", null, null, List.of(
                        new WorkflowStateRequest(null, "Done"),
                        new WorkflowStateRequest(null, " done ")))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("unique");
        verifyNoInteractions(taskRepository);
        verify(projectRepository, never()).save(any());
    }

    @Test
    void updateProjectRejectsATooLongName() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project()));

        assertThatThrownBy(() -> projectService.updateProject(PROJECT_ID,
                new ProjectRequest("a".repeat(Project.MAX_NAME_LENGTH + 1), null, null)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at most " + Project.MAX_NAME_LENGTH)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("name");
        verify(projectRepository, never()).save(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void updateProjectRejectsATooLongDescription() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project()));

        assertThatThrownBy(() -> projectService.updateProject(PROJECT_ID,
                new ProjectRequest("Board", "a".repeat(Project.MAX_DESCRIPTION_LENGTH + 1), null)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at most " + Project.MAX_DESCRIPTION_LENGTH)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("description");
        verify(projectRepository, never()).save(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void updateProjectRejectsBlankAndTooLongStateNames() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project()));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(state(BACKLOG_STATE_ID, "Backlog", 0)));

        assertThatThrownBy(() -> projectService.updateProject(PROJECT_ID,
                new ProjectRequest("Board", null, null, List.of(
                        new WorkflowStateRequest(null, "   ")))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("must not be blank");
        assertThatThrownBy(() -> projectService.updateProject(PROJECT_ID,
                new ProjectRequest("Board", null, null, List.of(
                        new WorkflowStateRequest(null, "a".repeat(WorkflowState.MAX_NAME_LENGTH + 1))))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at most " + WorkflowState.MAX_NAME_LENGTH);
        verifyNoInteractions(taskRepository);
        verify(projectRepository, never()).save(any());
    }

    @Test
    void updateProjectThrowsWhenMissing() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.updateProject(PROJECT_ID,
                new ProjectRequest("Board", null, null)))
                .isInstanceOf(ProjectNotFoundException.class);
    }

    @Test
    void deleteProjectDeletesTasksThenStatesBeforeTheProject() {
        Project project = project();
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project));

        projectService.deleteProject(PROJECT_ID);

        InOrder order = inOrder(taskRepository, workflowStateRepository, projectMemberRepository,
                projectRepository);
        order.verify(taskRepository).deleteByProjectId(PROJECT_ID);
        order.verify(workflowStateRepository).deleteByProjectId(PROJECT_ID);
        order.verify(projectMemberRepository).deleteByProjectId(PROJECT_ID);
        order.verify(projectRepository).delete(project);
    }

    @Test
    void deleteProjectThrowsWhenMissingAndDeletesNothing() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.deleteProject(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
        verifyNoInteractions(taskRepository, workflowStateRepository, projectMemberRepository);
    }

    @Test
    void getProjectResolvesAnAccessibleProjectForTheCurrentUser() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.getProject(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
        verify(projectRepository).findAccessibleByUser(PROJECT_ID, OWNER_ID);
        verify(projectRepository, never()).findById(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void regularUserCannotCreateUpdateOrDeleteProjects() {
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.USER);

        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest("Board", null, "KAN")))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("create projects");
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(workflowStateRepository);

        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project()));
        assertThatThrownBy(() -> projectService.updateProject(PROJECT_ID,
                new ProjectRequest("Renamed", null, null)))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("modify or delete projects");
        assertThatThrownBy(() -> projectService.deleteProject(PROJECT_ID))
                .isInstanceOf(ForbiddenOperationException.class);
        verify(projectRepository, never()).save(any());
        verify(projectRepository, never()).delete(any());
        verifyNoInteractions(taskRepository, workflowStateRepository, projectMemberRepository);
    }

    @Test
    void projectManagerCannotUpdateOrDeleteAnInaccessibleProject() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.updateProject(PROJECT_ID,
                new ProjectRequest("Renamed", null, null)))
                .isInstanceOf(ProjectNotFoundException.class);
        assertThatThrownBy(() -> projectService.deleteProject(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
        verify(projectRepository, never()).save(any());
        verify(projectRepository, never()).delete(any());
        verifyNoInteractions(taskRepository, workflowStateRepository, projectMemberRepository);
    }

    @Test
    void adminListsAndManagesEveryProjectGlobally() {
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.ADMIN);
        Project project = project();
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project));
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(state(BACKLOG_STATE_ID, "Backlog", 0)));

        assertThat(projectService.getProject(PROJECT_ID).name()).isEqualTo("Board");

        projectService.deleteProject(PROJECT_ID);

        verify(projectRepository, times(2)).findById(PROJECT_ID);
        verify(projectRepository).delete(project);
        verify(projectRepository, never()).findAccessibleByUser(any(), any());
    }

    @Test
    void adminListMergesTaskCountsForAllProjects() {
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.ADMIN);
        Project first = project(PROJECT_ID, "Alpha");
        Project second = project(OTHER_PROJECT_ID, "Beta");
        when(projectRepository.findAllOrderedByName()).thenReturn(List.of(first, second));
        when(taskRepository.countByProjectIds(List.of(PROJECT_ID, OTHER_PROJECT_ID)))
                .thenReturn(List.of());

        List<ProjectSummaryResponse> summaries = projectService.listProjects();

        assertThat(summaries).extracting(ProjectSummaryResponse::name).containsExactly("Alpha", "Beta");
        verify(projectRepository, never()).findAccessibleOrderedByUser(any());
    }

    @Test
    void listProjectsMergesTaskCountsAndKeepsRepositoryOrder() {
        Project first = project(PROJECT_ID, "Alpha");
        Project second = project(OTHER_PROJECT_ID, "Beta");
        when(projectRepository.findAccessibleOrderedByUser(OWNER_ID)).thenReturn(List.of(first, second));
        TaskRepository.ProjectTaskCount count = mock(TaskRepository.ProjectTaskCount.class);
        when(count.getProjectId()).thenReturn(PROJECT_ID);
        when(count.getTotal()).thenReturn(3L);
        when(taskRepository.countByProjectIds(List.of(PROJECT_ID, OTHER_PROJECT_ID)))
                .thenReturn(List.of(count));

        List<ProjectSummaryResponse> summaries = projectService.listProjects();

        assertThat(summaries).extracting(ProjectSummaryResponse::name).containsExactly("Alpha", "Beta");
        assertThat(summaries).extracting(ProjectSummaryResponse::projectPrefix).containsExactly("ALPHA", "BETA");
        assertThat(summaries).extracting(ProjectSummaryResponse::taskCount).containsExactly(3L, 0L);
    }

    private Project project() {
        return project(PROJECT_ID, "Board");
    }

    private Project project(UUID id, String name) {
        Project project = new Project(OWNER_ID, name.toUpperCase(), name, "Description");
        return TestEntities.withAudit(project, id, NOW.minusSeconds(60), NOW);
    }

    private WorkflowState state(UUID id, String name, int position) {
        return TestEntities.withId(new WorkflowState(PROJECT_ID, name, position), id);
    }
}
