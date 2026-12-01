package com.example.kanban.application.port.in;

import com.example.kanban.application.result.ProjectView;

import java.util.UUID;

/** Reads one project. */
public interface GetProjectUseCase {

    ProjectView execute(UUID projectId);
}
