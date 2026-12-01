package com.example.kanban.application.service;

import com.example.kanban.application.exception.TaskNotFoundException;
import com.example.kanban.application.port.in.GetTaskUseCase;
import com.example.kanban.application.port.out.TaskRepository;
import com.example.kanban.application.result.TaskView;

import java.util.Objects;
import java.util.UUID;

public final class GetTaskService implements GetTaskUseCase {

    private final TaskRepository tasks;

    public GetTaskService(TaskRepository tasks) {
        this.tasks = Objects.requireNonNull(tasks, "tasks must not be null");
    }

    @Override
    public TaskView execute(UUID projectId, UUID taskId) {
        return tasks.findByProjectIdAndId(projectId, taskId)
                .map(TaskView::from)
                .orElseThrow(() -> new TaskNotFoundException(projectId, taskId));
    }
}
