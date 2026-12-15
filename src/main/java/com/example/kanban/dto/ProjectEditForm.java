package com.example.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * HTML form for editing a project. The prefix is displayed read-only and ignored by the service: a prefix is
 * immutable once it owns ticket keys (ADR-0020).
 */
public record ProjectEditForm(@NotBlank @Size(max = 120) String name, String description,
                              String projectPrefix) {
}
