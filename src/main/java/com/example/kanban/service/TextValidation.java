package com.example.kanban.service;

import com.example.kanban.exception.InvalidRequestException;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Text invariants shared by the services. Controllers validate input as well, but the service is the last
 * boundary for both delivery surfaces, so violations surface as {@link InvalidRequestException} (400) rather
 * than as a bare {@link IllegalArgumentException} that could also mean a programming error.
 */
final class TextValidation {

    private static final Pattern PROJECT_PREFIX = Pattern.compile("^[A-Z][A-Z0-9]{1,9}$");

    private TextValidation() {
    }

    /**
     * Returns the trimmed value, or throws when it is null or blank.
     */
    static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException(field, field + " must not be blank");
        }
        return value.trim();
    }

    /**
     * Returns the trimmed value, or throws when it is null, blank, or longer than {@code maxLength}. Entity
     * length constants are the single source of truth for the limits.
     */
    static String requireMaxLength(String value, String field, int maxLength) {
        String trimmed = requireNonBlank(value, field);
        if (trimmed.length() > maxLength) {
            throw new InvalidRequestException(field,
                    field + " must be at most " + maxLength + " characters");
        }
        return trimmed;
    }

    /**
     * Returns the optional value unchanged, or throws when it is longer than {@code maxLength}. Null is
     * allowed for optional descriptions.
     */
    static String requireOptionalMaxLength(String value, String field, int maxLength) {
        if (value != null && value.length() > maxLength) {
            throw new InvalidRequestException(field,
                    field + " must be at most " + maxLength + " characters");
        }
        return value;
    }

    /**
     * Normalizes a project prefix to uppercase and checks the ticket-key format (ADR-0020).
     */
    static String requireProjectPrefix(String value) {
        String normalized = requireNonBlank(value, "projectPrefix").toUpperCase(Locale.ROOT);
        if (!PROJECT_PREFIX.matcher(normalized).matches()) {
            throw new InvalidRequestException("projectPrefix",
                    "projectPrefix must be 2-10 letters or digits and start with a letter");
        }
        return normalized;
    }
}
