package com.example.kanban.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * HTML form for moving a task between board columns. The controller maps it to {@link MoveTaskRequest};
 * moving to the current state is a no-op in the service.
 */
public record MoveTaskForm(@NotNull UUID stateId) {
}
