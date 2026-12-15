package com.example.kanban.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskTest {

    private static final UUID PROJECT_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID STATE_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID OTHER_STATE_ID = UUID.fromString("66666666-6666-6666-6666-666666666666");
    private static final UUID ASSIGNEE_ID = UUID.fromString("77777777-7777-7777-7777-777777777777");
    private static final UUID REPORTER_ID = UUID.fromString("88888888-8888-8888-8888-888888888888");
    private static final UUID TESTER_ID = UUID.fromString("99999999-9999-9999-9999-999999999999");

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
        assertThat(task.getType()).isEqualTo(TaskType.BUG);
        assertThat(task.getStoryPoints()).isEqualTo(5);
        assertThat(task.getStateId()).isEqualTo(STATE_ID);
        assertThat(task.getPriority()).isEqualTo(Priority.HIGH);
        assertThat(task.getPosition()).isEqualTo(3);
        assertThat(task.getAssigneeId()).isEqualTo(ASSIGNEE_ID);
        assertThat(task.getReporterId()).isEqualTo(REPORTER_ID);
        assertThat(task.getTesterId()).isEqualTo(TESTER_ID);
        assertThat(task.getCreatedAt()).isBetween(before, after);
        assertThat(task.getUpdatedAt()).isEqualTo(task.getCreatedAt());
    }

    @Test
    void builderDefaultsTypeToTaskAndAcceptsNullOptionalFields() {
        Task task = Task.builder()
                .projectId(PROJECT_ID)
                .ticketNumber(1)
                .title("Write tests")
                .stateId(STATE_ID)
                .priority(Priority.MEDIUM)
                .position(0)
                .reporterId(REPORTER_ID)
                .build();

        assertThat(task.getType()).isEqualTo(TaskType.TASK);
        assertThat(task.getDescription()).isNull();
        assertThat(task.getStoryPoints()).isNull();
        assertThat(task.getAssigneeId()).isNull();
        assertThat(task.getTesterId()).isNull();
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
                .stateId(STATE_ID)
                .priority(Priority.HIGH)
                .position(3)
                .reporterId(REPORTER_ID)
                .build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("ticketNumber");
        assertThatThrownBy(() -> fullBuilder().title(null).build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("title");
        assertThatThrownBy(() -> fullBuilder().type(null).build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("type");
        assertThatThrownBy(() -> fullBuilder().stateId(null).build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("stateId");
        assertThatThrownBy(() -> fullBuilder().priority(null).build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("priority");
        assertThatThrownBy(() -> fullBuilder().reporterId(null).build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("reporterId");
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
        task.setType(TaskType.SUB_TASK);
        task.setStoryPoints(2);
        task.setStateId(OTHER_STATE_ID);
        task.setPriority(Priority.URGENT);
        task.setPosition(0);
        task.setAssigneeId(null);
        task.setTesterId(null);

        assertThat(task.getTitle()).isEqualTo("Ship it");
        assertThat(task.getDescription()).isNull();
        assertThat(task.getType()).isEqualTo(TaskType.SUB_TASK);
        assertThat(task.getStoryPoints()).isEqualTo(2);
        assertThat(task.getStateId()).isEqualTo(OTHER_STATE_ID);
        assertThat(task.getPriority()).isEqualTo(Priority.URGENT);
        assertThat(task.getPosition()).isZero();
        assertThat(task.getAssigneeId()).isNull();
        assertThat(task.getTesterId()).isNull();
        assertThat(task.getReporterId()).isEqualTo(REPORTER_ID);
    }

    private Task.Builder fullBuilder() {
        return Task.builder()
                .projectId(PROJECT_ID)
                .ticketNumber(7)
                .title("Write tests")
                .description("Description")
                .type(TaskType.BUG)
                .storyPoints(5)
                .stateId(STATE_ID)
                .priority(Priority.HIGH)
                .position(3)
                .assigneeId(ASSIGNEE_ID)
                .reporterId(REPORTER_ID)
                .testerId(TESTER_ID);
    }

    private Task.Builder builderWithoutPosition() {
        return Task.builder()
                .projectId(PROJECT_ID)
                .ticketNumber(7)
                .title("Write tests")
                .description("Description")
                .stateId(STATE_ID)
                .priority(Priority.HIGH)
                .reporterId(REPORTER_ID);
    }
}
