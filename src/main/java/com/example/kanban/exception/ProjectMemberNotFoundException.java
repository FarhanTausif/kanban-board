package com.example.kanban.exception;

import java.util.UUID;

/**
 * Raised when a project member row does not exist for the given project and user. Mapped to {@code 404} on
 * the JSON API and page error views (ADR-0027).
 */
public class ProjectMemberNotFoundException extends RuntimeException {

    public ProjectMemberNotFoundException(UUID projectId, UUID userId) {
        super("User " + userId + " is not a member of project " + projectId);
    }
}
