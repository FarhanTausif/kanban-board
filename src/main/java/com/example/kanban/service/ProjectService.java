package com.example.kanban.service;

import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.ProjectResponse;
import com.example.kanban.dto.ProjectSummaryResponse;
import com.example.kanban.dto.WorkflowStateResponse;
import com.example.kanban.exception.ProjectPrefixAlreadyUsedException;
import com.example.kanban.model.Project;
import com.example.kanban.repository.ProjectMemberRepository;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.TaskRepository;
import com.example.kanban.repository.WorkflowStateRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ProjectService {

    /**
     * Name of the unique constraint on {@code projects.project_prefix} (V4). A concurrent create can pass the
     * pre-check and still hit this constraint, so the violation is translated back into a duplicate-prefix
     * conflict.
     */
    private static final String PROJECT_PREFIX_CONSTRAINT = "uq_projects_project_prefix";

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final WorkflowStateRepository workflowStateRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final WorkflowStateReconciler workflowStateReconciler;
    private final ProjectAccessPolicy accessPolicy;

    public ProjectService(ProjectRepository projectRepository, TaskRepository taskRepository,
                          WorkflowStateRepository workflowStateRepository,
                          ProjectMemberRepository projectMemberRepository,
                          CurrentUserProvider currentUserProvider) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.workflowStateRepository = workflowStateRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.workflowStateReconciler = new WorkflowStateReconciler(workflowStateRepository, taskRepository);
        this.accessPolicy = new ProjectAccessPolicy(projectRepository, projectMemberRepository,
                currentUserProvider);
    }

    @Transactional
    public CreatedResponse createProject(ProjectRequest request) {
        accessPolicy.requireCanCreateProject();
        String projectPrefix = TextValidation.requireProjectPrefix(request.projectPrefix());
        String name = TextValidation.requireMaxLength(request.name(), "name", Project.MAX_NAME_LENGTH);
        String description = TextValidation.requireOptionalMaxLength(request.description(), "description",
                Project.MAX_DESCRIPTION_LENGTH);
        List<String> stateNames = workflowStateReconciler.namesForCreate(request.workflowStates());
        if (projectRepository.existsByProjectPrefix(projectPrefix)) {
            throw new ProjectPrefixAlreadyUsedException(projectPrefix);
        }
        Project project = new Project(
                accessPolicy.currentUserId(),
                projectPrefix,
                name,
                description);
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
        Project project = accessPolicy.requireAccessibleProject(projectId);
        return toResponse(project, workflowStateReconciler.listResponses(projectId));
    }

    @Transactional
    public ProjectResponse updateProject(UUID projectId, ProjectRequest request) {
        Project project = accessPolicy.requireAccessibleProject(projectId);
        accessPolicy.requireCanManageProject();
        String name = TextValidation.requireMaxLength(request.name(), "name", Project.MAX_NAME_LENGTH);
        String description = TextValidation.requireOptionalMaxLength(request.description(), "description",
                Project.MAX_DESCRIPTION_LENGTH);
        WorkflowStateReconciler.Plan statePlan = request.workflowStates() == null
                ? null
                : workflowStateReconciler.planUpdate(projectId, request.workflowStates());
        project.setName(name);
        project.setDescription(description);
        project.touch();
        projectRepository.save(project);
        List<WorkflowStateResponse> states = statePlan == null
                ? workflowStateReconciler.listResponses(projectId)
                : workflowStateReconciler.apply(statePlan);
        return toResponse(project, states);
    }

    @Transactional
    public void deleteProject(UUID projectId) {
        Project project = accessPolicy.requireAccessibleProject(projectId);
        accessPolicy.requireCanManageProject();
        taskRepository.deleteByProjectId(projectId);
        workflowStateRepository.deleteByProjectId(projectId);
        projectMemberRepository.deleteByProjectId(projectId);
        projectRepository.delete(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectSummaryResponse> listProjects() {
        List<Project> projects = accessPolicy.isAdmin()
                ? projectRepository.findAllOrderedByName()
                : projectRepository.findAccessibleOrderedByUser(accessPolicy.currentUserId());
        if (projects.isEmpty()) {
            return List.of();
        }
        List<UUID> projectIds = projects.stream().map(Project::getId).toList();
        Map<UUID, Long> taskCounts = taskRepository.countByProjectIds(projectIds).stream()
                .collect(Collectors.toMap(TaskRepository.ProjectTaskCount::getProjectId,
                        TaskRepository.ProjectTaskCount::getTotal));
        return projects.stream()
                .map(project -> new ProjectSummaryResponse(
                        project.getId(),
                        project.getProjectPrefix(),
                        project.getName(),
                        project.getDescription(),
                        taskCounts.getOrDefault(project.getId(), 0L),
                        project.getUpdatedAt()))
                .toList();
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

    private ProjectResponse toResponse(Project project, List<WorkflowStateResponse> workflowStates) {
        return new ProjectResponse(project.getId(), project.getProjectPrefix(), project.getName(),
                project.getDescription(), project.getCreatedAt(), project.getUpdatedAt(), workflowStates);
    }
}
