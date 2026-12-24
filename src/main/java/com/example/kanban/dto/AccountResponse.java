package com.example.kanban.dto;

import com.example.kanban.model.UserRole;

import java.time.Instant;
import java.util.UUID;

/**
 * Account profile shape crossing HTTP. It never carries a password hash.
 */
public record AccountResponse(UUID id, String username, String email, UserRole role, boolean enabled,
                              Instant createdAt) {
}
