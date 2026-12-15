package com.example.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * HTML form for creating a project. The prefix becomes part of every ticket key, so it is required, unique,
 * and immutable after creation (ADR-0020). The controller maps the form to {@link ProjectRequest}; the owner
 * never comes from the form (ADR-0016).
 */
public record ProjectForm(@NotBlank @Size(max = 120) String name, String description,
                          @NotBlank @Size(min = 2, max = 10)
                          @Pattern(regexp = "[A-Za-z][A-Za-z0-9]{1,9}",
                                  message = "must be 2-10 letters or digits and start with a letter")
                          String projectPrefix) {
}
