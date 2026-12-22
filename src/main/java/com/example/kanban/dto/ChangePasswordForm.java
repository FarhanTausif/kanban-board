package com.example.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * HTML form for changing the signed-in account's password. Confirmation and current-password verification
 * are handled by the controller/service.
 */
public record ChangePasswordForm(
        @NotBlank(message = "Current password is required.")
        String currentPassword,
        @NotBlank(message = "New password is required.")
        @Size(min = 12, max = 72, message = "Password must be 12-72 characters.")
        String newPassword,
        @NotBlank(message = "Confirm your new password.")
        String confirmPassword) {

    public ChangePasswordRequest toRequest() {
        return new ChangePasswordRequest(currentPassword, newPassword);
    }
}
