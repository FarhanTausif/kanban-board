package com.example.kanban.application.service;

import com.example.kanban.application.command.UpdateTaskCommand;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateTaskServiceTest {

    private static final Instant EARLIER = Instant.parse("2026-11-30T09:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID TASK_ID = UUID.fromString("00000000-0000-0000-0000-0000000000b2");

    @Mock
    private TaskRepository tasks;

    private UpdateTaskService service;

    @BeforeEach
    void setUp() {
        service = new UpdateTaskService(tasks, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static Task existingTask() {
        return Task.reconstitute(TASK_ID, PROJECT_ID, "Old", "Old notes",
                WorkflowState.REVIEW, Priority.LOW, 5, EARLIER, EARLIER);
    }

    @Test
    void should_update_content_and_keep_state_and_position() {
        Task existing = existingTask();
        when(tasks.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(existing));
        when(tasks.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TaskView view = service.execute(
                new UpdateTaskCommand(PROJECT_ID, TASK_ID, "  New  ", "  New notes  ", Priority.URGENT));

        assertThat(view.id()).isEqualTo(TASK_ID);
        assertThat(view.title()).isEqualTo("New");
        assertThat(view.description()).isEqualTo("New notes");
        assertThat(view.priority()).isEqualTo(Priority.URGENT);
        assertThat(view.state()).isEqualTo(WorkflowState.REVIEW);
        assertThat(view.position()).isEqualTo(5);
        assertThat(view.updatedAt()).isEqualTo(NOW);
        verify(tasks).save(existing);
    }

    @Test
    void should_throw_when_the_task_is_missing_or_belongs_to_another_project() {
        when(tasks.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(
                new UpdateTaskCommand(PROJECT_ID, TASK_ID, "New", null, Priority.LOW)))
                .isInstanceOf(TaskNotFoundException.class);
        verify(tasks, never()).save(any());
    }

    @Test
    void should_reject_blank_content_without_saving() {
        Task existing = existingTask();
        when(tasks.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.execute(
                new UpdateTaskCommand(PROJECT_ID, TASK_ID, "  ", null, Priority.LOW)))
                .isInstanceOf(InvalidTaskException.class);
        verify(tasks, never()).save(any());
        assertThat(existing.getTitle()).isEqualTo("Old");
    }
}
