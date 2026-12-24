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
 * A task belongs to exactly one project and one workflow state. The project id, state id, and user references
 * are stored as UUID columns rather than JPA associations, so a task can never be loaded outside its project,
 * a state can never be loaded outside the task's project, and entities never leak into controllers.
 * {@code ticketNumber} is unique within the project and immutable; the display key is derived from the
 * project prefix (ADR-0020). {@code reporterId} is resolved by the service when the task is created and is
 * immutable afterwards (ADR-0021).
 */
@Entity
@Table(name = "tasks")
public class Task {

    public static final int MAX_TITLE_LENGTH = 150;
    public static final int MAX_DESCRIPTION_LENGTH = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @Column(name = "project_id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID projectId;

    @Column(name = "ticket_number", nullable = false, updatable = false)
    private long ticketNumber;

    @Column(name = "title", nullable = false, length = MAX_TITLE_LENGTH)
    private String title;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private TaskType type;

    @Column(name = "story_points")
    private Integer storyPoints;

    @Column(name = "state_id", nullable = false, columnDefinition = "uuid")
    private UUID stateId;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private Priority priority;

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "assignee_id", columnDefinition = "uuid")
    private UUID assigneeId;

    @Column(name = "reporter_id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID reporterId;

    @Column(name = "tester_id", columnDefinition = "uuid")
    private UUID testerId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Task() {
    }

    private Task(UUID projectId, long ticketNumber, String title, String description, TaskType type,
                 Integer storyPoints, UUID stateId, Priority priority, int position, UUID assigneeId,
                 UUID reporterId, UUID testerId) {
        this.projectId = projectId;
        this.ticketNumber = ticketNumber;
        this.title = title;
        this.description = description;
        this.type = type;
        this.storyPoints = storyPoints;
        this.stateId = stateId;
        this.priority = priority;
        this.position = position;
        this.assigneeId = assigneeId;
        this.reporterId = reporterId;
        this.testerId = testerId;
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
        private TaskType type = TaskType.TASK;
        private Integer storyPoints;
        private UUID stateId;
        private Priority priority;
        private Integer position;
        private UUID assigneeId;
        private UUID reporterId;
        private UUID testerId;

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

        public Builder type(TaskType type) {
            this.type = type;
            return this;
        }

        public Builder storyPoints(Integer storyPoints) {
            this.storyPoints = storyPoints;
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

        public Builder assigneeId(UUID assigneeId) {
            this.assigneeId = assigneeId;
            return this;
        }

        public Builder reporterId(UUID reporterId) {
            this.reporterId = reporterId;
            return this;
        }

        public Builder testerId(UUID testerId) {
            this.testerId = testerId;
            return this;
        }

        public Task build() {
            return new Task(
                    Objects.requireNonNull(projectId, "projectId"),
                    Objects.requireNonNull(ticketNumber, "ticketNumber"),
                    Objects.requireNonNull(title, "title"),
                    description,
                    Objects.requireNonNull(type, "type"),
                    storyPoints,
                    Objects.requireNonNull(stateId, "stateId"),
                    Objects.requireNonNull(priority, "priority"),
                    Objects.requireNonNull(position, "position"),
                    assigneeId,
                    Objects.requireNonNull(reporterId, "reporterId"),
                    testerId);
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

    public TaskType getType() {
        return type;
    }

    public void setType(TaskType type) {
        this.type = type;
    }

    public Integer getStoryPoints() {
        return storyPoints;
    }

    public void setStoryPoints(Integer storyPoints) {
        this.storyPoints = storyPoints;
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

    public UUID getAssigneeId() {
        return assigneeId;
    }

    public void setAssigneeId(UUID assigneeId) {
        this.assigneeId = assigneeId;
    }

    public UUID getReporterId() {
        return reporterId;
    }

    public UUID getTesterId() {
        return testerId;
    }

    public void setTesterId(UUID testerId) {
        this.testerId = testerId;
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
