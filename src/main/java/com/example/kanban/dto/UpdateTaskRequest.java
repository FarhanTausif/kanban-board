package com.example.kanban.dto;

import com.example.kanban.model.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * JSON body for {@code PUT /api/v1/projects/{projectId}/tasks/{taskId}}. The API requires a priority on update;
 * state and position never come from this body.
 */
public record UpdateTaskRequest(@NotBlank @Size(max = 150) String title, String description,
                                @NotNull Priority priority) {

    public TaskRequest toTaskRequest() {
        return new TaskRequest(title, description, priority);
    }
}
