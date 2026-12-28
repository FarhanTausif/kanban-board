package com.example.kanban.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicUpdate;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A user account. Accounts are created by self-registration, admin account management (status/role only), or
 * the initial-admin bootstrap; the schema stores only an encoded BCrypt hash, which is deliberately not
 * exposed through this entity (ADR-0024, ADR-0025).
 *
 * <p>{@code @DynamicUpdate} keeps each save from writing every column: an email change rewrites only
 * {@code email} and {@code updated_at}, a role change only {@code role} and {@code updated_at}, and so on.
 * This prevents a concurrent profile update from resurrecting a disabled flag that another transaction just
 * wrote (M2).
 */
@Entity
@Table(name = "users")
@DynamicUpdate
public class User {

    public static final int MIN_USERNAME_LENGTH = 3;
    public static final int MAX_USERNAME_LENGTH = 30;
    public static final int MAX_EMAIL_LENGTH = 254;
    public static final int MIN_PASSWORD_LENGTH = 15;
    public static final int MAX_PASSWORD_BYTES = 72;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @Column(name = "username", nullable = false, length = 120)
    private String username;

    @Column(name = "email", nullable = false, length = MAX_EMAIL_LENGTH)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private UserRole role;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {
    }

    /**
     * Creates an account. {@code passwordHash} must already be an encoded value; callers never pass plaintext.
     */
    public User(String username, String email, String passwordHash, UserRole role, boolean enabled) {
        this.username = Objects.requireNonNull(username, "username");
        this.email = Objects.requireNonNull(email, "email");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.role = Objects.requireNonNull(role, "role");
        this.enabled = enabled;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public UserRole getRole() {
        return role;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void changeEmail(String email) {
        this.email = Objects.requireNonNull(email, "email");
        touch();
    }

    /**
     * Replaces the encoded password hash. The service hashes the new password before calling this method.
     */
    public void changePasswordHash(String passwordHash) {
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        touch();
    }

    public void changeEnabled(boolean enabled) {
        this.enabled = enabled;
        touch();
    }

    public void changeRole(UserRole role) {
        this.role = Objects.requireNonNull(role, "role");
        touch();
    }

    /**
     * Refreshes {@code updatedAt}; the entity owns its timestamps (ADR-0017).
     */
    public void touch() {
        this.updatedAt = Instant.now();
    }
}
