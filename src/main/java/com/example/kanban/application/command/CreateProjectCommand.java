package com.example.kanban.application.command;

/**
 * Input for {@code CreateProject}. Names are validated by the domain, not here.
 */
public record CreateProjectCommand(String name, String description) {
}
