package com.example.kanban.config;

import com.example.kanban.service.CurrentUserProvider;

import java.util.UUID;

/**
 * Returns the configured local user while the MVP has no authentication. Replaced by a
 * Spring-Security-backed provider in the security phase (ADR-0016).
 */
public class LocalCurrentUserProvider implements CurrentUserProvider {

    private final UUID userId;

    public LocalCurrentUserProvider(LocalUserProperties properties) {
        this.userId = properties.id();
    }

    @Override
    public UUID currentUserId() {
        return userId;
    }
}
