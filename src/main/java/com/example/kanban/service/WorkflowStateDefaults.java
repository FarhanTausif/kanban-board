package com.example.kanban.service;

import com.example.kanban.model.WorkflowStateDefinition;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * The seven ordered columns every new project starts with (ADR-0019). Existing projects are back-filled by
 * {@code V5}; new projects receive these rows from {@code ProjectService}.
 */
final class WorkflowStateDefaults {

    static final List<String> NAMES = List.of(
            "Backlog", "To Do", "In Progress", "Review", "Verification", "Blocked", "Done");

    private WorkflowStateDefaults() {
    }

    static List<WorkflowStateDefinition> forProject(UUID projectId) {
        return IntStream.range(0, NAMES.size())
                .mapToObj(position -> new WorkflowStateDefinition(projectId, NAMES.get(position), position))
                .toList();
    }
}
