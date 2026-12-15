package com.example.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * JSON body for {@code POST /api/v1/projects}. It carries no owner: the service resolves the owner through
 * {@code CurrentUserProvider} (ADR-0016). The prefix is normalized to uppercase by the service and must be
 * unique across projects (ADR-0020).
 */
public record CreateProjectRequest(@NotBlank @Size(max = 120) String name, String description,
                                   @NotBlank @Size(min = 2, max = 10)
                                   @Pattern(regexp = "[A-Za-z][A-Za-z0-9]{1,9}",
                                           message = "must be 2-10 letters or digits and start with a letter")
                                   String projectPrefix) {

    public ProjectRequest toProjectRequest() {
        return new ProjectRequest(name, description, projectPrefix);
    }
}
