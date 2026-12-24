package com.example.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * HTML form for creating a project. The prefix becomes part of every ticket key, so it is required, unique,
 * and immutable after creation (ADR-0020). The ordered workflow state names become the project's initial board
 * columns (ADR-0019). The controller maps the form to {@link ProjectRequest}; the owner never comes from the
 * form (ADR-0016).
 */
public record ProjectForm(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 2000, message = "Description must be at most 2000 characters.")
        String description,
        @NotBlank @Size(min = 2, max = 10)
        @Pattern(regexp = "[A-Za-z][A-Za-z0-9]{1,9}",
                message = "must be 2-10 letters or digits and start with a letter")
        String projectPrefix,
        @NotEmpty(message = "Add at least one workflow state.")
        @Size(max = 20, message = "Add at most 20 workflow states.")
        List<@NotBlank(message = "State name is required.")
             @Size(max = 80, message = "State name must be at most 80 characters.") String> workflowStateNames) {
}
