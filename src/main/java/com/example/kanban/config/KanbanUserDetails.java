package com.example.kanban.config;

import com.example.kanban.model.UserRole;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Authenticated principal. It carries the account id used by the service layer, the display profile, the
 * role, and the encoded password required by the authentication provider. The hash never leaves the security
 * context; controllers receive {@code AccountResponse} DTOs instead (ADR-0024).
 */
public final class KanbanUserDetails implements UserDetails {

    private final UUID id;
    private final String username;
    private final String email;
    private final String passwordHash;
    private final UserRole role;
    private final boolean enabled;

    public KanbanUserDetails(UUID id, String username, String email, String passwordHash, UserRole role,
                             boolean enabled) {
        this.id = Objects.requireNonNull(id, "id");
        this.username = Objects.requireNonNull(username, "username");
        this.email = Objects.requireNonNull(email, "email");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.role = Objects.requireNonNull(role, "role");
        this.enabled = enabled;
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public UserRole getRole() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof KanbanUserDetails details && id.equals(details.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
