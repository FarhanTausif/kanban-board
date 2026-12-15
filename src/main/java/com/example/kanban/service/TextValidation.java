package com.example.kanban.service;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Text invariants shared by the services. Controllers validate input as well, but the service is the last
 * boundary for both delivery surfaces.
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
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    /**
     * Normalizes a project prefix to uppercase and checks the ticket-key format (ADR-0020).
     */
    static String requireProjectPrefix(String value) {
        String normalized = requireNonBlank(value, "projectPrefix").toUpperCase(Locale.ROOT);
        if (!PROJECT_PREFIX.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "projectPrefix must be 2-10 letters or digits and start with a letter");
        }
        return normalized;
    }
}
