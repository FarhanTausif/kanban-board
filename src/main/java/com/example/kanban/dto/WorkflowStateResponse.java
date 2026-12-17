package com.example.kanban.dto;

import java.util.UUID;

/**
 * One ordered workflow state on a project. {@code position} is the normalized zero-based index in the
 * project's state list (ADR-0019).
 */
public record WorkflowStateResponse(UUID id, String name, int position) {
}
