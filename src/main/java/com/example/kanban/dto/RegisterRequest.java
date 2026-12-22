package com.example.kanban.dto;

/**
 * Service input for self-registration. The password is raw only in this request; the service immediately
 * replaces it with a BCrypt hash before persistence and never logs or returns it.
 */
public record RegisterRequest(String username, String email, String password) {
}
