package com.example.kanban.application.port.out;

import com.example.kanban.domain.model.Task;
import com.example.kanban.domain.model.WorkflowState;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Storage for tasks.
 *
 * <p>Scoping is part of the contract: there is no unscoped lookup for a single task, so a task can only be read
 * or changed through its project.
 */
public interface TaskRepository {

    Task save(Task task);

    Optional<Task> findByProjectIdAndId(UUID projectId, UUID taskId);

    /** The project's tasks ordered by {@code position} ascending. */
    List<Task> findByProjectId(UUID projectId);

    /** Next free position in the given column: {@code COALESCE(MAX(position), -1) + 1}. */
    int nextPosition(UUID projectId, WorkflowState state);

    /** Task counts per project, for the project list. */
    Map<UUID, Long> countByProject();

    void deleteById(UUID id);

    void deleteByProjectId(UUID projectId);
}
