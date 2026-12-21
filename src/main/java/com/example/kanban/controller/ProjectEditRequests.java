package com.example.kanban.controller;

import com.example.kanban.dto.ProjectEditForm;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.WorkflowStateRequest;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.WorkflowStateInUseException;
import com.example.kanban.service.ProjectService;
import org.springframework.validation.BindingResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Shared page-controller support for the edit-project form: maps it to the service request and applies
 * service update failures back to form fields. State ids arrive as strings from the hidden row inputs; a
 * malformed id is a binding field error on {@code workflowStateIds} rather than an exception thrown from the
 * DTO layer. The prefix is always {@code null} because prefixes are immutable (ADR-0020).
 */
final class ProjectEditRequests {

    static final String INVALID_STATE_ID_MESSAGE = "Workflow state id is invalid.";
    static final String STATE_IN_USE_MESSAGE =
            "A removed workflow state still contains tasks. Move or delete its tasks first.";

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

    /**
     * Calls {@code ProjectService.updateProject} and maps its business failures to form field errors for
     * both the projects page and the board's in-place workflow editor. Returns {@code false} when the form
     * should be re-rendered with the bound errors.
     */
    static boolean updateProject(ProjectService projectService, UUID projectId, ProjectRequest request,
                                 BindingResult binding) {
        try {
            projectService.updateProject(projectId, request);
            return true;
        } catch (InvalidRequestException exception) {
            binding.rejectValue(formField(exception), "invalid", exception.getMessage());
            return false;
        } catch (WorkflowStateInUseException exception) {
            binding.rejectValue("workflowStateNames", "in-use", STATE_IN_USE_MESSAGE);
            return false;
        }
    }

    /**
     * Maps a service validation failure to the form field it belongs to. State-list and any other
     * workflow-related messages attach to the state list; name and prefix messages attach to their own field.
     */
    static String formField(InvalidRequestException exception) {
        String field = exception.getField();
        if ("name".equals(field) || "projectPrefix".equals(field)) {
            return field;
        }
        return "workflowStateNames";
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
