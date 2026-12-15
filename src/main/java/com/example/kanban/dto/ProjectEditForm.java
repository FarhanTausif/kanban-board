package com.example.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * HTML form for editing a project. The prefix is displayed read-only and ignored by the service: a prefix is
 * immutable once it owns ticket keys (ADR-0020). {@code workflowStateIds} and {@code workflowStateNames} are
 * aligned row-by-row: a non-blank id renames or reorders an existing state, and a blank id adds a new state at
 * that position (ADR-0019).
 */
public record ProjectEditForm(
        @NotBlank @Size(max = 120) String name,
        String description,
        String projectPrefix,
        List<String> workflowStateIds,
        @NotEmpty(message = "Add at least one workflow state.")
        List<@NotBlank(message = "State name is required.")
             @Size(max = 80, message = "State name must be at most 80 characters.") String> workflowStateNames) {
}
