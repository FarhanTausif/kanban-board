package com.example.kanban.controller;

import com.example.kanban.exception.AccountNotFoundException;
import com.example.kanban.exception.DuplicateAccountException;
import com.example.kanban.exception.ForbiddenOperationException;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.ProjectMemberNotFoundException;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.TaskNotFoundException;
import com.example.kanban.exception.WorkflowStateNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * HTML errors for the page controllers only.
 *
 * <p>Scoped with {@code assignableTypes} because page and REST controllers share the {@code controller}
 * package; {@code basePackages} cannot tell them apart and an unscoped advice would answer a browser with
 * JSON. Field validation is handled by {@code BindingResult}, not here.
 *
 * <p>Ordered first so its handlers win over Spring Boot's general {@code ProblemDetailsExceptionHandler},
 * which would otherwise answer a page request with {@code application/problem+json}.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@ControllerAdvice(assignableTypes = {ProjectPageController.class, BoardPageController.class,
        AuthPageController.class, AccountPageController.class, AdminPageController.class})
public class PageExceptionHandler {

    @ExceptionHandler({ProjectNotFoundException.class, TaskNotFoundException.class,
            WorkflowStateNotFoundException.class, AccountNotFoundException.class,
            ProjectMemberNotFoundException.class})
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound() {
        return "error/404";
    }

    @ExceptionHandler(ForbiddenOperationException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String forbidden() {
        return "error/403";
    }

    @ExceptionHandler(DuplicateAccountException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String conflict() {
        return "error/409";
    }

    @ExceptionHandler({BindException.class, MethodArgumentTypeMismatchException.class,
            InvalidRequestException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String badRequest() {
        return "error/400";
    }
}
