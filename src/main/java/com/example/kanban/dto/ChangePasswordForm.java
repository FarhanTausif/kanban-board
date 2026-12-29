package com.example.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * HTML form for changing the signed-in account's password. Confirmation and current-password verification
 * are handled by the controller/service. {@link #toString()} never includes the passwords.
 */
public record ChangePasswordForm(
        @NotBlank(message = "Current password is required.")
        String currentPassword,
        @NotBlank(message = "New password is required.")
        @Size(min = 15, max = 72, message = "Password must be 15-72 characters.")
        String newPassword,
        @NotBlank(message = "Confirm your new password.")
        String confirmPassword) {

    @Override
    public String toString() {
        return "ChangePasswordForm[currentPassword=<redacted>, newPassword=<redacted>"
                + ", confirmPassword=<redacted>]";
    }

    public ChangePasswordRequest toRequest() {
        return new ChangePasswordRequest(currentPassword, newPassword);
    }
}
