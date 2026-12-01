package com.example.kanban.application.port.in;

import java.util.UUID;

/** Deletes a project together with its tasks, in one transaction. */
public interface DeleteProjectUseCase {

    void execute(UUID projectId);
}
