package com.example.kanban.application.result;

import com.example.kanban.domain.model.Project;

import java.time.Instant;
import java.util.UUID;

/**
 * A single project as returned to an inbound adapter.
 */
public record ProjectView(UUID id, String name, String description, Instant createdAt, Instant updatedAt) {

    public static ProjectView from(Project project) {
        return new ProjectView(project.getId(), project.getName(), project.getDescription(),
                project.getCreatedAt(), project.getUpdatedAt());
    }
}
