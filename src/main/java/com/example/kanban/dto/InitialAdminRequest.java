package com.example.kanban.dto;

/**
 * Startup-only input for the first administrator. Passwords arrive from environment variables and are
 * immediately encoded by the service. {@link #toString()} never includes the password.
 */
public record InitialAdminRequest(String username, String email, String password) {

    @Override
    public String toString() {
        return "InitialAdminRequest[username=" + username + ", email=" + email + ", password=<redacted>]";
    }
}
