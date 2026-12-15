package com.example.kanban.dto;

import com.example.kanban.model.WorkflowState;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One project's board. Columns are keyed in {@link WorkflowState} declaration order and each list is ordered
 * by position.
 */
public record BoardResponse(UUID projectId, String projectPrefix, String projectName,
                            Map<WorkflowState, List<TaskResponse>> columns) {
}
