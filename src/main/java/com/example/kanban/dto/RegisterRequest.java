package com.example.kanban.dto;

/**
 * Service input for self-registration. The password is raw only in this request; the service immediately
 * replaces it with a BCrypt hash before persistence and never logs or returns it. {@link #toString()} never
 * includes the password.
 */
public record RegisterRequest(String username, String email, String password) {

    @Override
    public String toString() {
        return "RegisterRequest[username=" + username + ", email=" + email + ", password=<redacted>]";
    }
}
