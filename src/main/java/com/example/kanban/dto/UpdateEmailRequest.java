package com.example.kanban.dto;

/**
 * Service input for changing the signed-in account's email. The service normalizes and validates it again.
 */
public record UpdateEmailRequest(String email) {
}
