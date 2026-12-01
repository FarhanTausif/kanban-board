package com.example.kanban.application.port.in;

import com.example.kanban.application.command.CreateTaskCommand;

import java.util.UUID;

/** Creates a task in its project's backlog and returns its new id. */
public interface CreateTaskUseCase {

    UUID execute(CreateTaskCommand command);
}
