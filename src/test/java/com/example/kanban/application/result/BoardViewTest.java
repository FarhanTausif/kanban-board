package com.example.kanban.application.result;

import com.example.kanban.domain.model.Priority;
import com.example.kanban.domain.model.Task;
import com.example.kanban.domain.model.WorkflowState;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BoardViewTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

    private static TaskView taskView(String title) {
        Task task = Task.reconstitute(UUID.randomUUID(), PROJECT_ID, title, null,
                WorkflowState.BACKLOG, Priority.LOW, 0, NOW, NOW);
        return TaskView.from(task);
    }

    @Test
    void should_fill_every_missing_column() {
        EnumMap<WorkflowState, List<TaskView>> partial = new EnumMap<>(WorkflowState.class);
        partial.put(WorkflowState.DONE, List.of(taskView("done")));

        BoardView board = new BoardView(PROJECT_ID, "Demo", partial);

        assertThat(board.columns()).hasSize(WorkflowState.values().length);
        assertThat(board.columns().get(WorkflowState.BACKLOG)).isEmpty();
        assertThat(board.columns().get(WorkflowState.REVIEW)).isEmpty();
        assertThat(board.columns().get(WorkflowState.DONE)).hasSize(1);
    }

    @Test
    void should_copy_the_columns_so_later_mutations_do_not_leak() {
        List<TaskView> column = new ArrayList<>();
        column.add(taskView("first"));
        EnumMap<WorkflowState, List<TaskView>> columns = new EnumMap<>(WorkflowState.class);
        columns.put(WorkflowState.BACKLOG, column);

        BoardView board = new BoardView(PROJECT_ID, "Demo", columns);

        column.add(taskView("second"));
        assertThat(board.columns().get(WorkflowState.BACKLOG)).hasSize(1);
    }

    @Test
    void should_reject_a_missing_project_id() {
        assertThatThrownBy(() -> new BoardView(null, "Demo", new EnumMap<>(WorkflowState.class)))
                .isInstanceOf(NullPointerException.class);
    }
}
