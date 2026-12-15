package com.example.kanban.dto;

import com.example.kanban.model.Priority;
import com.example.kanban.model.TaskType;

import java.util.UUID;

/**
 * Service input for creating or updating a task. A null type means {@code TASK} on create and "unchanged" on
 * update; a null priority means {@code MEDIUM} on create and "unchanged" on update. The reporter is never part
 * of this request: the service resolves it from {@code CurrentUserProvider} on create and never changes it
 * afterwards (ADR-0021). On update, null assignee/tester/story-points clear the optional field.
 */
public record TaskRequest(String title, String description, Priority priority, TaskType type,
                          Integer storyPoints, UUID assigneeId, UUID testerId) {

    public TaskRequest(String title, String description, Priority priority) {
        this(title, description, priority, null, null, null, null);
    }
}
