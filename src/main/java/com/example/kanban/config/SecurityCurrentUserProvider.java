package com.example.kanban.config;

import com.example.kanban.model.UserRole;
import com.example.kanban.service.CurrentUserProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

/**
 * Resolves the current account from the authenticated Spring Security principal. Services never touch the
 * security context directly; they depend on the {@link CurrentUserProvider} port (ADR-0024, ADR-0027).
 */
public class SecurityCurrentUserProvider implements CurrentUserProvider {

    @Override
    public UUID currentUserId() {
        return details().getId();
    }

    @Override
    public UserRole currentUserRole() {
        return details().getRole();
    }

    private static KanbanUserDetails details() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof KanbanUserDetails details) {
            return details;
        }
        throw new IllegalStateException("No authenticated user is available");
    }
}
