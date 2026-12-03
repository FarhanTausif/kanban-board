package com.example.kanban.service;

/**
 * Text invariants shared by the services. Controllers validate input as well, but the service is the last
 * boundary for both delivery surfaces.
 */
final class Text {

    private Text() {
    }

    static String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
