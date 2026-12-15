package com.example.kanban.dto;

import com.example.kanban.model.Priority;

import java.time.Instant;
import java.util.UUID;

/**
 * A task as returned by both surfaces. {@code ticketKey} is derived as {@code projectPrefix-ticketNumber} and
 * gives people a short handle beside the opaque UUID (ADR-0020). The workflow state is exposed as its stable id
 * and current display name so renaming a column never changes the task's identity (ADR-0019).
 */
public record TaskResponse(UUID id, UUID projectId, long ticketNumber, String ticketKey, String title,
                           String description, UUID stateId, String stateName, Priority priority,
                           int position, Instant updatedAt) {
}
