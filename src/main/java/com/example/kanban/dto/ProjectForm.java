package com.example.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * HTML form for creating or editing a project on the projects page. The controller maps it to
 * {@link ProjectRequest} before calling the service; the owner never comes from the form (ADR-0016).
 */
public record ProjectForm(@NotBlank @Size(max = 120) String name, String description) {
}
