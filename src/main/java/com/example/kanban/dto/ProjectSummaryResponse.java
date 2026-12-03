package com.example.kanban.dto;

import java.time.Instant;
import java.util.UUID;

public record ProjectSummaryResponse(UUID id, String name, String description, long taskCount,
                                     Instant updatedAt) {
}
