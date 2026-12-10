package com.example.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * JSON body for {@code POST /api/v1/projects}. It carries no owner: the service resolves the owner through
 * {@code CurrentUserProvider} (ADR-0016).
 */
public record CreateProjectRequest(@NotBlank @Size(max = 120) String name, String description) {

    public ProjectRequest toProjectRequest() {
        return new ProjectRequest(name, description);
    }
}
