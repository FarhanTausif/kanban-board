package com.example.kanban.dto;

import com.example.kanban.model.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * HTML form for creating or editing a task on the board page. It never carries a state or position: those
 * move through {@link MoveTaskForm} and the service's append-to-end rule.
 */
public record TaskForm(@NotBlank @Size(max = 150) String title, String description,
                       @NotNull Priority priority) {
}
