package com.example.kanban.dto;

import com.example.kanban.model.Priority;
import com.example.kanban.model.TaskType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * JSON body for {@code POST /api/v1/projects/{projectId}/tasks}. A null priority means {@code MEDIUM} and a
 * null type means {@code TASK}; the service applies the defaults. The reporter is resolved from the current
 * user, never from this body (ADR-0021).
 */
public record CreateTaskRequest(@NotBlank @Size(max = 150) String title,
                                @Size(max = 2000) String description,
                                Priority priority, TaskType type,
                                @Min(0) Integer storyPoints,
                                UUID assigneeId, UUID testerId) {

    public CreateTaskRequest(String title, String description, Priority priority) {
        this(title, description, priority, null, null, null, null);
    }

    public TaskRequest toTaskRequest() {
        return new TaskRequest(title, description, priority, type, storyPoints, assigneeId, testerId);
    }
}
