package com.example.kanban.support;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

/**
 * Seeds accounts for persistence and web tests. The test profile disables the startup admin bootstrap, so
 * tests insert their own accounts with explicit ids. Passwords stored here are always BCrypt hashes, never
 * plaintext, matching the production invariant (ADR-0024).
 */
public final class AccountFixture {

    public static final UUID DEFAULT_USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    public static final String DEFAULT_USERNAME = "owner";
    public static final String DEFAULT_EMAIL = "owner@example.test";
    public static final String DEFAULT_PASSWORD = "correct-horse-battery-staple";

    private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");
    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();
    private static final String DEFAULT_PASSWORD_HASH = ENCODER.encode(DEFAULT_PASSWORD);

    private AccountFixture() {
    }

    public static String bcrypt(String rawPassword) {
        return ENCODER.encode(rawPassword);
    }

    public static String defaultPasswordHash() {
        return DEFAULT_PASSWORD_HASH;
    }

    public static void insert(JdbcTemplate jdbcTemplate) {
        insert(jdbcTemplate, DEFAULT_USER_ID, DEFAULT_USERNAME, DEFAULT_EMAIL, "USER", true);
    }

    /**
     * Inserts an arbitrary account using the shared fixture password. The id is supplied explicitly, matching
     * how tests authenticate deterministically.
     */
    public static void insert(JdbcTemplate jdbcTemplate, UUID id, String username, String email, String role,
                              boolean enabled) {
        insertWithHash(jdbcTemplate, id, username, email, DEFAULT_PASSWORD_HASH, role, enabled);
    }

    public static void insertWithPassword(JdbcTemplate jdbcTemplate, UUID id, String username, String email,
                                          String rawPassword, String role, boolean enabled) {
        insertWithHash(jdbcTemplate, id, username, email, ENCODER.encode(rawPassword), role, enabled);
    }

    public static void insertWithHash(JdbcTemplate jdbcTemplate, UUID id, String username, String email,
                                      String passwordHash, String role, boolean enabled) {
        Timestamp timestamp = Timestamp.from(CREATED_AT);
        jdbcTemplate.update("""
                            INSERT INTO users (id, username, email, password_hash, role, enabled,
                                               created_at, updated_at)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                            ON CONFLICT (id) DO UPDATE SET
                                username = EXCLUDED.username,
                                email = EXCLUDED.email,
                                password_hash = EXCLUDED.password_hash,
                                role = EXCLUDED.role,
                                enabled = EXCLUDED.enabled,
                                created_at = EXCLUDED.created_at,
                                updated_at = EXCLUDED.updated_at
                            """,
                id, username, email, passwordHash, role, enabled, timestamp, timestamp);
    }

    /**
     * Inserts a legacy pre-security local account carrying the unusable {@code '!'} marker, matching rows
     * migrated by V8. Used to prove the initial-admin bootstrap adopts its projects.
     */
    public static void insertLegacy(JdbcTemplate jdbcTemplate, UUID id, String username, String email) {
        insertWithHash(jdbcTemplate, id, username, email, "!", "USER", false);
    }
}
