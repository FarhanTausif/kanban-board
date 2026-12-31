package com.example.kanban.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Page form for adding an existing account to a project's member list (ADR-0027).
 */
public record ProjectMemberForm(@NotNull(message = "Choose a user to add.") UUID userId) {
}
