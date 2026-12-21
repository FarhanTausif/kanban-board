package com.example.kanban.service;

import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.ProjectResponse;
import com.example.kanban.dto.ProjectSummaryResponse;
import com.example.kanban.dto.WorkflowStateRequest;
import com.example.kanban.dto.WorkflowStateResponse;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.ProjectPrefixAlreadyUsedException;
import com.example.kanban.exception.WorkflowStateInUseException;
import com.example.kanban.exception.WorkflowStateNotFoundException;
import com.example.kanban.model.Project;
import com.example.kanban.model.WorkflowState;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.TaskRepository;
import com.example.kanban.repository.WorkflowStateRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ProjectService {

    /**
     * Service-level input name for the ordered workflow state list; page controllers map it to their own form
     * field so the service never depends on form field names.
     */
    private static final String WORKFLOW_STATES_FIELD = "workflowStates";

    /**
     * Name of the unique constraint on {@code projects.project_prefix} (V4). A concurrent create can pass the
     * pre-check and still hit this constraint, so the violation is translated back into a duplicate-prefix
     * conflict.
     */
    private static final String PROJECT_PREFIX_CONSTRAINT = "uq_projects_project_prefix";

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final WorkflowStateRepository workflowStateRepository;
    private final CurrentUserProvider currentUserProvider;

    public ProjectService(ProjectRepository projectRepository, TaskRepository taskRepository,
                          WorkflowStateRepository workflowStateRepository,
                          CurrentUserProvider currentUserProvider) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.workflowStateRepository = workflowStateRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @Transactional
    public CreatedResponse createProject(ProjectRequest request) {
        String projectPrefix = TextValidation.requireProjectPrefix(request.projectPrefix());
        String name = TextValidation.requireNonBlank(request.name(), "name");
        List<String> stateNames = stateNamesForCreate(request.workflowStates());
        if (projectRepository.existsByProjectPrefix(projectPrefix)) {
            throw new ProjectPrefixAlreadyUsedException(projectPrefix);
        }
        Project project = new Project(
                currentUserProvider.currentUserId(),
                projectPrefix,
                name,
                request.description());
        Project saved;
        try {
            saved = projectRepository.saveAndFlush(project);
        } catch (DataIntegrityViolationException exception) {
            if (isProjectPrefixConstraintViolation(exception)) {
                throw new ProjectPrefixAlreadyUsedException(projectPrefix, exception);
            }
            throw exception;
        }
        workflowStateRepository.saveAll(WorkflowStateDefaults.forProject(saved.getId(), stateNames));
        return new CreatedResponse(saved.getId());
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProject(UUID projectId) {
        Project project = findProject(projectId);
        return toResponse(project, workflowStateResponses(projectId));
    }

    @Transactional
    public ProjectResponse updateProject(UUID projectId, ProjectRequest request) {
        Project project = findProject(projectId);
        String name = TextValidation.requireNonBlank(request.name(), "name");
        WorkflowStatePlan statePlan = request.workflowStates() == null
                ? null
                : planWorkflowStateUpdate(projectId, request.workflowStates());
        project.setName(name);
        project.setDescription(request.description());
        project.touch();
        projectRepository.save(project);
        List<WorkflowStateResponse> states = statePlan == null
                ? workflowStateResponses(projectId)
                : applyWorkflowStateUpdate(projectId, statePlan);
        return toResponse(project, states);
    }

    @Transactional
    public void deleteProject(UUID projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new ProjectNotFoundException(projectId);
        }
        taskRepository.deleteByProjectId(projectId);
        workflowStateRepository.deleteByProjectId(projectId);
        projectRepository.deleteById(projectId);
    }

    @Transactional(readOnly = true)
    public List<ProjectSummaryResponse> listProjects() {
        Map<UUID, Long> taskCounts = taskRepository.countByProject().stream()
                .collect(Collectors.toMap(TaskRepository.ProjectTaskCount::getProjectId,
                        TaskRepository.ProjectTaskCount::getTotal));
        return projectRepository.findAllOrderedByName().stream()
                .map(project -> new ProjectSummaryResponse(
                        project.getId(),
                        project.getProjectPrefix(),
                        project.getName(),
                        project.getDescription(),
                        taskCounts.getOrDefault(project.getId(), 0L),
                        project.getUpdatedAt()))
                .toList();
    }

    private List<String> stateNamesForCreate(List<WorkflowStateRequest> requestedStates) {
        if (requestedStates == null) {
            return WorkflowStateDefaults.NAMES;
        }
        requireAtLeastOneState(requestedStates);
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
    private WorkflowStatePlan planWorkflowStateUpdate(UUID projectId,
                                                      List<WorkflowStateRequest> requestedStates) {
        requireAtLeastOneState(requestedStates);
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
        return new WorkflowStatePlan(entries, removed);
    }

    private List<WorkflowStateResponse> applyWorkflowStateUpdate(UUID projectId, WorkflowStatePlan plan) {
        if (!plan.removed().isEmpty()) {
            workflowStateRepository.deleteAll(plan.removed());
            workflowStateRepository.flush();
        }
        // Renames run through unique temporary names so a swap (A<->B) or reuse of a removed state's name
        // cannot trip the non-deferrable case-insensitive unique index mid-flush.
        boolean hasRename = false;
        for (StateEntry entry : plan.entries()) {
            if (entry.existing() != null && !entry.existing().getName().equals(entry.name())) {
                entry.existing().setName(temporaryStateName());
                hasRename = true;
            }
        }
        if (hasRename) {
            workflowStateRepository.flush();
        }
        List<WorkflowState> ordered = new ArrayList<>();
        for (StateEntry entry : plan.entries()) {
            WorkflowState state = entry.existing();
            if (state == null) {
                state = new WorkflowState(projectId, entry.name(), entry.position());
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
        return ordered.stream().map(ProjectService::toStateResponse).toList();
    }

    private List<WorkflowStateResponse> workflowStateResponses(UUID projectId) {
        return workflowStateRepository.findByProjectIdOrderByPositionAsc(projectId).stream()
                .map(ProjectService::toStateResponse)
                .toList();
    }

    private static void requireAtLeastOneState(List<WorkflowStateRequest> states) {
        if (states.isEmpty()) {
            throw new InvalidRequestException(WORKFLOW_STATES_FIELD,
                    "a project must have at least one workflow state");
        }
    }

    private static String uniqueStateName(String value, Set<String> seenNames) {
        String name = TextValidation.requireNonBlank(value, "workflow state name");
        if (name.length() > WorkflowState.MAX_NAME_LENGTH) {
            throw new InvalidRequestException(WORKFLOW_STATES_FIELD,
                    "workflow state name must be at most " + WorkflowState.MAX_NAME_LENGTH + " characters");
        }
        if (!seenNames.add(name.toLowerCase(Locale.ROOT))) {
            throw new InvalidRequestException(WORKFLOW_STATES_FIELD,
                    "workflow state names must be unique: " + name);
        }
        return name;
    }

    private static String temporaryStateName() {
        return "__renaming_" + UUID.randomUUID();
    }

    /**
     * The pre-check in {@link #createProject} is a fast path, not a guarantee: two concurrent creates with
     * the same prefix can both pass it, and the loser then violates {@code uq_projects_project_prefix}. Only
     * that constraint becomes a duplicate-prefix conflict; other integrity failures (for example a missing
     * owner row) remain server errors.
     */
    private static boolean isProjectPrefixConstraintViolation(DataIntegrityViolationException exception) {
        Throwable cause = exception;
        while (cause != null) {
            String message = cause.getMessage();
            if (message != null && message.contains(PROJECT_PREFIX_CONSTRAINT)) {
                return true;
            }
            Throwable next = cause.getCause();
            if (next == cause) {
                return false;
            }
            cause = next;
        }
        return false;
    }

    private Project findProject(UUID projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
    }

    private static WorkflowStateResponse toStateResponse(WorkflowState state) {
        return new WorkflowStateResponse(state.getId(), state.getName(), state.getPosition());
    }

    private ProjectResponse toResponse(Project project, List<WorkflowStateResponse> workflowStates) {
        return new ProjectResponse(project.getId(), project.getProjectPrefix(), project.getName(),
                project.getDescription(), project.getCreatedAt(), project.getUpdatedAt(), workflowStates);
    }

    private record StateEntry(WorkflowState existing, String name, int position) {
    }

    private record WorkflowStatePlan(List<StateEntry> entries, List<WorkflowState> removed) {
    }
}
