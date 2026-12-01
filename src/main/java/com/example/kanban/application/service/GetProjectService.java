package com.example.kanban.application.service;

import com.example.kanban.application.exception.ProjectNotFoundException;
import com.example.kanban.application.port.in.GetProjectUseCase;
import com.example.kanban.application.port.out.ProjectRepository;
import com.example.kanban.application.result.ProjectView;

import java.util.Objects;
import java.util.UUID;

public final class GetProjectService implements GetProjectUseCase {

    private final ProjectRepository projects;

    public GetProjectService(ProjectRepository projects) {
        this.projects = Objects.requireNonNull(projects, "projects must not be null");
    }

    @Override
    public ProjectView execute(UUID projectId) {
        return projects.findById(projectId)
                .map(ProjectView::from)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
    }
}
