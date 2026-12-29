package com.example.kanban.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * A project's explicit member as returned by the membership API and page model. Only the account id and
 * display username cross HTTP; credentials and private profile fields never appear (ADR-0021, ADR-0027).
 */
public record ProjectMemberResponse(UUID id, UUID projectId, UUID userId, String username, Instant createdAt) {
}
