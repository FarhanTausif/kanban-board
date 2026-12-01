package com.example.kanban.application.service;

import com.example.kanban.application.exception.ProjectNotFoundException;
import com.example.kanban.application.port.out.ProjectRepository;
import com.example.kanban.application.port.out.TaskRepository;
import com.example.kanban.application.result.BoardView;
import com.example.kanban.application.result.TaskView;
import com.example.kanban.domain.model.Priority;
import com.example.kanban.domain.model.Project;
import com.example.kanban.domain.model.Task;
import com.example.kanban.domain.model.WorkflowState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetBoardServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

    @Mock
    private ProjectRepository projects;

    @Mock
    private TaskRepository tasks;

    private GetBoardService service;

    @BeforeEach
    void setUp() {
        service = new GetBoardService(projects, tasks);
    }

    private static Task task(String title, WorkflowState state, int position) {
        return Task.reconstitute(UUID.randomUUID(), PROJECT_ID, title, null,
                state, Priority.MEDIUM, position, NOW, NOW);
    }

    @Test
    void should_group_tasks_into_all_four_columns_in_order() {
        Project project = Project.reconstitute(PROJECT_ID, "Demo", null, NOW, NOW);
        when(projects.findById(PROJECT_ID)).thenReturn(Optional.of(project));
        when(tasks.findByProjectId(PROJECT_ID)).thenReturn(List.of(
                task("backlog first", WorkflowState.BACKLOG, 0),
                task("done first", WorkflowState.DONE, 0),
                task("backlog second", WorkflowState.BACKLOG, 1)));

        BoardView board = service.execute(PROJECT_ID);

        assertThat(board.projectId()).isEqualTo(PROJECT_ID);
        assertThat(board.projectName()).isEqualTo("Demo");
        assertThat(board.columns().keySet())
                .containsExactly(WorkflowState.BACKLOG, WorkflowState.IN_PROGRESS, WorkflowState.REVIEW,
                        WorkflowState.DONE);
        assertThat(board.columns().get(WorkflowState.BACKLOG))
                .extracting(TaskView::title)
                .containsExactly("backlog first", "backlog second");
        assertThat(board.columns().get(WorkflowState.DONE))
                .extracting(TaskView::title)
                .containsExactly("done first");
        assertThat(board.columns().get(WorkflowState.IN_PROGRESS)).isEmpty();
        assertThat(board.columns().get(WorkflowState.REVIEW)).isEmpty();
    }

    @Test
    void should_return_four_empty_columns_when_the_project_has_no_tasks() {
        Project project = Project.reconstitute(PROJECT_ID, "Demo", null, NOW, NOW);
        when(projects.findById(PROJECT_ID)).thenReturn(Optional.of(project));
        when(tasks.findByProjectId(PROJECT_ID)).thenReturn(List.of());

        BoardView board = service.execute(PROJECT_ID);

        assertThat(board.columns()).hasSize(4);
        assertThat(board.columns().values()).allSatisfy(column -> assertThat(column).isEmpty());
    }

    @Test
    void should_throw_when_the_project_does_not_exist() {
        when(projects.findById(PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
        verify(tasks, never()).findByProjectId(PROJECT_ID);
    }
}
