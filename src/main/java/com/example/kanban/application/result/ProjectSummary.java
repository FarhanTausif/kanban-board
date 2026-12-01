package com.example.kanban.application.result;

import java.time.Instant;
import java.util.UUID;

/**
 * One row of the project list: identity, metadata, and the number of tasks on its board.
 */
public record ProjectSummary(UUID id, String name, String description, long taskCount, Instant updatedAt) {
}
