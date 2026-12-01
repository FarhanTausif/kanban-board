package com.example.kanban.application.service;

import com.example.kanban.application.exception.TaskNotFoundException;
import com.example.kanban.application.port.in.DeleteTaskUseCase;
import com.example.kanban.application.port.out.TaskRepository;
import com.example.kanban.domain.model.Task;

import java.util.Objects;
import java.util.UUID;

public final class DeleteTaskService implements DeleteTaskUseCase {

    private final TaskRepository tasks;

    public DeleteTaskService(TaskRepository tasks) {
        this.tasks = Objects.requireNonNull(tasks, "tasks must not be null");
    }

    @Override
    public void execute(UUID projectId, UUID taskId) {
        Task task = tasks.findByProjectIdAndId(projectId, taskId)
                .orElseThrow(() -> new TaskNotFoundException(projectId, taskId));
        tasks.deleteById(task.getId());
    }
}
