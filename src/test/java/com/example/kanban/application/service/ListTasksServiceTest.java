package com.example.kanban.application.service;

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
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListTasksServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

    @Mock
    private TaskRepository tasks;

    private ListTasksService service;

    @BeforeEach
    void setUp() {
        service = new ListTasksService(tasks);
    }

    @Test
    void should_map_the_tasks_in_repository_order() {
        Task first = Task.reconstitute(UUID.randomUUID(), PROJECT_ID, "First", null,
                WorkflowState.BACKLOG, Priority.LOW, 0, NOW, NOW);
        Task second = Task.reconstitute(UUID.randomUUID(), PROJECT_ID, "Second", null,
                WorkflowState.REVIEW, Priority.HIGH, 1, NOW, NOW);
        when(tasks.findByProjectId(PROJECT_ID)).thenReturn(List.of(first, second));

        List<TaskView> views = service.execute(PROJECT_ID);

        assertThat(views).extracting(TaskView::title).containsExactly("First", "Second");
        assertThat(views).extracting(TaskView::position).containsExactly(0, 1);
    }

    @Test
    void should_return_an_empty_list_when_the_project_has_no_tasks() {
        when(tasks.findByProjectId(PROJECT_ID)).thenReturn(List.of());

        assertThat(service.execute(PROJECT_ID)).isEmpty();
    }
}
