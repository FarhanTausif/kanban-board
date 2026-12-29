package com.example.kanban.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * HTML form for self-registration. Confirmation is checked by the controller; the service validates the same
 * rules again because it is the final boundary. {@link #toString()} never includes the passwords.
 */
public record RegisterForm(
        @NotBlank(message = "Username is required.")
        @Size(min = 3, max = 30, message = "Username must be 3-30 characters.")
        @Pattern(regexp = "[A-Za-z0-9._-]+",
                message = "Username may contain only letters, digits, '.', '_' and '-'.")
        String username,
        @NotBlank(message = "Email is required.")
        @Email(message = "Enter a valid email address.")
        @Size(max = 254, message = "Email must be at most 254 characters.")
        String email,
        @NotBlank(message = "Password is required.")
        @Size(min = 15, max = 72, message = "Password must be 15-72 characters.")
        String password,
        @NotBlank(message = "Confirm your password.")
        String confirmPassword) {

    @Override
    public String toString() {
        return "RegisterForm[username=" + username + ", email=" + email
                + ", password=<redacted>, confirmPassword=<redacted>]";
    }

    public RegisterRequest toRequest() {
        return new RegisterRequest(username, email, password);
    }
}
