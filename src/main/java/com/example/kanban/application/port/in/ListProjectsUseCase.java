package com.example.kanban.application.port.in;

import com.example.kanban.application.result.ProjectSummary;

import java.util.List;

/** Lists every project with its task count, ordered by name. */
public interface ListProjectsUseCase {

    List<ProjectSummary> execute();
}
