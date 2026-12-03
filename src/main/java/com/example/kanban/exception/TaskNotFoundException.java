package com.example.kanban.exception;

import java.util.UUID;

public class TaskNotFoundException extends RuntimeException {

    public TaskNotFoundException(UUID projectId, UUID taskId) {
        super("Task " + taskId + " was not found in project " + projectId);
    }
}
