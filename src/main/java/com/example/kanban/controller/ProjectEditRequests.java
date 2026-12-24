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
 * service update failures back to form fields. State ids arrive as strings alongside their names from the
 * row inputs; a malformed id is a binding field error on {@code states[i].id} rather than an exception thrown
 * from the DTO layer. The prefix is always {@code null} because prefixes are immutable (ADR-0020).
 */
final class ProjectEditRequests {

    static final String INVALID_STATE_ID_MESSAGE = "Workflow state id is invalid.";
    static final String STATE_IN_USE_MESSAGE =
            "A removed workflow state still contains tasks. Move or delete its tasks first.";

    private ProjectEditRequests() {
    }

    static Optional<ProjectRequest> toProjectRequest(BindingResult binding, ProjectEditForm form) {
        List<WorkflowStateRequest> states = new ArrayList<>();
        List<ProjectEditForm.WorkflowStateRow> rows = form.states();
        for (int index = 0; index < rows.size(); index++) {
            ProjectEditForm.WorkflowStateRow row = rows.get(index);
            UUID stateId;
            try {
                stateId = parseStateId(row.id());
            } catch (IllegalArgumentException invalidId) {
                binding.rejectValue("states[" + index + "].id", "typeMismatch",
                        INVALID_STATE_ID_MESSAGE);
                return Optional.empty();
            }
            states.add(new WorkflowStateRequest(stateId, row.name()));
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
            binding.rejectValue(formField(exception, "states"), "invalid", exception.getMessage());
            return false;
        } catch (WorkflowStateInUseException exception) {
            binding.rejectValue("states", "in-use", STATE_IN_USE_MESSAGE);
            return false;
        }
    }

    /**
     * Maps a service validation failure to the form field it belongs to. Name, description, and prefix
     * messages attach to their own field; workflow-state messages attach to the form's state-list field,
     * which differs between project create ({@code workflowStateNames}) and project edit ({@code states}).
     */
    static String formField(InvalidRequestException exception, String stateListField) {
        String field = exception.getField();
        if ("name".equals(field) || "description".equals(field) || "projectPrefix".equals(field)) {
            return field;
        }
        return stateListField;
    }

    private static UUID parseStateId(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            return null;
        }
        return UUID.fromString(rawId.trim());
    }
}
