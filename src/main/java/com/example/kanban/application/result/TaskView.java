package com.example.kanban.application.result;

import com.example.kanban.domain.model.Priority;
import com.example.kanban.domain.model.Task;
import com.example.kanban.domain.model.WorkflowState;

import java.time.Instant;
import java.util.UUID;

/**
 * A single task as returned to an inbound adapter. The project is implied by the route, so it is not repeated
 * here.
 */
public record TaskView(UUID id, String title, String description,
                       WorkflowState state, Priority priority, int position, Instant updatedAt) {

    public static TaskView from(Task task) {
        return new TaskView(task.getId(), task.getTitle(), task.getDescription(),
                task.getState(), task.getPriority(), task.getPosition(), task.getUpdatedAt());
    }
}
