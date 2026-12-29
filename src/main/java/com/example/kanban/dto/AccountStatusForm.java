package com.example.kanban.dto;

import jakarta.validation.constraints.NotNull;

/**
 * HTML form for an admin enable/disable action.
 */
public record AccountStatusForm(@NotNull Boolean enabled) {
}
