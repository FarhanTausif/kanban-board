package com.example.kanban.dto;

/**
 * Startup-only input for the first administrator. Passwords arrive from environment variables and are
 * immediately encoded by the service.
 */
public record InitialAdminRequest(String username, String email, String password) {
}
