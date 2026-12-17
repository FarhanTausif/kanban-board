package com.example.kanban.controller;

import com.example.kanban.dto.CreateTaskRequest;
import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.MoveTaskRequest;
import com.example.kanban.dto.ReorderTaskRequest;
import com.example.kanban.dto.TaskResponse;
import com.example.kanban.dto.UpdateTaskRequest;
import com.example.kanban.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * JSON resource for one project's tasks under {@code /api/v1/projects/{projectId}/tasks}. Every route carries the
 * project id, so a task id from another project is indistinguishable from a missing one.
 */
@RestController
@RequestMapping("/api/v1/projects/{projectId}/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public List<TaskResponse> listTasks(@PathVariable UUID projectId) {
        return taskService.listTasks(projectId);
    }

    @PostMapping
    public ResponseEntity<CreatedResponse> createTask(@PathVariable UUID projectId,
                                                      @Valid @RequestBody CreateTaskRequest request) {
        CreatedResponse created = taskService.createTask(projectId, request.toTaskRequest());
        return ResponseEntity.created(locationOf(created.id())).body(created);
    }

    @GetMapping("/{taskId}")
    public TaskResponse getTask(@PathVariable UUID projectId, @PathVariable UUID taskId) {
        return taskService.getTask(projectId, taskId);
    }

    @PutMapping("/{taskId}")
    public TaskResponse updateTask(@PathVariable UUID projectId, @PathVariable UUID taskId,
                                   @Valid @RequestBody UpdateTaskRequest request) {
        return taskService.updateTask(projectId, taskId, request.toTaskRequest());
    }

    @PutMapping("/{taskId}/state")
    public TaskResponse moveTask(@PathVariable UUID projectId, @PathVariable UUID taskId,
                                 @Valid @RequestBody MoveTaskRequest request) {
        return taskService.moveTask(projectId, taskId, request);
    }

    @PutMapping("/{taskId}/position")
    public TaskResponse reorderTask(@PathVariable UUID projectId, @PathVariable UUID taskId,
                                    @Valid @RequestBody ReorderTaskRequest request) {
        return taskService.reorderTask(projectId, taskId, request);
    }

    @DeleteMapping("/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable UUID projectId, @PathVariable UUID taskId) {
        taskService.deleteTask(projectId, taskId);
    }

    private URI locationOf(UUID taskId) {
        return ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{taskId}")
                .buildAndExpand(taskId)
                .toUri();
    }
}
