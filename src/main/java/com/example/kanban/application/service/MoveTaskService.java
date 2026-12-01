package com.example.kanban.application.service;

import com.example.kanban.application.exception.TaskNotFoundException;
import com.example.kanban.application.port.in.MoveTaskUseCase;
import com.example.kanban.application.port.out.TaskRepository;
import com.example.kanban.application.result.TaskView;
import com.example.kanban.domain.exception.InvalidTaskException;
import com.example.kanban.domain.model.Task;
import com.example.kanban.domain.model.WorkflowState;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

/**
 * Moves a task to the end of another column.
 *
 * <p>Moving to the column the task already sits in is a no-op: no position is consumed, nothing is saved, and
 * the timestamp is unchanged. The same-state check happens before {@code nextPosition} so a repeated move
 * cannot inflate the column's positions.
 */
public final class MoveTaskService implements MoveTaskUseCase {

    private final TaskRepository tasks;
    private final Clock clock;

    public MoveTaskService(TaskRepository tasks, Clock clock) {
        this.tasks = Objects.requireNonNull(tasks, "tasks must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public TaskView execute(UUID projectId, UUID taskId, WorkflowState targetState) {
        if (targetState == null) {
            throw new InvalidTaskException("Task state is required");
        }
        Task task = tasks.findByProjectIdAndId(projectId, taskId)
                .orElseThrow(() -> new TaskNotFoundException(projectId, taskId));
        if (task.getState() == targetState) {
            return TaskView.from(task);
        }
        int position = tasks.nextPosition(projectId, targetState);
        task.moveTo(targetState, position, clock.instant());
        return TaskView.from(tasks.save(task));
    }
}
