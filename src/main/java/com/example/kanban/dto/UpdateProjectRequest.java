package com.example.kanban.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * JSON body for {@code PUT /api/v1/projects/{projectId}}. A project prefix is immutable, so the update body
 * carries none. An omitted {@code workflowStates} leaves the ordered columns unchanged; when present it must
 * contain at least one entry: entries with an id rename/reorder existing states, entries without an id add
 * states, and omitted states are removed unless tasks still reference them (ADR-0019).
 */
public record UpdateProjectRequest(@NotBlank @Size(max = 120) String name,
                                   @Size(max = 2000) String description,
                                   @Valid @Size(min = 1, max = 20) List<WorkflowStateInput> workflowStates) {

    public ProjectRequest toProjectRequest() {
        List<WorkflowStateRequest> states = workflowStates == null ? null : workflowStates.stream()
                .map(state -> state == null ? null : new WorkflowStateRequest(state.id(), state.name()))
                .toList();
        return new ProjectRequest(name, description, null, states);
    }
}
