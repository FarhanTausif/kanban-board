package com.example.kanban.dto;

import com.example.kanban.model.Priority;
import com.example.kanban.model.TaskType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * HTML form for creating or editing a task on the board page. It never carries a state, position, or reporter:
 * state and position move through {@link MoveTaskForm} and the service's append-to-end rule, while the reporter
 * is resolved from the current user (ADR-0021).
 */
public record TaskForm(@NotBlank @Size(max = 150) String title,
                       @Size(max = 2000, message = "Description must be at most 2000 characters.")
                       String description,
                       @NotNull Priority priority, TaskType type,
                       @Min(value = 0, message = "Story points must be zero or more.")
                       Integer storyPoints,
                       UUID assigneeId, UUID testerId) {

    public TaskForm(String title, String description, Priority priority) {
        this(title, description, priority, TaskType.TASK, null, null, null);
    }
}
