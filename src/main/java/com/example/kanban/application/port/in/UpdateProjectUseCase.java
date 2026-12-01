package com.example.kanban.application.port.in;

import com.example.kanban.application.command.UpdateProjectCommand;
import com.example.kanban.application.result.ProjectView;

/** Replaces a project's name and description and returns the updated view. */
public interface UpdateProjectUseCase {

    ProjectView execute(UpdateProjectCommand command);
}
