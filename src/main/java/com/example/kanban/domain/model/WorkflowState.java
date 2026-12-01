package com.example.kanban.domain.model;

/**
 * The four workflow states shared by every project board.
 *
 * <p>The declaration order is the board column order. It must stay in step with the
 * {@code chk_task_state} database constraint and with the enum names persisted in the {@code tasks.state}
 * column.
 */
public enum WorkflowState {

    BACKLOG,
    IN_PROGRESS,
    REVIEW,
    DONE
}
