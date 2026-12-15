package com.example.kanban.dto;

import java.util.List;
import java.util.UUID;

/**
 * One project's board. Columns are an ordered list — {@code workflow_states.position} order — and each
 * column's tasks are ordered by task position (ADR-0019).
 */
public record BoardResponse(UUID projectId, String projectPrefix, String projectName,
                            List<BoardColumnResponse> columns) {
}
