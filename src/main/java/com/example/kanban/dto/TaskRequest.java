package com.example.kanban.dto;

import com.example.kanban.model.Priority;

/**
 * Service input for creating or updating a task. A null priority means {@code MEDIUM} on create and
 * "unchanged" on update; controllers validate the API's required priority before calling the service.
 */
public record TaskRequest(String title, String description, Priority priority) {
}
