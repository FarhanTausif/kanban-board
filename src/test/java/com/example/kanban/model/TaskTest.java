package com.example.kanban.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskTest {

    private static final UUID ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID PROJECT_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-01-02T10:00:00Z");

    @Test
    void builderStoresAllFields() {
        Task task = fullBuilder().build();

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
    void builderAcceptsANullDescription() {
        Task task = fullBuilder().description(null).build();

        assertThat(task.getDescription()).isNull();
    }

    @Test
    void builderRejectsMissingRequiredFields() {
        assertThatThrownBy(() -> fullBuilder().id(null).build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("id");
        assertThatThrownBy(() -> fullBuilder().projectId(null).build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("projectId");
        assertThatThrownBy(() -> fullBuilder().title(null).build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("title");
        assertThatThrownBy(() -> fullBuilder().state(null).build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("state");
        assertThatThrownBy(() -> fullBuilder().priority(null).build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("priority");
        assertThatThrownBy(() -> builderWithoutPosition().build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("position");
        assertThatThrownBy(() -> fullBuilder().createdAt(null).build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("createdAt");
        assertThatThrownBy(() -> fullBuilder().updatedAt(null).build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("updatedAt");
    }

    @Test
    void mutableFieldsCanBeUpdated() {
        Task task = fullBuilder().build();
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

    private Task.Builder fullBuilder() {
        return Task.builder()
                .id(ID)
                .projectId(PROJECT_ID)
                .title("Write tests")
                .description("Description")
                .state(WorkflowState.BACKLOG)
                .priority(Priority.HIGH)
                .position(3)
                .createdAt(CREATED_AT)
                .updatedAt(UPDATED_AT);
    }

    private Task.Builder builderWithoutPosition() {
        return Task.builder()
                .id(ID)
                .projectId(PROJECT_ID)
                .title("Write tests")
                .description("Description")
                .state(WorkflowState.BACKLOG)
                .priority(Priority.HIGH)
                .createdAt(CREATED_AT)
                .updatedAt(UPDATED_AT);
    }
}
