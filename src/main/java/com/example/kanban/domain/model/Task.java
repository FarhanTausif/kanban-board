package com.example.kanban.domain.model;

import com.example.kanban.domain.exception.InvalidTaskException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A task on exactly one project's board.
 *
 * <p>A task always has one immutable project reference and one workflow state. It is never loaded without its
 * project id, which is what keeps task access project-scoped.
 *
 * <p>{@code position} is the 0-based order inside the task's {@code (project, state)} column. Gaps are allowed
 * and reordering is out of scope. Priority never participates in ordering.
 *
 * <p>The domain never reads the clock. Every timestamp is supplied by the caller as an {@link Instant}.
 */
public final class Task {

    /** Maximum accepted title length, in characters, after trimming. */
    public static final int MAX_TITLE_LENGTH = 150;

    private final UUID id;
    private final UUID projectId;
    private String title;
    private String description;
    private WorkflowState state;
    private Priority priority;
    private int position;
    private final Instant createdAt;
    private Instant updatedAt;

    private Task(UUID id, UUID projectId, String title, String description,
                 WorkflowState state, Priority priority, int position,
                 Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.projectId = projectId;
        this.title = title;
        this.description = description;
        this.state = state;
        this.priority = priority;
        this.position = position;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /**
     * Creates a new task with a generated id and matching creation/update timestamps.
     *
     * <p>The caller supplies the state and position. Creation always starts in {@code BACKLOG} at the end of the
     * column, but that is the use case's decision, not the entity's.
     *
     * @throws InvalidTaskException if the project id, title, state, or priority is missing, the title is blank or
     *                              too long, or the position is negative
     */
    public static Task create(UUID projectId, String title, String description,
                              WorkflowState state, Priority priority, int position, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        UUID requiredProjectId = requireProjectId(projectId);
        String requiredTitle = requireTitle(title);
        WorkflowState requiredState = requireState(state);
        Priority requiredPriority = requirePriority(priority);
        int requiredPosition = requirePosition(position);
        return new Task(UUID.randomUUID(), requiredProjectId, requiredTitle, normalizeDescription(description),
                requiredState, requiredPriority, requiredPosition, now, now);
    }

    /**
     * Rebuilds a task from stored state. Used by the persistence adapter; shortcuts none of the invariants.
     */
    public static Task reconstitute(UUID id, UUID projectId, String title, String description,
                                    WorkflowState state, Priority priority, int position,
                                    Instant createdAt, Instant updatedAt) {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        return new Task(id, requireProjectId(projectId), requireTitle(title), normalizeDescription(description),
                requireState(state), requirePriority(priority), requirePosition(position), createdAt, updatedAt);
    }

    /**
     * Replaces the editable content: title, description, and priority.
     *
     * <p>State and position belong to {@link #moveTo(WorkflowState, int, Instant)} and are left untouched here.
     * Validation happens before any field is assigned, so a rejected update leaves the task untouched.
     *
     * @throws InvalidTaskException if the title is missing, blank, or too long, or the priority is missing
     */
    public void updateDetails(String title, String description, Priority priority, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        String updatedTitle = requireTitle(title);
        String updatedDescription = normalizeDescription(description);
        Priority updatedPriority = requirePriority(priority);
        this.title = updatedTitle;
        this.description = updatedDescription;
        this.priority = updatedPriority;
        this.updatedAt = now;
    }

    /**
     * Moves the task to another column and appends it at the supplied position.
     *
     * <p>Moving to the current state is a no-op: state, position, and {@code updatedAt} are all unchanged, so a
     * repeated move does not reorder the board or touch the timestamp.
     *
     * @throws InvalidTaskException if the target state is missing or the position is negative
     */
    public void moveTo(WorkflowState targetState, int position, Instant now) {
        Objects.requireNonNull(now, "now must not be null");
        WorkflowState requestedState = requireState(targetState);
        if (requestedState == this.state) {
            return;
        }
        int requestedPosition = requirePosition(position);
        this.state = requestedState;
        this.position = requestedPosition;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getProjectId() {
        return projectId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public WorkflowState getState() {
        return state;
    }

    public Priority getPriority() {
        return priority;
    }

    public int getPosition() {
        return position;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    private static UUID requireProjectId(UUID projectId) {
        if (projectId == null) {
            throw new InvalidTaskException("Task project is required");
        }
        return projectId;
    }

    private static String requireTitle(String title) {
        if (title == null) {
            throw new InvalidTaskException("Task title is required");
        }
        String trimmed = title.strip();
        if (trimmed.isEmpty()) {
            throw new InvalidTaskException("Task title must not be blank");
        }
        if (trimmed.length() > MAX_TITLE_LENGTH) {
            throw new InvalidTaskException("Task title must be at most " + MAX_TITLE_LENGTH + " characters");
        }
        return trimmed;
    }

    private static WorkflowState requireState(WorkflowState state) {
        if (state == null) {
            throw new InvalidTaskException("Task state is required");
        }
        return state;
    }

    private static Priority requirePriority(Priority priority) {
        if (priority == null) {
            throw new InvalidTaskException("Task priority is required");
        }
        return priority;
    }

    private static int requirePosition(int position) {
        if (position < 0) {
            throw new InvalidTaskException("Task position must not be negative");
        }
        return position;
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
        return "Task{id=" + id + ", projectId=" + projectId + ", state=" + state
                + ", priority=" + priority + ", position=" + position + '}';
    }
}
