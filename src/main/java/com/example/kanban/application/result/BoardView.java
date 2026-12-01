package com.example.kanban.application.result;

import com.example.kanban.domain.model.WorkflowState;

import java.util.EnumMap;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * One project's board: four columns in enum order, each holding that column's tasks in position order.
 *
 * <p>The constructor always produces all four columns, so a renderer never has to special-case a missing one,
 * and copies every list so later changes to the source cannot leak into the view.
 */
public record BoardView(UUID projectId, String projectName, EnumMap<WorkflowState, List<TaskView>> columns) {

    public BoardView {
        Objects.requireNonNull(projectId, "projectId must not be null");
        Objects.requireNonNull(projectName, "projectName must not be null");
        Objects.requireNonNull(columns, "columns must not be null");
        EnumMap<WorkflowState, List<TaskView>> complete = new EnumMap<>(WorkflowState.class);
        for (WorkflowState state : WorkflowState.values()) {
            complete.put(state, List.copyOf(columns.getOrDefault(state, List.of())));
        }
        columns = complete;
    }
}
