package com.example.kanban.application.service;

import com.example.kanban.application.exception.ProjectNotFoundException;
import com.example.kanban.application.port.in.DeleteProjectUseCase;
import com.example.kanban.application.port.out.ProjectRepository;
import com.example.kanban.application.port.out.TaskRepository;

import java.util.Objects;
import java.util.UUID;

/**
 * Deletes a project and its tasks.
 *
 * <p>The order matters: the foreign key is {@code ON DELETE RESTRICT}, so the tasks must go first. The
 * transaction decorator in infrastructure is what makes the pair atomic.
 */
public final class DeleteProjectService implements DeleteProjectUseCase {

    private final ProjectRepository projects;
    private final TaskRepository tasks;

    public DeleteProjectService(ProjectRepository projects, TaskRepository tasks) {
        this.projects = Objects.requireNonNull(projects, "projects must not be null");
        this.tasks = Objects.requireNonNull(tasks, "tasks must not be null");
    }

    @Override
    public void execute(UUID projectId) {
        if (!projects.existsById(projectId)) {
            throw new ProjectNotFoundException(projectId);
        }
        tasks.deleteByProjectId(projectId);
        projects.deleteById(projectId);
    }
}
