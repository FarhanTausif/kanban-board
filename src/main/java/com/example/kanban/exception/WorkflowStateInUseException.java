package com.example.kanban.exception;

import java.util.UUID;

/**
 * Raised when a project update tries to remove a workflow state that still contains tasks (ADR-0019). The
 * caller must move or delete those tasks first; the HTTP API maps this to {@code 409 Conflict}.
 */
public class WorkflowStateInUseException extends RuntimeException {

    private final UUID projectId;
    private final UUID stateId;

    public WorkflowStateInUseException(UUID projectId, UUID stateId) {
        super("Workflow state " + stateId + " in project " + projectId + " still contains tasks");
        this.projectId = projectId;
        this.stateId = stateId;
    }

    public UUID getProjectId() {
        return projectId;
    }

    public UUID getStateId() {
        return stateId;
    }
}
