package com.example.kanban.application.service;

import com.example.kanban.application.exception.TaskNotFoundException;
import com.example.kanban.application.port.out.TaskRepository;
import com.example.kanban.domain.model.Priority;
import com.example.kanban.domain.model.Task;
import com.example.kanban.domain.model.WorkflowState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeleteTaskServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID TASK_ID = UUID.fromString("00000000-0000-0000-0000-0000000000b2");

    @Mock
    private TaskRepository tasks;

    private DeleteTaskService service;

    @BeforeEach
    void setUp() {
        service = new DeleteTaskService(tasks);
    }

    @Test
    void should_delete_the_task_after_a_scoped_lookup() {
        Task task = Task.reconstitute(TASK_ID, PROJECT_ID, "Write tests", null,
                WorkflowState.BACKLOG, Priority.LOW, 0, NOW, NOW);
        when(tasks.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));

        service.execute(PROJECT_ID, TASK_ID);

        verify(tasks).deleteById(TASK_ID);
    }

    @Test
    void should_throw_and_delete_nothing_when_the_task_is_missing() {
        when(tasks.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(PROJECT_ID, TASK_ID))
                .isInstanceOf(TaskNotFoundException.class);
        verify(tasks, never()).deleteById(any());
    }
}
