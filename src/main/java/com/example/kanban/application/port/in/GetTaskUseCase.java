package com.example.kanban.application.port.in;

import com.example.kanban.application.result.TaskView;

import java.util.UUID;

/** Reads one task through its project. */
public interface GetTaskUseCase {

    TaskView execute(UUID projectId, UUID taskId);
}
