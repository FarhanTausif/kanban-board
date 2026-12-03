package com.example.kanban.dto;

import com.example.kanban.model.Priority;
import com.example.kanban.model.WorkflowState;

import java.time.Instant;
import java.util.UUID;

public record TaskResponse(UUID id, UUID projectId, String title, String description, WorkflowState state,
                           Priority priority, int position, Instant updatedAt) {
}
