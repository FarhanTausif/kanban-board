package com.example.kanban.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Startup provisioning for the first administrator. Values come from environment variables; an empty value
 * is only tolerated when an ADMIN account already exists.
 */
@ConfigurationProperties(prefix = "kanban.admin")
public record AdminBootstrapProperties(boolean enabled, String username, String email, String password) {
}
