package com.example.kanban.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectTest {

    private static final UUID ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OWNER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-01-02T10:00:00Z");

    @Test
    void constructorStoresAllFields() {
        Project project = new Project(ID, OWNER_ID, "Board", "Description", CREATED_AT, UPDATED_AT);

        assertThat(project.getId()).isEqualTo(ID);
        assertThat(project.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(project.getName()).isEqualTo("Board");
        assertThat(project.getDescription()).isEqualTo("Description");
        assertThat(project.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(project.getUpdatedAt()).isEqualTo(UPDATED_AT);
    }

    @Test
    void mutableFieldsCanBeUpdated() {
        Project project = new Project(ID, OWNER_ID, "Board", "Description", CREATED_AT, UPDATED_AT);
        Instant later = Instant.parse("2026-01-03T10:00:00Z");

        project.setName("Renamed");
        project.setDescription(null);
        project.setUpdatedAt(later);

        assertThat(project.getName()).isEqualTo("Renamed");
        assertThat(project.getDescription()).isNull();
        assertThat(project.getUpdatedAt()).isEqualTo(later);
        assertThat(project.getCreatedAt()).isEqualTo(CREATED_AT);
    }
}
