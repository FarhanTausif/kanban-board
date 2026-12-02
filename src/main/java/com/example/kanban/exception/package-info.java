/**
 * Expected application exceptions such as a missing project or task.
 *
 * <p>Exceptions depend on the JDK only. Services throw them; the scoped controller advices map them to a
 * {@code 404} page or an RFC 9457 {@code ProblemDetail}.
 */
package com.example.kanban.exception;
