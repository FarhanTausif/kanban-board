package com.example.kanban.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskTest {

    private static final UUID PROJECT_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");

    @Test
    void builderStoresAllFieldsAndOwnsCreationTimestamps() {
        Instant before = Instant.now();

        Task task = fullBuilder().build();

        Instant after = Instant.now();
        assertThat(task.getId()).isNull();
        assertThat(task.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(task.getTicketNumber()).isEqualTo(7);
        assertThat(task.getTitle()).isEqualTo("Write tests");
        assertThat(task.getDescription()).isEqualTo("Description");
        assertThat(task.getState()).isEqualTo(WorkflowState.BACKLOG);
        assertThat(task.getPriority()).isEqualTo(Priority.HIGH);
        assertThat(task.getPosition()).isEqualTo(3);
        assertThat(task.getCreatedAt()).isBetween(before, after);
        assertThat(task.getUpdatedAt()).isEqualTo(task.getCreatedAt());
    }

    @Test
    void builderAcceptsANullDescription() {
        Task task = fullBuilder().description(null).build();

        assertThat(task.getDescription()).isNull();
    }

    @Test
    void builderRejectsMissingRequiredFields() {
        assertThatThrownBy(() -> fullBuilder().projectId(null).build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("projectId");
        assertThatThrownBy(() -> Task.builder()
                .projectId(PROJECT_ID)
                .title("Write tests")
                .state(WorkflowState.BACKLOG)
                .priority(Priority.HIGH)
                .position(3)
                .build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("ticketNumber");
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
    }

    @Test
    void touchRefreshesUpdatedAtAndKeepsCreatedAt() {
        Task task = fullBuilder().build();
        Instant createdAt = task.getCreatedAt();
        Instant before = Instant.now();

        task.touch();

        Instant after = Instant.now();
        assertThat(task.getUpdatedAt()).isBetween(before, after);
        assertThat(task.getCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    void mutableFieldsCanBeUpdated() {
        Task task = fullBuilder().build();

        task.setTitle("Ship it");
        task.setDescription(null);
        task.setState(WorkflowState.REVIEW);
        task.setPriority(Priority.URGENT);
        task.setPosition(0);

        assertThat(task.getTitle()).isEqualTo("Ship it");
        assertThat(task.getDescription()).isNull();
        assertThat(task.getState()).isEqualTo(WorkflowState.REVIEW);
        assertThat(task.getPriority()).isEqualTo(Priority.URGENT);
        assertThat(task.getPosition()).isZero();
    }

    private Task.Builder fullBuilder() {
        return Task.builder()
                .projectId(PROJECT_ID)
                .ticketNumber(7)
                .title("Write tests")
                .description("Description")
                .state(WorkflowState.BACKLOG)
                .priority(Priority.HIGH)
                .position(3);
    }

    private Task.Builder builderWithoutPosition() {
        return Task.builder()
                .projectId(PROJECT_ID)
                .ticketNumber(7)
                .title("Write tests")
                .description("Description")
                .state(WorkflowState.BACKLOG)
                .priority(Priority.HIGH);
    }
}
