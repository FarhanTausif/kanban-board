package com.example.kanban.application.command;

import java.util.UUID;

/**
 * Input for {@code UpdateProject}: the full replacement of the editable metadata.
 */
public record UpdateProjectCommand(UUID projectId, String name, String description) {
}
