package com.example.kanban.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * HTML form for editing a project. The prefix is displayed read-only and ignored by the service: a prefix is
 * immutable once it owns ticket keys (ADR-0020). Workflow state rows bind as one {@code states} list of row
 * objects, indexed as {@code states[0].id} and {@code states[0].name}: a non-blank id renames or reorders an
 * existing state, and a blank id adds a new state at that position (ADR-0019). Keeping each id beside its name
 * prevents a missing id from shifting onto another row and silently turning a rename into an add.
 *
 * <p>Ids stay strings here: parsing them to UUIDs needs a binding error path, which lives in the controller
 * layer, and the DTO layer does not depend on the exception layer.
 */
public record ProjectEditForm(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 2000, message = "Description must be at most 2000 characters.")
        String description,
        String projectPrefix,
        @Valid
        @NotEmpty(message = "Add at least one workflow state.")
        @Size(max = 20, message = "Add at most 20 workflow states.")
        List<WorkflowStateRow> states) {

    /**
     * One editable workflow state row: the existing state id as a string when editing, or blank when adding.
     */
    public record WorkflowStateRow(
            String id,
            @NotBlank(message = "State name is required.")
            @Size(max = 80, message = "State name must be at most 80 characters.") String name) {
    }

    /**
     * Builds the edit form from the current project representation, preserving each state id beside its name.
     */
    public static ProjectEditForm from(ProjectResponse project) {
        List<WorkflowStateResponse> states = project.workflowStates() == null
                ? List.of()
                : project.workflowStates();
        return new ProjectEditForm(
                project.name(),
                project.description(),
                project.projectPrefix(),
                states.stream()
                        .map(state -> new WorkflowStateRow(state.id().toString(), state.name()))
                        .toList());
    }
}
