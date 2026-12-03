package com.example.kanban.dto;

/**
 * Service input for creating or updating a project. It deliberately has no owner field: the owner is
 * resolved by the service through {@code CurrentUserProvider} (ADR-0016).
 */
public record ProjectRequest(String name, String description) {
}
