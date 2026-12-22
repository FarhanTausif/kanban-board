package com.example.kanban.exception;

/**
 * Raised when a service rejects input that is syntactically valid but violates a business rule: a blank or
 * over-long title, a negative story point estimate, an unknown assignee, an out-of-range reorder position, or
 * an invalid workflow state list.
 *
 * <p>This is a deliberate alternative to {@link IllegalArgumentException}: the JDK, Spring, and Hibernate also
 * throw {@code IllegalArgumentException} for programming errors, so mapping that type to {@code 400} would
 * report bugs as client mistakes. Only this exception is translated to a bad request, by
 * {@code RestExceptionHandler} and {@code PageExceptionHandler}.
 *
 * <p>{@link #getField()} optionally names the offending service input (for example {@code title} or
 * {@code storyPoints}) so a page controller can attach the message to the matching form field. It is not part
 * of the JSON error payload.
 */
public class InvalidRequestException extends RuntimeException {

    private final String field;

    public InvalidRequestException(String message) {
        this(null, message);
    }

    public InvalidRequestException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
