package com.example.kanban.model;

/**
 * Ticket type shown on the board and stored by enum name (never ordinal). New tickets default to {@link #TASK}.
 */
public enum TaskType {
    EPIC,
    STORY,
    TASK,
    BUG,
    ENHANCEMENT,
    SUB_TASK
}
