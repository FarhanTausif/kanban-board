package com.example.kanban.dto;

import java.util.List;

/**
 * Service input for creating or updating a project. It deliberately has no owner field: the owner is
 * resolved by the service through {@code CurrentUserProvider} (ADR-0016). {@code projectPrefix} is required
 * on create and ignored on update, because a prefix is immutable once it owns ticket keys (ADR-0020).
 *
 * <p>{@code workflowStates} lists the ordered board columns (ADR-0019). On create a null list uses the seven
 * predefined states; a non-null list replaces them. On update a null list leaves the states unchanged; a
 * non-null list renames/reorders states with an id, adds states without one, and removes omitted states.
 */
public record ProjectRequest(String name, String description, String projectPrefix,
                             List<WorkflowStateRequest> workflowStates) {

    public ProjectRequest(String name, String description, String projectPrefix) {
        this(name, description, projectPrefix, null);
    }
}
