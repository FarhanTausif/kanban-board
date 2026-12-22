package com.example.kanban.support;

import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

/**
 * Inserts the configured local user (ADR-0016) so persistence tests can create projects: {@code
 * projects.owner_id} is {@code NOT NULL} and references {@code users(id)}. The test profile disables
 * {@code LocalUserBootstrap}, so tests seed the same fixed id explicitly.
 */
public final class LocalUserFixture {

    public static final UUID LOCAL_USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    public static final String LOCAL_USERNAME = "local-user";

    private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");

    private LocalUserFixture() {
    }

    public static void insert(JdbcTemplate jdbcTemplate) {
        insert(jdbcTemplate, LOCAL_USER_ID, LOCAL_USERNAME, "USER", true);
    }

    /**
     * Inserts an arbitrary account for directory tests. The id is supplied explicitly, matching how the
     * bootstrap creates the local user.
     */
    public static void insert(JdbcTemplate jdbcTemplate, UUID id, String username, String role,
                              boolean enabled) {
        Timestamp timestamp = Timestamp.from(CREATED_AT);
        jdbcTemplate.update("""
                            INSERT INTO users (id, username, password_hash, role, enabled, created_at, updated_at)
                            VALUES (?, ?, '!', ?, ?, ?, ?)
                            ON CONFLICT DO NOTHING
                            """,
                id, username, role, enabled, timestamp, timestamp);
    }
}
