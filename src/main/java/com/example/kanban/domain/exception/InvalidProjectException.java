package com.example.kanban.domain.exception;

/**
 * Raised when an operation would break a {@code Project} invariant, such as a blank or over-long name.
 *
 * <p>This is a rule violation, not a missing resource: inbound adapters map it to {@code 400}.
 */
public final class InvalidProjectException extends RuntimeException {

    public InvalidProjectException(String message) {
        super(message);
    }
}
