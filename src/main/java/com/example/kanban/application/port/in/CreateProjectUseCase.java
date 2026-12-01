package com.example.kanban.application.port.in;

import com.example.kanban.application.command.CreateProjectCommand;

import java.util.UUID;

/** Creates a project and returns its new id. */
public interface CreateProjectUseCase {

    UUID execute(CreateProjectCommand command);
}
