package com.example.kanban.service;

import java.util.UUID;

/**
 * Supplies the id of the authenticated account to services without exposing Spring Security types to the
 * service layer. {@code SecurityCurrentUserProvider} implements it from the authenticated principal
 * (ADR-0024).
 */
public interface CurrentUserProvider {

    UUID currentUserId();
}
