package com.example.kanban.exception;

/**
 * Raised when a project tries to use a prefix that another project already owns. Prefixes are unique and
 * immutable because they form part of every ticket key (ADR-0020).
 */
public class ProjectPrefixAlreadyUsedException extends RuntimeException {

    private final String projectPrefix;

    public ProjectPrefixAlreadyUsedException(String projectPrefix) {
        super("Project prefix " + projectPrefix + " is already in use");
        this.projectPrefix = projectPrefix;
    }

    public String getProjectPrefix() {
        return projectPrefix;
    }
}
