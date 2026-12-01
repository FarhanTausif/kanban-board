package com.example.kanban.application.service;

import com.example.kanban.application.command.UpdateProjectCommand;
import com.example.kanban.application.exception.ProjectNotFoundException;
import com.example.kanban.application.port.in.UpdateProjectUseCase;
import com.example.kanban.application.port.out.ProjectRepository;
import com.example.kanban.application.result.ProjectView;
import com.example.kanban.domain.model.Project;

import java.time.Clock;
import java.util.Objects;

public final class UpdateProjectService implements UpdateProjectUseCase {

    private final ProjectRepository projects;
    private final Clock clock;

    public UpdateProjectService(ProjectRepository projects, Clock clock) {
        this.projects = Objects.requireNonNull(projects, "projects must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public ProjectView execute(UpdateProjectCommand command) {
        Project project = projects.findById(command.projectId())
                .orElseThrow(() -> new ProjectNotFoundException(command.projectId()));
        project.update(command.name(), command.description(), clock.instant());
        return ProjectView.from(projects.save(project));
    }
}
