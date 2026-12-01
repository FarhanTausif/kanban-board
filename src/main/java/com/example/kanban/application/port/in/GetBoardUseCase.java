package com.example.kanban.application.port.in;

import com.example.kanban.application.result.BoardView;

import java.util.UUID;

/** Projects one project's tasks into four ordered board columns. */
public interface GetBoardUseCase {

    BoardView execute(UUID projectId);
}
