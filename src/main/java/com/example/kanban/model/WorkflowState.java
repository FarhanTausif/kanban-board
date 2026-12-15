package com.example.kanban.model;

/**
 * The four legacy workflow columns every project board has, in display order.
 *
 * <p>Temporary bridge for the V5 expand phase: {@link #defaultStateName()} maps each value to the matching
 * per-project {@code workflow_states} row while tasks dual-write the enum and the state id. The enum is
 * removed in the V6 switch (ADR-0019).
 */
public enum WorkflowState {
    BACKLOG,
    IN_PROGRESS,
    REVIEW,
    DONE;

    /**
     * The predefined per-project state name this legacy enum value maps to during the expand phase.
     */
    public String defaultStateName() {
        return switch (this) {
            case BACKLOG -> "Backlog";
            case IN_PROGRESS -> "In Progress";
            case REVIEW -> "Review";
            case DONE -> "Done";
        };
    }
}
