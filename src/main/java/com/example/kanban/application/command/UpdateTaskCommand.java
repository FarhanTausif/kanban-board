package com.example.kanban.application.command;

import com.example.kanban.domain.model.Priority;

import java.util.UUID;

/**
 * Input for {@code UpdateTask}. State and position are not editable here; they belong to {@code MoveTask}.
 */
public record UpdateTaskCommand(UUID projectId, UUID taskId, String title, String description, Priority priority) {
}
