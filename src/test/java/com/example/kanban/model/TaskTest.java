package com.example.kanban.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TaskTest {

    private static final UUID ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID PROJECT_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-01-02T10:00:00Z");

    @Test
    void constructorStoresAllFields() {
        Task task = new Task(ID, PROJECT_ID, "Write tests", "Description", WorkflowState.BACKLOG,
                Priority.HIGH, 3, CREATED_AT, UPDATED_AT);

        assertThat(task.getId()).isEqualTo(ID);
        assertThat(task.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(task.getTitle()).isEqualTo("Write tests");
        assertThat(task.getDescription()).isEqualTo("Description");
        assertThat(task.getState()).isEqualTo(WorkflowState.BACKLOG);
        assertThat(task.getPriority()).isEqualTo(Priority.HIGH);
        assertThat(task.getPosition()).isEqualTo(3);
        assertThat(task.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(task.getUpdatedAt()).isEqualTo(UPDATED_AT);
    }

    @Test
    void mutableFieldsCanBeUpdated() {
        Task task = new Task(ID, PROJECT_ID, "Write tests", "Description", WorkflowState.BACKLOG,
                Priority.HIGH, 3, CREATED_AT, UPDATED_AT);
        Instant later = Instant.parse("2026-01-03T10:00:00Z");

        task.setTitle("Ship it");
        task.setDescription(null);
        task.setState(WorkflowState.REVIEW);
        task.setPriority(Priority.URGENT);
        task.setPosition(0);
        task.setUpdatedAt(later);

        assertThat(task.getTitle()).isEqualTo("Ship it");
        assertThat(task.getDescription()).isNull();
        assertThat(task.getState()).isEqualTo(WorkflowState.REVIEW);
        assertThat(task.getPriority()).isEqualTo(Priority.URGENT);
        assertThat(task.getPosition()).isZero();
        assertThat(task.getUpdatedAt()).isEqualTo(later);
        assertThat(task.getCreatedAt()).isEqualTo(CREATED_AT);
    }
}
