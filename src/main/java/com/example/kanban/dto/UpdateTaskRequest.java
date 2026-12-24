package com.example.kanban.dto;

import com.example.kanban.model.Priority;
import com.example.kanban.model.TaskType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * JSON body for {@code PUT /api/v1/projects/{projectId}/tasks/{taskId}}. The API requires a priority on update;
 * state and position never come from this body. A null type keeps the current type; null assignee, tester, or
 * story points clear those optional fields. The reporter is never accepted here (ADR-0021).
 */
public record UpdateTaskRequest(@NotBlank @Size(max = 150) String title,
                                @Size(max = 2000) String description,
                                @NotNull Priority priority, TaskType type,
                                @Min(0) Integer storyPoints,
                                UUID assigneeId, UUID testerId) {

    public UpdateTaskRequest(String title, String description, Priority priority) {
        this(title, description, priority, null, null, null, null);
    }

    public TaskRequest toTaskRequest() {
        return new TaskRequest(title, description, priority, type, storyPoints, assigneeId, testerId);
    }
}
