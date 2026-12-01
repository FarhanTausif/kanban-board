package com.example.kanban.application.port.in;

import java.util.UUID;

/** Deletes one task through its project. */
public interface DeleteTaskUseCase {

    void execute(UUID projectId, UUID taskId);
}
