package com.example.kanban.domain.model;

import com.example.kanban.domain.exception.InvalidProjectException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A project: the aggregate root for project metadata.
 *
 * <p>A project owns exactly one implicit board. There is no board entity; the board is a projection of the
 * project's tasks. Project names are trimmed but not unique.
 *
 * <p>The domain never reads the clock. Every timestamp is supplied by the caller as an {@link Instant}.
 */
public final class Project {

    /** Maximum accepted name length, in characters, after trimming. */
    public static final int MAX_NAME_LENGTH = 120;

    private final UUID id;
    private String name;
    private String description;
    private final Instant createdAt;
    private Instant updatedAt;

    private Project(UUID id, String name, String description, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /**
     * Creates a new project with a generated id and matching creation/update timestamps.
     *
     * @throws InvalidProjectException if the name is null, blank, or longer than {@value #MAX_NAME_LENGTH}
     */
    public static Project create(String name, String description, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        return new Project(UUID.randomUUID(), requireName(name), normalizeDescription(description), now, now);
    }

    /**
     * Rebuilds a project from stored state. Used by the persistence adapter; shortcuts none of the invariants.
     */
    public static Project reconstitute(UUID id, String name, String description,
                                       Instant createdAt, Instant updatedAt) {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        return new Project(id, requireName(name), normalizeDescription(description), createdAt, updatedAt);
    }

    /**
     * Replaces the mutable metadata and records the change time.
     *
     * <p>The id and creation time never change. Validation happens before any field is assigned, so a rejected
     * update leaves the project untouched.
     *
     * @throws InvalidProjectException if the name is null, blank, or longer than {@value #MAX_NAME_LENGTH}
     */
    public void update(String name, String description, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        String updatedName = requireName(name);
        String updatedDescription = normalizeDescription(description);
        this.name = updatedName;
        this.description = updatedDescription;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    private static String requireName(String name) {
        if (name == null) {
            throw new InvalidProjectException("Project name is required");
        }
        String trimmed = name.strip();
        if (trimmed.isEmpty()) {
            throw new InvalidProjectException("Project name must not be blank");
        }
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new InvalidProjectException(
                    "Project name must be at most " + MAX_NAME_LENGTH + " characters");
        }
        return trimmed;
    }

    private static String normalizeDescription(String description) {
        if (description == null) {
            return null;
        }
        String trimmed = description.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Override
    public String toString() {
        return "Project{id=" + id + ", name='" + name + "', updatedAt=" + updatedAt + '}';
    }
}
