package com.example.kanban.controller;

import com.example.kanban.dto.ProjectEditForm;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.WorkflowStateRequest;
import org.springframework.validation.BindingResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Maps the edit-project page form to the service request for both page controllers. State ids arrive as
 * strings from the hidden row inputs; a malformed id is a binding field error on {@code workflowStateIds}
 * rather than an exception thrown from the DTO layer. The prefix is always {@code null} because prefixes are
 * immutable (ADR-0020).
 */
final class ProjectEditRequests {

    static final String INVALID_STATE_ID_MESSAGE = "Workflow state id is invalid.";

    private ProjectEditRequests() {
    }

    static Optional<ProjectRequest> toProjectRequest(BindingResult binding, ProjectEditForm form) {
        List<UUID> stateIds = parseStateIds(binding, form.workflowStateIds(), form.workflowStateNames().size());
        if (stateIds == null) {
            return Optional.empty();
        }
        List<WorkflowStateRequest> states = new ArrayList<>();
        for (int index = 0; index < form.workflowStateNames().size(); index++) {
            states.add(new WorkflowStateRequest(stateIds.get(index), form.workflowStateNames().get(index)));
        }
        return Optional.of(new ProjectRequest(form.name(), form.description(), null, states));
    }

    private static List<UUID> parseStateIds(BindingResult binding, List<String> rawIds, int expectedSize) {
        List<UUID> stateIds = new ArrayList<>();
        for (int index = 0; index < expectedSize; index++) {
            String rawId = rawIds != null && index < rawIds.size() ? rawIds.get(index) : null;
            if (rawId == null || rawId.isBlank()) {
                stateIds.add(null);
                continue;
            }
            try {
                stateIds.add(UUID.fromString(rawId.trim()));
            } catch (IllegalArgumentException invalidId) {
                binding.rejectValue("workflowStateIds", "typeMismatch", INVALID_STATE_ID_MESSAGE);
                return null;
            }
        }
        return stateIds;
    }
}
