package com.example.kanban.application.service;

import com.example.kanban.application.exception.ProjectNotFoundException;
import com.example.kanban.application.port.in.GetBoardUseCase;
import com.example.kanban.application.port.out.ProjectRepository;
import com.example.kanban.application.port.out.TaskRepository;
import com.example.kanban.application.result.BoardView;
import com.example.kanban.application.result.TaskView;
import com.example.kanban.domain.model.Project;
import com.example.kanban.domain.model.Task;
import com.example.kanban.domain.model.WorkflowState;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Projects a project's tasks into its board.
 *
 * <p>Grouping happens in memory so column order comes from the enum and card order comes from the position
 * order the repository already returned. No extra query is needed per column.
 */
public final class GetBoardService implements GetBoardUseCase {

    private final ProjectRepository projects;
    private final TaskRepository tasks;

    public GetBoardService(ProjectRepository projects, TaskRepository tasks) {
        this.projects = Objects.requireNonNull(projects, "projects must not be null");
        this.tasks = Objects.requireNonNull(tasks, "tasks must not be null");
    }

    @Override
    public BoardView execute(UUID projectId) {
        Project project = projects.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));

        EnumMap<WorkflowState, List<TaskView>> columns = new EnumMap<>(WorkflowState.class);
        for (WorkflowState state : WorkflowState.values()) {
            columns.put(state, new ArrayList<>());
        }
        for (Task task : tasks.findByProjectId(projectId)) {
            columns.get(task.getState()).add(TaskView.from(task));
        }
        return new BoardView(project.getId(), project.getName(), columns);
    }
}
