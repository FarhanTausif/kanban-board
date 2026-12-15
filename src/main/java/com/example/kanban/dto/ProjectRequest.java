package com.example.kanban.dto;

/**
 * Service input for creating or updating a project. It deliberately has no owner field: the owner is
 * resolved by the service through {@code CurrentUserProvider} (ADR-0016). {@code projectPrefix} is required
 * on create and ignored on update, because a prefix is immutable once it owns ticket keys (ADR-0020).
 */
public record ProjectRequest(String name, String description, String projectPrefix) {
}
