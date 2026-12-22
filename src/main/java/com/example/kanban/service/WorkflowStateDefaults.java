package com.example.kanban.service;

import com.example.kanban.model.WorkflowState;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * The seven ordered columns every new project starts with unless the create request supplies explicit
 * states (ADR-0019). Existing projects are back-filled by {@code V5}; new projects receive these rows from
 * {@code ProjectService}.
 */
public final class WorkflowStateDefaults {

    /**
     * The single source of truth for the seven default column names, shared by new-project creation and the
     * create-project page form.
     */
    public static final List<String> NAMES = List.of(
            "Backlog", "To Do", "In Progress", "Review", "Verification", "Blocked", "Done");

    private WorkflowStateDefaults() {
    }

    static List<WorkflowState> forProject(UUID projectId) {
        return forProject(projectId, NAMES);
    }

    static List<WorkflowState> forProject(UUID projectId, List<String> names) {
        return IntStream.range(0, names.size())
                .mapToObj(position -> new WorkflowState(projectId, names.get(position), position))
                .toList();
    }
}
