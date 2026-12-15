package com.example.kanban.exception;

import java.util.UUID;

/**
 * Raised when a workflow state id is missing or belongs to another project. States are project-scoped, so a
 * cross-project id is indistinguishable from a missing one (ADR-0019).
 */
public class WorkflowStateNotFoundException extends RuntimeException {

    public WorkflowStateNotFoundException(UUID projectId, UUID stateId) {
        super("Workflow state " + stateId + " was not found in project " + projectId);
    }
}
