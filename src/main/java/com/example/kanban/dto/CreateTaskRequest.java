package com.example.kanban.dto;

import com.example.kanban.model.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * JSON body for {@code POST /api/v1/projects/{projectId}/tasks}. A null priority means {@code MEDIUM}; the
 * service applies the default.
 */
public record CreateTaskRequest(@NotBlank @Size(max = 150) String title, String description,
                                Priority priority) {

    public TaskRequest toTaskRequest() {
        return new TaskRequest(title, description, priority);
    }
}
