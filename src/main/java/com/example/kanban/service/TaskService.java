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
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class TaskService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final Clock clock;

    public TaskService(ProjectRepository projectRepository, TaskRepository taskRepository, Clock clock) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.clock = clock;
    }

    @Transactional
    public CreatedResponse createTask(UUID projectId, TaskRequest request) {
        requireProject(projectId);
        Priority priority = request.priority() == null ? Priority.MEDIUM : request.priority();
        int position = taskRepository.nextPosition(projectId, WorkflowState.BACKLOG);
        Instant now = clock.instant();
        Task task = Task.builder()
                .id(UUID.randomUUID())
                .projectId(projectId)
                .title(Text.required(request.title(), "title"))
                .description(request.description())
                .state(WorkflowState.BACKLOG)
                .priority(priority)
                .position(position)
                .createdAt(now)
                .updatedAt(now)
                .build();
        taskRepository.save(task);
        return new CreatedResponse(task.getId());
    }

    @Transactional(readOnly = true)
    public TaskResponse getTask(UUID projectId, UUID taskId) {
        return toResponse(findTask(projectId, taskId));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listTasks(UUID projectId) {
        return taskRepository.findAllForProject(projectId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public TaskResponse updateTask(UUID projectId, UUID taskId, TaskRequest request) {
        Task task = findTask(projectId, taskId);
        task.setTitle(Text.required(request.title(), "title"));
        task.setDescription(request.description());
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        task.setUpdatedAt(clock.instant());
        taskRepository.save(task);
        return toResponse(task);
    }

    @Transactional
    public void deleteTask(UUID projectId, UUID taskId) {
        taskRepository.delete(findTask(projectId, taskId));
    }

    @Transactional
    public TaskResponse moveTask(UUID projectId, UUID taskId, MoveTaskRequest request) {
        Task task = findTask(projectId, taskId);
        WorkflowState targetState = request.state();
        if (task.getState() == targetState) {
            return toResponse(task);
        }
        task.setState(targetState);
        task.setPosition(taskRepository.nextPosition(projectId, targetState));
        task.setUpdatedAt(clock.instant());
        taskRepository.save(task);
        return toResponse(task);
    }

    @Transactional(readOnly = true)
    public BoardResponse getBoard(UUID projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
        Map<WorkflowState, List<TaskResponse>> columns = new EnumMap<>(WorkflowState.class);
        for (WorkflowState state : WorkflowState.values()) {
            columns.put(state, new ArrayList<>());
        }
        for (Task task : taskRepository.findAllForProject(projectId)) {
            columns.get(task.getState()).add(toResponse(task));
        }
        return new BoardResponse(project.getId(), project.getName(), columns);
    }

    private Task findTask(UUID projectId, UUID taskId) {
        return taskRepository.findByProjectIdAndId(projectId, taskId)
                .orElseThrow(() -> new TaskNotFoundException(projectId, taskId));
    }

    private void requireProject(UUID projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new ProjectNotFoundException(projectId);
        }
    }

    private TaskResponse toResponse(Task task) {
        return new TaskResponse(task.getId(), task.getProjectId(), task.getTitle(), task.getDescription(),
                task.getState(), task.getPriority(), task.getPosition(), task.getUpdatedAt());
    }
}
