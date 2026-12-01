package com.example.kanban.application.exception;

import java.util.UUID;

/**
 * No project exists for the supplied id. Both inbound adapters answer {@code 404}.
 */
public final class ProjectNotFoundException extends RuntimeException {

    public ProjectNotFoundException(UUID projectId) {
        super("Project " + projectId + " was not found");
    }
}
