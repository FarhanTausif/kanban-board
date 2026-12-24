package com.example.kanban.service;

import java.util.UUID;

/**
 * Port for expiring a user's active sessions after account status, role, or password changes. The security
 * adapter implements it with Spring Security's session registry (ADR-0024).
 */
public interface SessionRevocation {

    void revokeAll(UUID userId);
}
