package com.example.kanban.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * JSON body for {@code PUT /api/v1/projects/{projectId}/tasks/{taskId}/state}: the target workflow state's
 * project-scoped id. Moving to the current state is a no-op (ADR-0019).
 */
public record MoveTaskRequest(@NotNull UUID stateId) {
}
