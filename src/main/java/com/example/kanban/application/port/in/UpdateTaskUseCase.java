package com.example.kanban.application.port.in;

import com.example.kanban.application.command.UpdateTaskCommand;
import com.example.kanban.application.result.TaskView;

/** Replaces a task's title, description, and priority and returns the updated view. */
public interface UpdateTaskUseCase {

    TaskView execute(UpdateTaskCommand command);
}
