package com.example.kanban.application.exception;

import java.util.UUID;

/**
 * No task exists for the supplied id inside the supplied project.
 *
 * <p>A task that belongs to a different project produces this same exception, so cross-project access is
 * indistinguishable from a missing task.
 */
public final class TaskNotFoundException extends RuntimeException {

    public TaskNotFoundException(UUID projectId, UUID taskId) {
        super("Task " + taskId + " was not found in project " + projectId);
    }
}
