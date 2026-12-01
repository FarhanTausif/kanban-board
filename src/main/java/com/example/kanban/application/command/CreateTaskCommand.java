package com.example.kanban.application.command;

import com.example.kanban.domain.model.Priority;

import java.util.UUID;

/**
 * Input for {@code CreateTask}.
 *
 * <p>An omitted priority means {@link Priority#DEFAULT}, applied here so every caller gets the same behaviour
 * while the domain stays strict about nulls.
 */
public record CreateTaskCommand(UUID projectId, String title, String description, Priority priority) {

    public CreateTaskCommand {
        priority = priority == null ? Priority.DEFAULT : priority;
    }
}
