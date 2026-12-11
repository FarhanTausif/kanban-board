package com.example.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * JSON body for {@code PUT /api/v1/projects/{projectId}}.
 */
public record UpdateProjectRequest(@NotBlank @Size(max = 120) String name, String description) {

    public ProjectRequest toProjectRequest() {
        return new ProjectRequest(name, description);
    }
}
