package com.example.kanban.dto;

/**
 * Service input for changing a password. The current password is verified against the stored hash; the new
 * password is hashed before persistence.
 */
public record ChangePasswordRequest(String currentPassword, String newPassword) {
}
