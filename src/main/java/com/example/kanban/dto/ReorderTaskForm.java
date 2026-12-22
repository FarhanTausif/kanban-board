package com.example.kanban.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * HTML form for reordering a task within its current workflow column. The controller maps it to
 * {@link ReorderTaskRequest}; the service validates the index against the column size.
 */
public record ReorderTaskForm(@NotNull @Min(0) Integer position) {
}
