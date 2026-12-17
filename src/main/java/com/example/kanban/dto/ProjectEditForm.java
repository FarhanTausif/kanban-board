package com.example.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * HTML form for editing a project. The prefix is displayed read-only and ignored by the service: a prefix is
 * immutable once it owns ticket keys (ADR-0020). {@code workflowStateIds} and {@code workflowStateNames} are
 * aligned row-by-row: a non-blank id renames or reorders an existing state, and a blank id adds a new state at
 * that position (ADR-0019).
 */
public record ProjectEditForm(
        @NotBlank @Size(max = 120) String name,
        String description,
        String projectPrefix,
        List<String> workflowStateIds,
        @NotEmpty(message = "Add at least one workflow state.")
        List<@NotBlank(message = "State name is required.")
             @Size(max = 80, message = "State name must be at most 80 characters.") String> workflowStateNames) {

    /**
     * Builds the edit form from the current project representation, preserving state ids beside state names.
     */
    public static ProjectEditForm from(ProjectResponse project) {
        List<WorkflowStateResponse> states = project.workflowStates() == null
                ? List.of()
                : project.workflowStates();
        return new ProjectEditForm(
                project.name(),
                project.description(),
                project.projectPrefix(),
                states.stream().map(state -> state.id().toString()).toList(),
                states.stream().map(WorkflowStateResponse::name).toList());
    }

    /**
     * Maps this page form to the service request. The prefix is deliberately {@code null}; updates ignore
     * prefixes because they are immutable (ADR-0020).
     */
    public ProjectRequest toProjectRequest() {
        return new ProjectRequest(name, description, null, stateRequests());
    }

    private List<WorkflowStateRequest> stateRequests() {
        List<WorkflowStateRequest> states = new ArrayList<>();
        for (int index = 0; index < workflowStateNames.size(); index++) {
            String rawId = workflowStateIds != null && index < workflowStateIds.size()
                    ? workflowStateIds.get(index)
                    : null;
            UUID stateId = rawId == null || rawId.isBlank() ? null : parseStateId(rawId);
            states.add(new WorkflowStateRequest(stateId, workflowStateNames.get(index)));
        }
        return states;
    }

    private static UUID parseStateId(String value) {
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Workflow state id is invalid.");
        }
    }
}
