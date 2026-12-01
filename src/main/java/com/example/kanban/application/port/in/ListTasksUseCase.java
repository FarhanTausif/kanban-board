package com.example.kanban.application.port.in;

import com.example.kanban.application.result.TaskView;

import java.util.List;
import java.util.UUID;

/** Lists a project's tasks in position order, without grouping. */
public interface ListTasksUseCase {

    List<TaskView> execute(UUID projectId);
}
