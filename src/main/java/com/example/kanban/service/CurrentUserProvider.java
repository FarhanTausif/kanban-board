package com.example.kanban.service;

import com.example.kanban.model.UserRole;

import java.util.UUID;

/**
 * Supplies the id and role of the authenticated account to services without exposing Spring Security types to
 * the service layer. {@code SecurityCurrentUserProvider} implements it from the authenticated principal
 * (ADR-0024, ADR-0027).
 */
public interface CurrentUserProvider {

    UUID currentUserId();

    UserRole currentUserRole();
}
