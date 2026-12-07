package com.example.kanban.service;

/**
 * Text invariants shared by the services. Controllers validate input as well, but the service is the last
 * boundary for both delivery surfaces.
 */
final class TextValidation {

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
}
