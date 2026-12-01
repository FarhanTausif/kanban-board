package com.example.kanban.application.port.in;

import com.example.kanban.application.result.TaskView;
import com.example.kanban.domain.model.WorkflowState;

import java.util.UUID;

/** Moves a task to another column, appending it at the end, and returns the updated view. */
public interface MoveTaskUseCase {

    TaskView execute(UUID projectId, UUID taskId, WorkflowState targetState);
}
