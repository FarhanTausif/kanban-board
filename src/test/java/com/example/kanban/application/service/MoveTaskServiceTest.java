package com.example.kanban.application.service;

import com.example.kanban.application.exception.TaskNotFoundException;
import com.example.kanban.application.port.out.TaskRepository;
import com.example.kanban.application.result.TaskView;
import com.example.kanban.domain.exception.InvalidTaskException;
import com.example.kanban.domain.model.Priority;
import com.example.kanban.domain.model.Task;
import com.example.kanban.domain.model.WorkflowState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MoveTaskServiceTest {

    private static final Instant EARLIER = Instant.parse("2026-11-30T09:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID TASK_ID = UUID.fromString("00000000-0000-0000-0000-0000000000b2");

    @Mock
    private TaskRepository tasks;

    private MoveTaskService service;

    @BeforeEach
    void setUp() {
        service = new MoveTaskService(tasks, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static Task backlogTask() {
        return Task.reconstitute(TASK_ID, PROJECT_ID, "Write tests", null,
                WorkflowState.BACKLOG, Priority.MEDIUM, 1, EARLIER, EARLIER);
    }

    @Test
    void should_append_to_the_target_column_and_advance_updated_at() {
        Task existing = backlogTask();
        when(tasks.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(existing));
        when(tasks.nextPosition(PROJECT_ID, WorkflowState.REVIEW)).thenReturn(7);
        when(tasks.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TaskView view = service.execute(PROJECT_ID, TASK_ID, WorkflowState.REVIEW);

        assertThat(view.state()).isEqualTo(WorkflowState.REVIEW);
        assertThat(view.position()).isEqualTo(7);
        assertThat(view.updatedAt()).isEqualTo(NOW);
        verify(tasks).nextPosition(PROJECT_ID, WorkflowState.REVIEW);
        verify(tasks).save(existing);
    }

    @Test
    void should_do_nothing_when_the_task_already_sits_in_the_target_state() {
        Task existing = backlogTask();
        when(tasks.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(existing));

        TaskView view = service.execute(PROJECT_ID, TASK_ID, WorkflowState.BACKLOG);

        assertThat(view.state()).isEqualTo(WorkflowState.BACKLOG);
        assertThat(view.position()).isEqualTo(1);
        assertThat(view.updatedAt()).isEqualTo(EARLIER);
        verify(tasks, never()).nextPosition(any(), any());
        verify(tasks, never()).save(any());
    }

    @Test
    void should_throw_when_the_task_is_missing_or_belongs_to_another_project() {
        when(tasks.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(PROJECT_ID, TASK_ID, WorkflowState.DONE))
                .isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void should_reject_a_missing_target_state_without_touching_the_repository() {
        assertThatThrownBy(() -> service.execute(PROJECT_ID, TASK_ID, null))
                .isInstanceOf(InvalidTaskException.class)
                .hasMessageContaining("state");

        verifyNoInteractions(tasks);
    }
}
