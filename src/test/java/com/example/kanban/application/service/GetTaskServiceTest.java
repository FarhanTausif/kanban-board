package com.example.kanban.application.service;

import com.example.kanban.application.exception.TaskNotFoundException;
import com.example.kanban.application.port.out.TaskRepository;
import com.example.kanban.application.result.TaskView;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetTaskServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID TASK_ID = UUID.fromString("00000000-0000-0000-0000-0000000000b2");

    @Mock
    private TaskRepository tasks;

    private GetTaskService service;

    @BeforeEach
    void setUp() {
        service = new GetTaskService(tasks);
    }

    @Test
    void should_return_the_task_view_when_the_task_exists_in_the_project() {
        Task task = Task.reconstitute(TASK_ID, PROJECT_ID, "Write tests", "Notes",
                WorkflowState.REVIEW, Priority.URGENT, 2, NOW, NOW);
        when(tasks.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.of(task));

        TaskView view = service.execute(PROJECT_ID, TASK_ID);

        assertThat(view.id()).isEqualTo(TASK_ID);
        assertThat(view.title()).isEqualTo("Write tests");
        assertThat(view.description()).isEqualTo("Notes");
        assertThat(view.state()).isEqualTo(WorkflowState.REVIEW);
        assertThat(view.priority()).isEqualTo(Priority.URGENT);
        assertThat(view.position()).isEqualTo(2);
        assertThat(view.updatedAt()).isEqualTo(NOW);
    }

    @Test
    void should_throw_when_the_task_is_missing_or_belongs_to_another_project() {
        when(tasks.findByProjectIdAndId(PROJECT_ID, TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(PROJECT_ID, TASK_ID))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessageContaining(TASK_ID.toString())
                .hasMessageContaining(PROJECT_ID.toString());
        verify(tasks).findByProjectIdAndId(PROJECT_ID, TASK_ID);
    }
}
