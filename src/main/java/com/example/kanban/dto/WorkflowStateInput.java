package com.example.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * JSON entry for one workflow state in {@code PUT /api/v1/projects/{projectId}}. Include {@code id} to
 * rename or reorder an existing state; omit it to add a new state at this position (ADR-0019).
 */
public record WorkflowStateInput(UUID id, @NotBlank @Size(max = 80) String name) {
}
