package com.example.kanban.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * One ordered column on a project's board (ADR-0019).
 *
 * <p>The class is named {@code WorkflowStateDefinition} during the V5 expand phase because the legacy
 * {@link WorkflowState} enum still exists. The V6 switch removes the enum and renames this entity to
 * {@code WorkflowState}. The project id is a UUID column rather than a JPA association, matching {@code Task},
 * so a state can never be loaded outside its project.
 */
@Entity
@Table(name = "workflow_states")
public class WorkflowStateDefinition {

    public static final int MAX_NAME_LENGTH = 80;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @Column(name = "project_id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID projectId;

    @Column(name = "name", nullable = false, length = MAX_NAME_LENGTH)
    private String name;

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected WorkflowStateDefinition() {
    }

    public WorkflowStateDefinition(UUID projectId, String name, int position) {
        this.projectId = projectId;
        this.name = name;
        this.position = position;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getProjectId() {
        return projectId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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
