package com.example.kanban.dto;

import com.example.kanban.model.WorkflowState;

public record MoveTaskRequest(WorkflowState state) {
}
