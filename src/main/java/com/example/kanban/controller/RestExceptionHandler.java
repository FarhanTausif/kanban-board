package com.example.kanban.controller;

import com.example.kanban.exception.ForbiddenOperationException;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.ProjectMemberNotFoundException;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.ProjectPrefixAlreadyUsedException;
import com.example.kanban.exception.TaskNotFoundException;
import com.example.kanban.exception.WorkflowStateInUseException;
import com.example.kanban.exception.WorkflowStateNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.util.List;
import java.util.Map;

/**
 * RFC 9457 errors for the JSON API.
 *
 * <p>Scoped with {@code assignableTypes} because page and REST controllers share the {@code controller}
 * package; {@code basePackages} could not tell them apart. Framework-level failures such as an unsupported
 * media type or a non-UUID path segment are left to Spring's own {@code ProblemDetail} handling.
 *
 * <p>Ordered first so this advice wins over Spring Boot's general {@code ProblemDetailsExceptionHandler} for
 * the exceptions it declares; those that it does not declare still fall through to Boot.
 *
 * <p>Only {@link InvalidRequestException} is treated as a client validation failure. A bare
 * {@code IllegalArgumentException} from the JDK, Spring, or Hibernate is not caught and surfaces as a server
 * error instead of masquerading as a 400.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = {ProjectController.class, TaskController.class, BoardController.class,
        UserController.class})
public class RestExceptionHandler {

    private static final String ERROR_TYPE_BASE = "https://kanban.example/errors/";

    @ExceptionHandler({ProjectNotFoundException.class, TaskNotFoundException.class,
            WorkflowStateNotFoundException.class, ProjectMemberNotFoundException.class})
    public ProblemDetail handleNotFound(RuntimeException exception, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, "not-found", exception.getMessage(), request);
    }

    @ExceptionHandler(ForbiddenOperationException.class)
    public ProblemDetail handleForbidden(ForbiddenOperationException exception, HttpServletRequest request) {
        return problem(HttpStatus.FORBIDDEN, "forbidden", exception.getMessage(), request);
    }

    @ExceptionHandler({ProjectPrefixAlreadyUsedException.class, WorkflowStateInUseException.class})
    public ProblemDetail handleConflict(RuntimeException exception, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "conflict", exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ProblemDetail handleInvalidInput(InvalidRequestException exception, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "validation", exception.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleInvalidBody(MethodArgumentNotValidException exception,
                                           HttpServletRequest request) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "validation",
                "The request body is invalid.", request);
        List<Map<String, String>> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(RestExceptionHandler::toFieldError)
                .toList();
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadableBody(HttpMessageNotReadableException exception,
                                              HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "malformed-request",
                "The request body is missing or malformed.", request);
    }

    private static Map<String, String> toFieldError(FieldError fieldError) {
        String message = fieldError.getDefaultMessage();
        return Map.of("field", fieldError.getField(),
                "message", message == null ? "is invalid" : message);
    }

    private static ProblemDetail problem(HttpStatus status, String type, String detail,
                                         HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(ERROR_TYPE_BASE + type));
        problem.setInstance(URI.create(request.getRequestURI()));
        return problem;
    }
}
