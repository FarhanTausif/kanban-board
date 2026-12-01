package com.example.kanban.application.service;

import com.example.kanban.application.command.UpdateTaskCommand;
import com.example.kanban.application.exception.TaskNotFoundException;
import com.example.kanban.application.port.in.UpdateTaskUseCase;
import com.example.kanban.application.port.out.TaskRepository;
import com.example.kanban.application.result.TaskView;
import com.example.kanban.domain.model.Task;

import java.time.Clock;
import java.util.Objects;

/**
 * Changes a task's content. State and position are untouched; moving is a separate use case.
 */
public final class UpdateTaskService implements UpdateTaskUseCase {

    private final TaskRepository tasks;
    private final Clock clock;

    public UpdateTaskService(TaskRepository tasks, Clock clock) {
        this.tasks = Objects.requireNonNull(tasks, "tasks must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public TaskView execute(UpdateTaskCommand command) {
        Task task = tasks.findByProjectIdAndId(command.projectId(), command.taskId())
                .orElseThrow(() -> new TaskNotFoundException(command.projectId(), command.taskId()));
        task.updateDetails(command.title(), command.description(), command.priority(), clock.instant());
        return TaskView.from(tasks.save(task));
    }
}
