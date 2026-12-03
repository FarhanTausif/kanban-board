package com.example.kanban.service;

import java.util.UUID;

/**
 * Supplies the owner of newly created projects. Until Spring Security is wired the only implementation is
 * the configured local user (ADR-0016); the security phase replaces it with the authenticated principal.
 */
public interface CurrentUserProvider {

    UUID currentUserId();
}
