package com.example.kanban.application.service;

import com.example.kanban.application.port.in.ListTasksUseCase;
import com.example.kanban.application.port.out.TaskRepository;
import com.example.kanban.application.result.TaskView;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ListTasksService implements ListTasksUseCase {

    private final TaskRepository tasks;

    public ListTasksService(TaskRepository tasks) {
        this.tasks = Objects.requireNonNull(tasks, "tasks must not be null");
    }

    @Override
    public List<TaskView> execute(UUID projectId) {
        return tasks.findByProjectId(projectId).stream()
                .map(TaskView::from)
                .toList();
    }
}
