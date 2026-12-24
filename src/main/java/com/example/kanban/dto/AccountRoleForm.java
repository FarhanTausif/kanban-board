package com.example.kanban.dto;

import com.example.kanban.model.UserRole;
import jakarta.validation.constraints.NotNull;

/**
 * HTML form for an admin role change.
 */
public record AccountRoleForm(@NotNull UserRole role) {
}
