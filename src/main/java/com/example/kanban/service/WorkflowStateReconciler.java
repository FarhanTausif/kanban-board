package com.example.kanban.service;

import com.example.kanban.dto.WorkflowStateRequest;
import com.example.kanban.dto.WorkflowStateResponse;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.WorkflowStateInUseException;
import com.example.kanban.exception.WorkflowStateNotFoundException;
import com.example.kanban.model.WorkflowState;
import com.example.kanban.repository.TaskRepository;
import com.example.kanban.repository.WorkflowStateRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Validates and reconciles the ordered workflow-state list of one project (ADR-0019).
 *
 * <p>{@code ProjectService} owns the transaction and the project CRUD orchestration. This reconciler keeps
 * only the workflow-state rules: validate create names, plan an update completely before any entity is
 * mutated, then apply deletes, renames, additions, and reordering inside the caller's transaction.
 */
final class WorkflowStateReconciler {

    /**
     * Service-level input name for the ordered workflow state list; page controllers map it to their own form
     * field so the service never depends on form field names.
     */
    private static final String WORKFLOW_STATES_FIELD = "workflowStates";

    private final WorkflowStateRepository workflowStateRepository;
    private final TaskRepository taskRepository;

    WorkflowStateReconciler(WorkflowStateRepository workflowStateRepository, TaskRepository taskRepository) {
        this.workflowStateRepository = workflowStateRepository;
        this.taskRepository = taskRepository;
    }

    /**
     * Returns the validated, ordered state names for a new project, or the seven defaults when the request
     * omits the list. New projects must carry names only.
     */
    List<String> namesForCreate(List<WorkflowStateRequest> requestedStates) {
        if (requestedStates == null) {
            return WorkflowStateDefaults.NAMES;
        }
        requireValidStateCount(requestedStates);
        List<String> names = new ArrayList<>();
        Set<String> seenNames = new HashSet<>();
        for (WorkflowStateRequest requested : requestedStates) {
            if (requested == null) {
                throw new InvalidRequestException(WORKFLOW_STATES_FIELD,
                        "workflow state entry must not be null");
            }
            if (requested.id() != null) {
                throw new InvalidRequestException(WORKFLOW_STATES_FIELD,
                        "new project workflow states must not have an id");
            }
            names.add(uniqueStateName(requested.name(), seenNames));
        }
        return names;
    }

    /**
     * Validates an update state list completely before any entity is mutated. Existing states are matched
     * through a project-scoped map, so a state id from another project behaves like a missing state.
     */
    Plan planUpdate(UUID projectId, List<WorkflowStateRequest> requestedStates) {
        requireValidStateCount(requestedStates);
        Map<UUID, WorkflowState> existingById = new HashMap<>();
        for (WorkflowState state : workflowStateRepository.findByProjectIdOrderByPositionAsc(projectId)) {
            existingById.put(state.getId(), state);
        }
        List<StateEntry> entries = new ArrayList<>();
        Set<UUID> seenIds = new HashSet<>();
        Set<String> seenNames = new HashSet<>();
        for (int position = 0; position < requestedStates.size(); position++) {
            WorkflowStateRequest requested = requestedStates.get(position);
            if (requested == null) {
                throw new InvalidRequestException(WORKFLOW_STATES_FIELD,
                        "workflow state entry must not be null");
            }
            String name = uniqueStateName(requested.name(), seenNames);
            UUID stateId = requested.id();
            WorkflowState existing = null;
            if (stateId != null) {
                if (!seenIds.add(stateId)) {
                    throw new InvalidRequestException(WORKFLOW_STATES_FIELD,
                            "workflow state ids must be unique");
                }
                existing = existingById.get(stateId);
                if (existing == null) {
                    throw new WorkflowStateNotFoundException(projectId, stateId);
                }
            }
            entries.add(new StateEntry(existing, name, position));
        }
        List<WorkflowState> removed = existingById.values().stream()
                .filter(state -> !seenIds.contains(state.getId()))
                .toList();
        for (WorkflowState state : removed) {
            if (taskRepository.existsByProjectIdAndStateId(projectId, state.getId())) {
                throw new WorkflowStateInUseException(projectId, state.getId());
            }
        }
        return new Plan(projectId, entries, removed);
    }

    /**
     * Applies a previously validated plan. Deletes run first and renames run through unique temporary names
     * so a swap (A<->B) or reuse of a removed state's name cannot trip the non-deferrable case-insensitive
     * unique index mid-flush.
     */
    List<WorkflowStateResponse> apply(Plan plan) {
        if (!plan.removed.isEmpty()) {
            workflowStateRepository.deleteAll(plan.removed);
            workflowStateRepository.flush();
        }
        boolean hasRename = false;
        for (StateEntry entry : plan.entries) {
            if (entry.existing() != null && !entry.existing().getName().equals(entry.name())) {
                entry.existing().setName(temporaryStateName());
                hasRename = true;
            }
        }
        if (hasRename) {
            workflowStateRepository.flush();
        }
        List<WorkflowState> ordered = new ArrayList<>();
        for (StateEntry entry : plan.entries) {
            WorkflowState state = entry.existing();
            if (state == null) {
                state = new WorkflowState(plan.projectId, entry.name(), entry.position());
            } else {
                boolean nameChanged = !state.getName().equals(entry.name());
                boolean positionChanged = state.getPosition() != entry.position();
                if (nameChanged) {
                    state.setName(entry.name());
                }
                if (positionChanged) {
                    state.setPosition(entry.position());
                }
                if (nameChanged || positionChanged) {
                    state.touch();
                }
            }
            ordered.add(state);
        }
        workflowStateRepository.saveAllAndFlush(ordered);
        return ordered.stream().map(WorkflowStateReconciler::toStateResponse).toList();
    }

    List<WorkflowStateResponse> listResponses(UUID projectId) {
        return workflowStateRepository.findByProjectIdOrderByPositionAsc(projectId).stream()
                .map(WorkflowStateReconciler::toStateResponse)
                .toList();
    }

    private static void requireValidStateCount(List<WorkflowStateRequest> states) {
        if (states.isEmpty()) {
            throw new InvalidRequestException(WORKFLOW_STATES_FIELD,
                    "a project must have at least one workflow state");
        }
        if (states.size() > WorkflowState.MAX_STATES_PER_PROJECT) {
            throw new InvalidRequestException(WORKFLOW_STATES_FIELD,
                    "a project must have at most " + WorkflowState.MAX_STATES_PER_PROJECT
                            + " workflow states");
        }
    }

    private static String uniqueStateName(String value, Set<String> seenNames) {
        String name = TextValidation.requireMaxLength(value, "workflow state name",
                WorkflowState.MAX_NAME_LENGTH);
        if (!seenNames.add(name.toLowerCase(Locale.ROOT))) {
            throw new InvalidRequestException(WORKFLOW_STATES_FIELD,
                    "workflow state names must be unique: " + name);
        }
        return name;
    }

    private static String temporaryStateName() {
        return "__renaming_" + UUID.randomUUID();
    }

    private static WorkflowStateResponse toStateResponse(WorkflowState state) {
        return new WorkflowStateResponse(state.getId(), state.getName(), state.getPosition());
    }

    /**
     * An opaque validated update plan; {@code ProjectService} holds it between its project validation/save
     * and the state apply step without inspecting its entries.
     */
    static final class Plan {

        private final UUID projectId;
        private final List<StateEntry> entries;
        private final List<WorkflowState> removed;

        private Plan(UUID projectId, List<StateEntry> entries, List<WorkflowState> removed) {
            this.projectId = projectId;
            this.entries = List.copyOf(entries);
            this.removed = List.copyOf(removed);
        }
    }

    private record StateEntry(WorkflowState existing, String name, int position) {
    }
}
