package com.example.kanban.dto;

import com.example.kanban.model.WorkflowState;
import jakarta.validation.constraints.NotNull;

/**
 * HTML form for moving a task between board columns. The controller maps it to {@link MoveTaskRequest};
 * moving to the current state is a no-op in the service.
 */
public record MoveTaskForm(@NotNull WorkflowState state) {
}
