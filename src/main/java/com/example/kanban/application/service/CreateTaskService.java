package com.example.kanban.application.service;

import com.example.kanban.application.command.CreateTaskCommand;
import com.example.kanban.application.exception.ProjectNotFoundException;
import com.example.kanban.application.port.in.CreateTaskUseCase;
import com.example.kanban.application.port.out.ProjectRepository;
import com.example.kanban.application.port.out.TaskRepository;
import com.example.kanban.domain.model.Task;
import com.example.kanban.domain.model.WorkflowState;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

/**
 * Creates a task in the project's backlog, appended after the last card in that column.
 */
public final class CreateTaskService implements CreateTaskUseCase {

    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final Clock clock;

    public CreateTaskService(ProjectRepository projects, TaskRepository tasks, Clock clock) {
        this.projects = Objects.requireNonNull(projects, "projects must not be null");
        this.tasks = Objects.requireNonNull(tasks, "tasks must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public UUID execute(CreateTaskCommand command) {
        if (!projects.existsById(command.projectId())) {
            throw new ProjectNotFoundException(command.projectId());
        }
        int position = tasks.nextPosition(command.projectId(), WorkflowState.BACKLOG);
        Task task = Task.create(command.projectId(), command.title(), command.description(),
                WorkflowState.BACKLOG, command.priority(), position, clock.instant());
        return tasks.save(task).getId();
    }
}
