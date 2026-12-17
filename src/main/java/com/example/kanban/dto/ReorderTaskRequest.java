package com.example.kanban.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * JSON body for {@code PUT /api/v1/projects/{projectId}/tasks/{taskId}/position}: the task's new zero-based
 * index within its current workflow column. Reordering within a column appends-to-end only across columns
 * (ADR-0023).
 */
public record ReorderTaskRequest(@NotNull @Min(0) Integer position) {
}
