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
 * A project owns exactly one implicit board: the projection of its tasks grouped by its {@link WorkflowState} columns.
 * The owner is resolved by the service layer from the authenticated principal and never by a request DTO
 * (ADR-0015, ADR-0026). The immutable prefix and the monotonic ticket counter produce human-readable ticket
 * keys (ADR-0020).
 */
@Entity
@Table(name = "projects")
public class Project {

    public static final int MAX_NAME_LENGTH = 120;
    public static final int MAX_DESCRIPTION_LENGTH = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @Column(name = "owner_id", nullable = false, columnDefinition = "uuid")
    private UUID ownerId;

    @Column(name = "project_prefix", nullable = false, updatable = false, length = 10)
    private String projectPrefix;

    @Column(name = "ticket_counter", nullable = false)
    private long ticketCounter;

    @Column(name = "name", nullable = false, length = MAX_NAME_LENGTH)
    private String name;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Project() {
    }

    public Project(UUID ownerId, String projectPrefix, String name, String description) {
        this.ownerId = ownerId;
        this.projectPrefix = projectPrefix;
        this.name = name;
        this.description = description;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getProjectPrefix() {
        return projectPrefix;
    }

    /**
     * Allocates the next ticket number for this project. The caller must hold the pessimistic project lock and
     * run inside a transaction, so two concurrent creates cannot read the same counter (ADR-0020).
     */
    public long nextTicketNumber() {
        ticketCounter++;
        return ticketCounter;
    }

    public long getTicketCounter() {
        return ticketCounter;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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
