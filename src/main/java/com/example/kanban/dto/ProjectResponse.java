package com.example.kanban.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProjectResponse(UUID id, String projectPrefix, String name, String description,
                              Instant createdAt, Instant updatedAt,
                              List<WorkflowStateResponse> workflowStates) {
}
