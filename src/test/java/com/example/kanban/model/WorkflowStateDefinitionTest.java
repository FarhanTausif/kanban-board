package com.example.kanban.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WorkflowStateDefinitionTest {

    private static final UUID PROJECT_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");

    @Test
    void constructorStoresFieldsAndOwnsCreationTimestamps() {
        Instant before = Instant.now();

        WorkflowStateDefinition state = new WorkflowStateDefinition(PROJECT_ID, "Backlog", 0);

        Instant after = Instant.now();
        assertThat(state.getId()).isNull();
        assertThat(state.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(state.getName()).isEqualTo("Backlog");
        assertThat(state.getPosition()).isZero();
        assertThat(state.getCreatedAt()).isBetween(before, after);
        assertThat(state.getUpdatedAt()).isEqualTo(state.getCreatedAt());
    }

    @Test
    void touchRefreshesUpdatedAtAndKeepsCreatedAt() {
        WorkflowStateDefinition state = new WorkflowStateDefinition(PROJECT_ID, "Backlog", 0);
        Instant createdAt = state.getCreatedAt();
        Instant before = Instant.now();

        state.touch();

        Instant after = Instant.now();
        assertThat(state.getUpdatedAt()).isBetween(before, after);
        assertThat(state.getCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    void mutableFieldsCanBeRenamedAndRepositioned() {
        WorkflowStateDefinition state = new WorkflowStateDefinition(PROJECT_ID, "Backlog", 0);

        state.setName("To Do");
        state.setPosition(2);

        assertThat(state.getName()).isEqualTo("To Do");
        assertThat(state.getPosition()).isEqualTo(2);
    }
}
