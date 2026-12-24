package com.example.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * JSON body for {@code POST /api/v1/projects}. It carries no owner: the service resolves the owner through
 * {@code CurrentUserProvider} (ADR-0016). The prefix is normalized to uppercase by the service and must be
 * unique across projects (ADR-0020). An omitted {@code workflowStates} uses the predefined states; when
 * present it must contain at least one non-blank name and becomes the project's ordered columns (ADR-0019).
 */
public record CreateProjectRequest(@NotBlank @Size(max = 120) String name,
                                   @Size(max = 2000) String description,
                                   @NotBlank @Size(min = 2, max = 10)
                                   @Pattern(regexp = "[A-Za-z][A-Za-z0-9]{1,9}",
                                           message = "must be 2-10 letters or digits and start with a letter")
                                   String projectPrefix,
                                   @Size(min = 1, max = 20)
                                   List<@NotBlank @Size(max = 80) String> workflowStates) {

    public ProjectRequest toProjectRequest() {
        List<WorkflowStateRequest> states = workflowStates == null ? null : workflowStates.stream()
                .map(stateName -> stateName == null ? null : new WorkflowStateRequest(null, stateName))
                .toList();
        return new ProjectRequest(name, description, projectPrefix, states);
    }
}
