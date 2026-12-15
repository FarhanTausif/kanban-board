package com.example.kanban.service;

import com.example.kanban.dto.BoardResponse;
import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.MoveTaskRequest;
import com.example.kanban.dto.TaskRequest;
import com.example.kanban.dto.TaskResponse;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.TaskNotFoundException;
import com.example.kanban.model.Priority;
import com.example.kanban.model.Project;
import com.example.kanban.model.Task;
import com.example.kanban.model.WorkflowState;
import com.example.kanban.model.WorkflowStateDefinition;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.TaskRepository;
import com.example.kanban.repository.WorkflowStateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class TaskService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final WorkflowStateRepository workflowStateRepository;

    public TaskService(ProjectRepository projectRepository, TaskRepository taskRepository,
                       WorkflowStateRepository workflowStateRepository) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.workflowStateRepository = workflowStateRepository;
    }

    /**
     * Creates a task at the end of {@code BACKLOG} and allocates the next project-local ticket number. The
     * project row is locked for the allocation, so concurrent creates in one project cannot share a number;
     * the unique constraint is the final safety net (ADR-0020).
     */
    @Transactional
    public CreatedResponse createTask(UUID projectId, TaskRequest request) {
        Project project = projectRepository.findByIdForUpdate(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
        WorkflowStateDefinition backlog = findState(projectId, WorkflowState.BACKLOG);
        Priority priority = request.priority() == null ? Priority.MEDIUM : request.priority();
        int position = taskRepository.nextPosition(projectId, WorkflowState.BACKLOG);
        long ticketNumber = project.nextTicketNumber();
        Task task = Task.builder()
                .projectId(projectId)
                .ticketNumber(ticketNumber)
                .title(TextValidation.requireNonBlank(request.title(), "title"))
                .description(request.description())
                .state(WorkflowState.BACKLOG)
                .stateId(backlog.getId())
                .priority(priority)
                .position(position)
                .build();
        Task saved = taskRepository.save(task);
        return new CreatedResponse(saved.getId());
    }

    @Transactional(readOnly = true)
    public TaskResponse getTask(UUID projectId, UUID taskId) {
        Task task = findTask(projectId, taskId);
        return toResponse(task, findProject(projectId));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listTasks(UUID projectId) {
        Project project = findProject(projectId);
        return taskRepository.findAllForProject(projectId).stream()
                .map(task -> toResponse(task, project))
                .toList();
    }

    @Transactional
    public TaskResponse updateTask(UUID projectId, UUID taskId, TaskRequest request) {
        Task task = findTask(projectId, taskId);
        Project project = findProject(projectId);
        task.setTitle(TextValidation.requireNonBlank(request.title(), "title"));
        task.setDescription(request.description());
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        task.touch();
        taskRepository.save(task);
        return toResponse(task, project);
    }

    @Transactional
    public void deleteTask(UUID projectId, UUID taskId) {
        taskRepository.delete(findTask(projectId, taskId));
    }

    @Transactional
    public TaskResponse moveTask(UUID projectId, UUID taskId, MoveTaskRequest request) {
        Task task = findTask(projectId, taskId);
        Project project = findProject(projectId);
        WorkflowState targetState = request.state();
        if (task.getState() == targetState) {
            return toResponse(task, project);
        }
        WorkflowStateDefinition target = findState(projectId, targetState);
        // Read the destination position before mutating the task: Hibernate flushes pending changes before a
        // JPQL query, so changing the state first would make this task count itself in the target column.
        int position = taskRepository.nextPosition(projectId, targetState);
        task.setState(targetState);
        task.setStateId(target.getId());
        task.setPosition(position);
        task.touch();
        taskRepository.save(task);
        return toResponse(task, project);
    }

    @Transactional(readOnly = true)
    public BoardResponse getBoard(UUID projectId) {
        Project project = findProject(projectId);
        Map<WorkflowState, List<TaskResponse>> columns = new EnumMap<>(WorkflowState.class);
        for (WorkflowState state : WorkflowState.values()) {
            columns.put(state, new ArrayList<>());
        }
        for (Task task : taskRepository.findAllForProject(projectId)) {
            columns.get(task.getState()).add(toResponse(task, project));
        }
        return new BoardResponse(project.getId(), project.getProjectPrefix(), project.getName(), columns);
    }

    private Task findTask(UUID projectId, UUID taskId) {
        return taskRepository.findByProjectIdAndId(projectId, taskId)
                .orElseThrow(() -> new TaskNotFoundException(projectId, taskId));
    }

    private Project findProject(UUID projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
    }

    private WorkflowStateDefinition findState(UUID projectId, WorkflowState state) {
        return workflowStateRepository
                .findByProjectIdAndNameIgnoreCase(projectId, state.defaultStateName())
                .orElseThrow(() -> new IllegalStateException(
                        "Project " + projectId + " has no workflow state " + state.defaultStateName()));
    }

    private TaskResponse toResponse(Task task, Project project) {
        return new TaskResponse(task.getId(), task.getProjectId(), task.getTicketNumber(),
                ticketKey(project, task), task.getTitle(), task.getDescription(), task.getState(),
                task.getPriority(), task.getPosition(), task.getUpdatedAt());
    }

    private static String ticketKey(Project project, Task task) {
        return project.getProjectPrefix() + "-" + task.getTicketNumber();
    }
}
