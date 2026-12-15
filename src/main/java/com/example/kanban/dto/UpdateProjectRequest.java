package com.example.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * JSON body for {@code PUT /api/v1/projects/{projectId}}. A project prefix is immutable, so the update body
 * carries none.
 */
public record UpdateProjectRequest(@NotBlank @Size(max = 120) String name, String description) {

    public ProjectRequest toProjectRequest() {
        return new ProjectRequest(name, description, null);
    }
}
