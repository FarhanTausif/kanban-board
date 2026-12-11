package com.example.kanban.controller;

import com.example.kanban.dto.BoardResponse;
import com.example.kanban.service.TaskService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * JSON view of one project's board under {@code /api/v1/projects/{projectId}/board}. The board is a projection of
 * the project's tasks; there is no board resource to create or delete.
 */
@RestController
@RequestMapping("/api/v1/projects/{projectId}/board")
public class BoardController {

    private final TaskService taskService;

    public BoardController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public BoardResponse getBoard(@PathVariable UUID projectId) {
        return taskService.getBoard(projectId);
    }
}
