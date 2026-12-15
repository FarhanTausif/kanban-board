package com.example.kanban.dto;

import java.util.List;
import java.util.UUID;

/**
 * One ordered board column. {@code position} is the normalized index in the project's workflow state list;
 * {@code tasks} are ordered by task position within this column (ADR-0019).
 */
public record BoardColumnResponse(UUID stateId, String stateName, int position, List<TaskResponse> tasks) {
}
