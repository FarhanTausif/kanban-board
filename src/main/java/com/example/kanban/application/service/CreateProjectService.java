package com.example.kanban.application.service;

import com.example.kanban.application.command.CreateProjectCommand;
import com.example.kanban.application.port.in.CreateProjectUseCase;
import com.example.kanban.application.port.out.ProjectRepository;
import com.example.kanban.domain.model.Project;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class CreateProjectService implements CreateProjectUseCase {

    private final ProjectRepository projects;
    private final Clock clock;

    public CreateProjectService(ProjectRepository projects, Clock clock) {
        this.projects = Objects.requireNonNull(projects, "projects must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public UUID execute(CreateProjectCommand command) {
        Project project = Project.create(command.name(), command.description(), clock.instant());
        return projects.save(project).getId();
    }
}
