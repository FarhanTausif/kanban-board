package com.example.kanban.config;

import com.example.kanban.service.SessionRevocation;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;

import java.util.UUID;

/**
 * Expires every registered session belonging to an account. Used after disabling an account, changing its
 * role, or changing its password so old sessions cannot keep using stale privileges (ADR-0024).
 */
public class SecuritySessionRevocation implements SessionRevocation {

    private final SessionRegistry sessionRegistry;

    public SecuritySessionRevocation(SessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    @Override
    public void revokeAll(UUID userId) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof KanbanUserDetails details && details.getId().equals(userId)) {
                for (SessionInformation session : sessionRegistry.getAllSessions(principal, false)) {
                    session.expireNow();
                }
            }
        }
    }
}
