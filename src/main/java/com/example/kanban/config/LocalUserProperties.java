package com.example.kanban.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.UUID;

/**
 * The single local user that owns projects until Spring Security is wired (ADR-0016).
 *
 * @param enabled  whether {@link LocalUserBootstrap} may seed the user
 * @param id       fixed owner id; the service never takes it from a request
 * @param username login name of the seeded row
 */
@ConfigurationProperties(prefix = "kanban.local-user")
public record LocalUserProperties(boolean enabled, UUID id, String username) {
}
