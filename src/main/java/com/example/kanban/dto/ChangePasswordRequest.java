package com.example.kanban.dto;

/**
 * Service input for changing a password. The current password is verified against the stored hash; the new
 * password is hashed before persistence. {@link #toString()} never includes either password.
 */
public record ChangePasswordRequest(String currentPassword, String newPassword) {

    @Override
    public String toString() {
        return "ChangePasswordRequest[currentPassword=<redacted>, newPassword=<redacted>]";
    }
}
