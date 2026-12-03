package com.example.kanban.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Clock;

/**
 * Seeds the configured local user so a fresh database can create its first project. Disabled in the test
 * profile, which seeds the same fixed user through fixtures (ADR-0016). There is deliberately no Flyway seed:
 * a production deployment must disable this bootstrap or replace the provider.
 */
@Component
@ConditionalOnProperty(prefix = "kanban.local-user", name = "enabled", havingValue = "true",
        matchIfMissing = true)
class LocalUserBootstrap implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final LocalUserProperties properties;
    private final Clock clock;

    LocalUserBootstrap(JdbcTemplate jdbcTemplate, LocalUserProperties properties, Clock clock) {
        this.jdbcTemplate = jdbcTemplate;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (properties.id() == null || properties.username() == null || properties.username().isBlank()) {
            throw new IllegalStateException(
                    "kanban.local-user.id and kanban.local-user.username are required when the local user is enabled");
        }
        Timestamp now = Timestamp.from(clock.instant());
        jdbcTemplate.update("""
                            INSERT INTO users (id, username, password_hash, role, enabled, created_at, updated_at)
                            VALUES (?, ?, '!', 'USER', TRUE, ?, ?)
                            ON CONFLICT DO NOTHING
                            """,
                properties.id(), properties.username(), now, now);
    }
}
