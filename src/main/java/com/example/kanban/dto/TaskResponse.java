package com.example.kanban.dto;

import com.example.kanban.model.Priority;
import com.example.kanban.model.WorkflowState;

import java.time.Instant;
import java.util.UUID;

/**
 * A task as returned by both surfaces. {@code ticketKey} is derived as {@code projectPrefix-ticketNumber} and
 * gives people a short handle beside the opaque UUID (ADR-0020).
 */
public record TaskResponse(UUID id, UUID projectId, long ticketNumber, String ticketKey, String title,
                           String description, WorkflowState state, Priority priority, int position,
                           Instant updatedAt) {
}
