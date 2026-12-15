package com.example.kanban.model;

/**
 * Account role stored on {@code users.role}. It classifies the account itself, not a ticket role: a ticket's
 * reporter, assignee, and tester are relationships to a user (ADR-0021).
 */
public enum UserRole {
    USER,
    ADMIN
}
