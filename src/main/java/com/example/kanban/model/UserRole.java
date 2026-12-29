package com.example.kanban.model;

/**
 * Account role stored on {@code users.role}. It classifies the account itself, not a ticket role: a ticket's
 * reporter, assignee, and tester are relationships to a user (ADR-0021). Administrators and project managers
 * can manage projects; only administrators and project managers (or the project owner) manage membership, and
 * regular users may modify only tickets they created (ADR-0027).
 */
public enum UserRole {
    USER,
    PROJECT_MANAGER,
    ADMIN
}
