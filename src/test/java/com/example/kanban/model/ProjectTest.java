package com.example.kanban.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectTest {

    private static final UUID OWNER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Test
    void constructorStoresFieldsAndOwnsCreationTimestamps() {
        Instant before = Instant.now();

        Project project = new Project(OWNER_ID, "Board", "Description");

        Instant after = Instant.now();
        assertThat(project.getId()).isNull();
        assertThat(project.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(project.getName()).isEqualTo("Board");
        assertThat(project.getDescription()).isEqualTo("Description");
        assertThat(project.getCreatedAt()).isBetween(before, after);
        assertThat(project.getUpdatedAt()).isEqualTo(project.getCreatedAt());
    }

    @Test
    void touchRefreshesUpdatedAtAndKeepsCreatedAt() {
        Project project = new Project(OWNER_ID, "Board", "Description");
        Instant createdAt = project.getCreatedAt();
        Instant before = Instant.now();

        project.touch();

        Instant after = Instant.now();
        assertThat(project.getUpdatedAt()).isBetween(before, after);
        assertThat(project.getCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    void mutableFieldsCanBeUpdated() {
        Project project = new Project(OWNER_ID, "Board", "Description");

        project.setName("Renamed");
        project.setDescription(null);

        assertThat(project.getName()).isEqualTo("Renamed");
        assertThat(project.getDescription()).isNull();
    }
}
