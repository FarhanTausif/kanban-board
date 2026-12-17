package com.example.kanban.dto;

import java.util.UUID;

/**
 * The only user shape crossing the HTTP boundary. It carries no credentials or role: the directory exists so
 * tickets can reference a user, not so clients can manage accounts (ADR-0021).
 */
public record UserSummaryResponse(UUID id, String username) {
}
