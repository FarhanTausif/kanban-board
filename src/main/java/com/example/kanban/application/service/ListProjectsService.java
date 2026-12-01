package com.example.kanban.application.service;

import com.example.kanban.application.port.in.ListProjectsUseCase;
import com.example.kanban.application.port.out.ProjectRepository;
import com.example.kanban.application.port.out.TaskRepository;
import com.example.kanban.application.result.ProjectSummary;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.List;

public final class ListProjectsService implements ListProjectsUseCase {

    private final ProjectRepository projects;
    private final TaskRepository tasks;

    public ListProjectsService(ProjectRepository projects, TaskRepository tasks) {
        this.projects = Objects.requireNonNull(projects, "projects must not be null");
        this.tasks = Objects.requireNonNull(tasks, "tasks must not be null");
    }

    @Override
    public List<ProjectSummary> execute() {
        Map<UUID, Long> counts = tasks.countByProject();
        return projects.findAllOrderedByName().stream()
                .map(project -> new ProjectSummary(
                        project.getId(),
                        project.getName(),
                        project.getDescription(),
                        counts.getOrDefault(project.getId(), 0L),
                        project.getUpdatedAt()))
                .toList();
    }
}
