package com.example.kanban.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A task belongs to exactly one project and one workflow state. The project id is stored as a UUID column
 * rather than a JPA association, so a task can never be loaded outside its project. {@code ticketNumber} is
 * unique within the project and immutable; the display key is derived from the project prefix (ADR-0020).
 *
 * <p>During the V5 expand phase the task dual-writes the legacy {@code state} enum and the new
 * {@code stateId} reference to {@code workflow_states}; V6 drops the legacy column (ADR-0019).
 */
@Entity
@Table(name = "tasks")
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @Column(name = "project_id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID projectId;

    @Column(name = "ticket_number", nullable = false, updatable = false)
    private long ticketNumber;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false, length = 30)
    private WorkflowState state;

    @Column(name = "state_id", nullable = false, columnDefinition = "uuid")
    private UUID stateId;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private Priority priority;

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Task() {
    }

    private Task(UUID projectId, long ticketNumber, String title, String description, WorkflowState state,
                 UUID stateId, Priority priority, int position) {
        this.projectId = projectId;
        this.ticketNumber = ticketNumber;
        this.title = title;
        this.description = description;
        this.state = state;
        this.stateId = stateId;
        this.priority = priority;
        this.position = position;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private UUID projectId;
        private Long ticketNumber;
        private String title;
        private String description;
        private WorkflowState state;
        private UUID stateId;
        private Priority priority;
        private Integer position;

        private Builder() {
        }

        public Builder projectId(UUID projectId) {
            this.projectId = projectId;
            return this;
        }

        public Builder ticketNumber(long ticketNumber) {
            this.ticketNumber = ticketNumber;
            return this;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder state(WorkflowState state) {
            this.state = state;
            return this;
        }

        public Builder stateId(UUID stateId) {
            this.stateId = stateId;
            return this;
        }

        public Builder priority(Priority priority) {
            this.priority = priority;
            return this;
        }

        public Builder position(int position) {
            this.position = position;
            return this;
        }

        public Task build() {
            return new Task(
                    Objects.requireNonNull(projectId, "projectId"),
                    Objects.requireNonNull(ticketNumber, "ticketNumber"),
                    Objects.requireNonNull(title, "title"),
                    description,
                    Objects.requireNonNull(state, "state"),
                    Objects.requireNonNull(stateId, "stateId"),
                    Objects.requireNonNull(priority, "priority"),
                    Objects.requireNonNull(position, "position"));
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getProjectId() {
        return projectId;
    }

    public long getTicketNumber() {
        return ticketNumber;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public WorkflowState getState() {
        return state;
    }

    public void setState(WorkflowState state) {
        this.state = state;
    }

    public UUID getStateId() {
        return stateId;
    }

    public void setStateId(UUID stateId) {
        this.stateId = stateId;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Refreshes {@code updatedAt}; the entity owns its timestamps (ADR-0017).
     */
    public void touch() {
        this.updatedAt = Instant.now();
    }
}
