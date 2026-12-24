package com.example.kanban.exception;

/**
 * Raised when an authenticated account is not allowed to perform an account-management operation, such as a
 * non-admin calling admin methods or an admin disabling or demoting themselves.
 */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
