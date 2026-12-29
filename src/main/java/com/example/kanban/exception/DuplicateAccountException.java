package com.example.kanban.exception;

/**
 * Raised when a username or email is already used by another account. The field names the conflicting form
 * input ({@code username} or {@code email}).
 */
public class DuplicateAccountException extends RuntimeException {

    private final String field;

    public DuplicateAccountException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
