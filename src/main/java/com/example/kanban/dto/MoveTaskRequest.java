package com.example.kanban.dto;

import com.example.kanban.model.WorkflowState;
import jakarta.validation.constraints.NotNull;

/**
 * JSON body for {@code PUT /api/v1/projects/{projectId}/tasks/{taskId}/state}. Moving to the current state is a
 * no-op.
 */
public record MoveTaskRequest(@NotNull WorkflowState state) {
}
