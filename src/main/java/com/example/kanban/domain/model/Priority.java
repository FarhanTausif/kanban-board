package com.example.kanban.domain.model;

/**
 * Task priority.
 *
 * <p>Priority is descriptive only: it never participates in ordering or filtering. It must stay in step with
 * the {@code chk_task_priority} database constraint and with the enum names persisted in
 * {@code tasks.priority}.
 *
 * <p>Callers that accept an omitted priority use {@link #DEFAULT}; the domain itself never substitutes one.
 */
public enum Priority {

    LOW,
    MEDIUM,
    HIGH,
    URGENT;

    /** Priority applied when a caller omits the value. */
    public static final Priority DEFAULT = MEDIUM;
}
