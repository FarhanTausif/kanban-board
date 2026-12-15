package com.example.kanban.service;

import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.ProjectResponse;
import com.example.kanban.dto.ProjectSummaryResponse;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.ProjectPrefixAlreadyUsedException;
import com.example.kanban.model.Project;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.TaskRepository;
import com.example.kanban.repository.WorkflowStateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ProjectService {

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
        if (projectRepository.existsByProjectPrefix(projectPrefix)) {
            throw new ProjectPrefixAlreadyUsedException(projectPrefix);
        }
        Project project = new Project(
                currentUserProvider.currentUserId(),
                projectPrefix,
                TextValidation.requireNonBlank(request.name(), "name"),
                request.description());
        Project saved = projectRepository.saveAndFlush(project);
        workflowStateRepository.saveAll(WorkflowStateDefaults.forProject(saved.getId()));
        return new CreatedResponse(saved.getId());
    }

    public ProjectResponse getProject(UUID projectId) {
        return toResponse(findProject(projectId));
    }

    @Transactional
    public ProjectResponse updateProject(UUID projectId, ProjectRequest request) {
        Project project = findProject(projectId);
        project.setName(TextValidation.requireNonBlank(request.name(), "name"));
        project.setDescription(request.description());
        project.touch();
        projectRepository.save(project);
        return toResponse(project);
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

    private Project findProject(UUID projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
    }

    private ProjectResponse toResponse(Project project) {
        return new ProjectResponse(project.getId(), project.getProjectPrefix(), project.getName(),
                project.getDescription(), project.getCreatedAt(), project.getUpdatedAt());
    }
}
