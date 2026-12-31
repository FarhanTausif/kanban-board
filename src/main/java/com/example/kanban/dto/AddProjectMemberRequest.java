package com.example.kanban.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Request to grant an existing account explicit membership in a project (ADR-0027). The project id comes from
 * the route, never from the body.
 */
public record AddProjectMemberRequest(@NotNull(message = "Choose a user to add.") UUID userId) {
}
