package com.example.kanban.dto;

import java.util.UUID;

/**
 * Service input for one workflow state on a project create or update (ADR-0019).
 *
 * <p>On create {@code id} must be {@code null}: every state is new. On update a non-null {@code id}
 * renames/reorders the existing project-scoped state, while a null {@code id} adds a new state at this
 * position. Existing states omitted from the update list are removed when they contain no tasks.
 */
public record WorkflowStateRequest(UUID id, String name) {
}
