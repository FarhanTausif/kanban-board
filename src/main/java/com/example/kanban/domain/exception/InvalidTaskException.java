package com.example.kanban.domain.exception;

/**
 * Raised when an operation would break a {@code Task} invariant, such as a blank title, a missing priority,
 * or a position below zero.
 *
 * <p>This is a rule violation, not a missing resource: inbound adapters map it to {@code 400}.
 */
public final class InvalidTaskException extends RuntimeException {

    public InvalidTaskException(String message) {
        super(message);
    }
}
