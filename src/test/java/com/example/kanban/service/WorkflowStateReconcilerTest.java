package com.example.kanban.service;

import com.example.kanban.dto.WorkflowStateRequest;
import com.example.kanban.dto.WorkflowStateResponse;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.WorkflowStateInUseException;
import com.example.kanban.exception.WorkflowStateNotFoundException;
import com.example.kanban.model.WorkflowState;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowStateReconcilerTest {

    private static final UUID PROJECT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID BACKLOG_STATE_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID REVIEW_STATE_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final Instant OLD = Instant.parse("2026-02-01T08:00:00Z");

    @Mock
    private WorkflowStateRepository workflowStateRepository;

    @Mock
    private TaskRepository taskRepository;

    private WorkflowStateReconciler reconciler;

    @BeforeEach
    void setUp() {
        reconciler = new WorkflowStateReconciler(workflowStateRepository, taskRepository);
    }

    @Test
    void namesForCreateDefaultsToTheSevenStatesWhenOmitted() {
        assertThat(reconciler.namesForCreate(null))
                .containsExactly("Backlog", "To Do", "In Progress", "Review", "Verification", "Blocked", "Done");
        verifyNoInteractions(workflowStateRepository, taskRepository);
    }

    @Test
    void namesForCreateTrimsAndValidatesRequestedNames() {
        assertThat(reconciler.namesForCreate(List.of(
                new WorkflowStateRequest(null, "  Backlog  "),
                new WorkflowStateRequest(null, "Done"))))
                .containsExactly("Backlog", "Done");

        assertThatThrownBy(() -> reconciler.namesForCreate(List.of()))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at least one workflow state");
        assertThatThrownBy(() -> reconciler.namesForCreate(List.of(new WorkflowStateRequest(BACKLOG_STATE_ID,
                "Triage"))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("must not have an id");
        assertThatThrownBy(() -> reconciler.namesForCreate(List.of(
                new WorkflowStateRequest(null, "Done"),
                new WorkflowStateRequest(null, " done "))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("unique");
        assertThatThrownBy(() -> reconciler.namesForCreate(List.of(
                new WorkflowStateRequest(null, "a".repeat(WorkflowState.MAX_NAME_LENGTH + 1)))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at most " + WorkflowState.MAX_NAME_LENGTH);
        verifyNoInteractions(workflowStateRepository, taskRepository);
    }

    @Test
    void rejectsMoreThanTheMaximumNumberOfWorkflowStates() {
        List<WorkflowStateRequest> tooMany = java.util.stream.IntStream
                .rangeClosed(1, WorkflowState.MAX_STATES_PER_PROJECT + 1)
                .mapToObj(index -> new WorkflowStateRequest(null, "State " + index))
                .toList();

        assertThatThrownBy(() -> reconciler.namesForCreate(tooMany))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at most " + WorkflowState.MAX_STATES_PER_PROJECT)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("workflowStates");
        assertThatThrownBy(() -> reconciler.planUpdate(PROJECT_ID, tooMany))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at most " + WorkflowState.MAX_STATES_PER_PROJECT)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("workflowStates");
        verifyNoInteractions(workflowStateRepository, taskRepository);
    }

    @Test
    void planUpdateValidatesTheWholeListBeforeAnyMutation() {
        WorkflowState backlog = state(BACKLOG_STATE_ID, "Backlog", 0);
        WorkflowState review = state(REVIEW_STATE_ID, "Review", 1);
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog, review));

        assertThatThrownBy(() -> reconciler.planUpdate(PROJECT_ID, List.of()))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("at least one workflow state");
        assertThatThrownBy(() -> reconciler.planUpdate(PROJECT_ID, List.of(
                new WorkflowStateRequest(REVIEW_STATE_ID, "First"),
                new WorkflowStateRequest(REVIEW_STATE_ID, "Second"))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("ids must be unique");
        assertThatThrownBy(() -> reconciler.planUpdate(PROJECT_ID, List.of(
                new WorkflowStateRequest(null, "Done"),
                new WorkflowStateRequest(null, " done "))))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("unique");
        UUID foreignStateId = UUID.randomUUID();
        assertThatThrownBy(() -> reconciler.planUpdate(PROJECT_ID, List.of(
                new WorkflowStateRequest(foreignStateId, "Foreign"))))
                .isInstanceOf(WorkflowStateNotFoundException.class)
                .hasMessageContaining(foreignStateId.toString());

        assertThat(backlog.getName()).isEqualTo("Backlog");
        assertThat(review.getName()).isEqualTo("Review");
        verify(workflowStateRepository, never()).deleteAll(anyList());
        verify(workflowStateRepository, never()).flush();
        verify(workflowStateRepository, never()).saveAllAndFlush(anyList());
        verifyNoInteractions(taskRepository);
    }

    @Test
    void planUpdateRejectsRemovingAStateThatStillContainsTasks() {
        WorkflowState backlog = state(BACKLOG_STATE_ID, "Backlog", 0);
        WorkflowState review = state(REVIEW_STATE_ID, "Review", 1);
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog, review));
        when(taskRepository.existsByProjectIdAndStateId(PROJECT_ID, BACKLOG_STATE_ID)).thenReturn(true);

        assertThatThrownBy(() -> reconciler.planUpdate(PROJECT_ID, List.of(
                new WorkflowStateRequest(REVIEW_STATE_ID, "Review"))))
                .isInstanceOf(WorkflowStateInUseException.class)
                .hasMessageContaining(BACKLOG_STATE_ID.toString())
                .hasMessageContaining(PROJECT_ID.toString());
        verify(workflowStateRepository, never()).deleteAll(anyList());
        verify(workflowStateRepository, never()).saveAllAndFlush(anyList());
    }

    @Test
    void applySwapsNamesThroughTemporaryNamesBeforeTheFinalFlush() {
        WorkflowState backlog = state(BACKLOG_STATE_ID, "Backlog", 0);
        WorkflowState review = state(REVIEW_STATE_ID, "Review", 1);
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog, review));
        WorkflowStateReconciler.Plan plan = reconciler.planUpdate(PROJECT_ID, List.of(
                new WorkflowStateRequest(REVIEW_STATE_ID, "Backlog"),
                new WorkflowStateRequest(BACKLOG_STATE_ID, "Review")));
        doAnswer(invocation -> {
            assertThat(backlog.getName()).startsWith("__renaming_");
            assertThat(review.getName()).startsWith("__renaming_");
            assertThat(backlog.getName()).isNotEqualTo(review.getName());
            return null;
        }).when(workflowStateRepository).flush();

        List<WorkflowStateResponse> responses = reconciler.apply(plan);

        assertThat(responses).containsExactly(
                new WorkflowStateResponse(REVIEW_STATE_ID, "Backlog", 0),
                new WorkflowStateResponse(BACKLOG_STATE_ID, "Review", 1));
        assertThat(review.getName()).isEqualTo("Backlog");
        assertThat(review.getPosition()).isZero();
        assertThat(backlog.getName()).isEqualTo("Review");
        assertThat(backlog.getPosition()).isEqualTo(1);
        verify(workflowStateRepository).flush();
        verify(workflowStateRepository).saveAllAndFlush(List.of(review, backlog));
    }

    @Test
    void applyDeletesRemovedStatesAddsNewStatesAndReturnsOrderedResponses() {
        WorkflowState backlog = state(BACKLOG_STATE_ID, "Backlog", 0);
        WorkflowState review = TestEntities.withTimestamps(state(REVIEW_STATE_ID, "Review", 1), OLD, OLD);
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog, review));
        when(taskRepository.existsByProjectIdAndStateId(PROJECT_ID, BACKLOG_STATE_ID)).thenReturn(false);
        when(workflowStateRepository.saveAllAndFlush(anyList())).thenAnswer(invocation -> {
            List<WorkflowState> states = invocation.getArgument(0);
            for (WorkflowState state : states) {
                if (state.getId() == null) {
                    TestEntities.withId(state, UUID.randomUUID());
                }
            }
            return states;
        });
        WorkflowStateReconciler.Plan plan = reconciler.planUpdate(PROJECT_ID, List.of(
                new WorkflowStateRequest(REVIEW_STATE_ID, "Review"),
                new WorkflowStateRequest(null, "Done")));

        List<WorkflowStateResponse> responses = reconciler.apply(plan);

        verify(workflowStateRepository).deleteAll(List.of(backlog));
        verify(workflowStateRepository).flush();
        assertThat(review.getPosition()).isZero();
        assertThat(review.getUpdatedAt()).isAfter(OLD);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<WorkflowState>> saved = ArgumentCaptor.forClass(List.class);
        verify(workflowStateRepository).saveAllAndFlush(saved.capture());
        assertThat(saved.getValue()).hasSize(2);
        WorkflowState added = saved.getValue().get(1);
        assertThat(added.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(added.getName()).isEqualTo("Done");
        assertThat(added.getPosition()).isEqualTo(1);
        assertThat(responses).hasSize(2);
        assertThat(responses.get(0)).isEqualTo(new WorkflowStateResponse(REVIEW_STATE_ID, "Review", 0));
        assertThat(responses.get(1).id()).isEqualTo(added.getId());
        assertThat(responses.get(1).name()).isEqualTo("Done");
        assertThat(responses.get(1).position()).isEqualTo(1);
    }

    @Test
    void applyLeavesUnchangedStatesUntouched() {
        WorkflowState backlog = TestEntities.withTimestamps(state(BACKLOG_STATE_ID, "Backlog", 0), OLD, OLD);
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(backlog));
        WorkflowStateReconciler.Plan plan = reconciler.planUpdate(PROJECT_ID, List.of(
                new WorkflowStateRequest(BACKLOG_STATE_ID, "  Backlog  ")));

        List<WorkflowStateResponse> responses = reconciler.apply(plan);

        assertThat(backlog.getUpdatedAt()).isEqualTo(OLD);
        assertThat(responses).containsExactly(new WorkflowStateResponse(BACKLOG_STATE_ID, "Backlog", 0));
        verify(workflowStateRepository, never()).deleteAll(anyList());
        verify(workflowStateRepository, never()).flush();
        verify(workflowStateRepository).saveAllAndFlush(List.of(backlog));
    }

    @Test
    void listResponsesMapsProjectStatesInRepositoryOrder() {
        when(workflowStateRepository.findByProjectIdOrderByPositionAsc(PROJECT_ID))
                .thenReturn(List.of(state(BACKLOG_STATE_ID, "Backlog", 0), state(REVIEW_STATE_ID, "Review", 1)));

        assertThat(reconciler.listResponses(PROJECT_ID)).containsExactly(
                new WorkflowStateResponse(BACKLOG_STATE_ID, "Backlog", 0),
                new WorkflowStateResponse(REVIEW_STATE_ID, "Review", 1));
    }

    private WorkflowState state(UUID id, String name, int position) {
        return TestEntities.withId(new WorkflowState(PROJECT_ID, name, position), id);
    }
}
