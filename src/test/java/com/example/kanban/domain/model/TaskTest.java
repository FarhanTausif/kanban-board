package com.example.kanban.domain.model;

import com.example.kanban.domain.exception.InvalidTaskException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskTest {

    private static final Instant CREATED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-12-02T11:30:00Z");
    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

    private static Task newTask() {
        return Task.create(PROJECT_ID, "Write tests", "Cover the invariants",
                WorkflowState.BACKLOG, Priority.MEDIUM, 0, CREATED_AT);
    }

    @Test
    void should_generate_id_and_copy_timestamps_when_task_is_created() {
        Task task = newTask();

        assertThat(task.getId()).isNotNull();
        assertThat(task.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(task.getTitle()).isEqualTo("Write tests");
        assertThat(task.getDescription()).isEqualTo("Cover the invariants");
        assertThat(task.getState()).isEqualTo(WorkflowState.BACKLOG);
        assertThat(task.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(task.getPosition()).isZero();
        assertThat(task.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(task.getUpdatedAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void should_trim_title_when_task_is_created() {
        Task task = Task.create(PROJECT_ID, "   Write tests   ", null,
                WorkflowState.BACKLOG, Priority.LOW, 3, CREATED_AT);

        assertThat(task.getTitle()).isEqualTo("Write tests");
    }

    @Test
    void should_store_null_description_when_description_is_blank() {
        Task task = Task.create(PROJECT_ID, "Write tests", "   ",
                WorkflowState.BACKLOG, Priority.LOW, 0, CREATED_AT);

        assertThat(task.getDescription()).isNull();
    }

    @Test
    void should_accept_title_at_the_maximum_length() {
        String title = "a".repeat(Task.MAX_TITLE_LENGTH);

        Task task = Task.create(PROJECT_ID, title, null, WorkflowState.BACKLOG, Priority.LOW, 0, CREATED_AT);

        assertThat(task.getTitle()).hasSize(Task.MAX_TITLE_LENGTH);
    }

    @Test
    void should_reject_title_above_the_maximum_length() {
        String title = "a".repeat(Task.MAX_TITLE_LENGTH + 1);

        assertThatThrownBy(() -> Task.create(PROJECT_ID, title, null,
                WorkflowState.BACKLOG, Priority.LOW, 0, CREATED_AT))
                .isInstanceOf(InvalidTaskException.class)
                .hasMessageContaining("at most");
    }

    @Test
    void should_reject_null_title_when_task_is_created() {
        assertThatThrownBy(() -> Task.create(PROJECT_ID, null, null,
                WorkflowState.BACKLOG, Priority.LOW, 0, CREATED_AT))
                .isInstanceOf(InvalidTaskException.class)
                .hasMessageContaining("required");
    }

    @Test
    void should_reject_blank_title_when_task_is_created() {
        assertThatThrownBy(() -> Task.create(PROJECT_ID, "   ", null,
                WorkflowState.BACKLOG, Priority.LOW, 0, CREATED_AT))
                .isInstanceOf(InvalidTaskException.class)
                .hasMessageContaining("blank");
    }

    @Test
    void should_reject_null_project_when_task_is_created() {
        assertThatThrownBy(() -> Task.create(null, "Write tests", null,
                WorkflowState.BACKLOG, Priority.LOW, 0, CREATED_AT))
                .isInstanceOf(InvalidTaskException.class)
                .hasMessageContaining("project");
    }

    @Test
    void should_reject_null_state_when_task_is_created() {
        assertThatThrownBy(() -> Task.create(PROJECT_ID, "Write tests", null,
                null, Priority.LOW, 0, CREATED_AT))
                .isInstanceOf(InvalidTaskException.class)
                .hasMessageContaining("state");
    }

    @Test
    void should_reject_null_priority_when_task_is_created() {
        assertThatThrownBy(() -> Task.create(PROJECT_ID, "Write tests", null,
                WorkflowState.BACKLOG, null, 0, CREATED_AT))
                .isInstanceOf(InvalidTaskException.class)
                .hasMessageContaining("priority");
    }

    @Test
    void should_reject_negative_position_when_task_is_created() {
        assertThatThrownBy(() -> Task.create(PROJECT_ID, "Write tests", null,
                WorkflowState.BACKLOG, Priority.LOW, -1, CREATED_AT))
                .isInstanceOf(InvalidTaskException.class)
                .hasMessageContaining("position");
    }

    @Test
    void should_accept_position_zero_when_task_is_created() {
        Task task = Task.create(PROJECT_ID, "Write tests", null,
                WorkflowState.BACKLOG, Priority.LOW, 0, CREATED_AT);

        assertThat(task.getPosition()).isZero();
    }

    @Test
    void should_change_state_and_position_and_advance_updated_at_when_moved() {
        Task task = newTask();

        task.moveTo(WorkflowState.REVIEW, 4, UPDATED_AT);

        assertThat(task.getState()).isEqualTo(WorkflowState.REVIEW);
        assertThat(task.getPosition()).isEqualTo(4);
        assertThat(task.getUpdatedAt()).isEqualTo(UPDATED_AT);
    }

    @Test
    void should_not_change_anything_when_moved_to_the_current_state() {
        Task task = newTask();

        task.moveTo(WorkflowState.BACKLOG, 9, UPDATED_AT);

        assertThat(task.getState()).isEqualTo(WorkflowState.BACKLOG);
        assertThat(task.getPosition()).isZero();
        assertThat(task.getUpdatedAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void should_reject_negative_position_when_moving_and_leave_task_untouched() {
        Task task = newTask();

        assertThatThrownBy(() -> task.moveTo(WorkflowState.DONE, -1, UPDATED_AT))
                .isInstanceOf(InvalidTaskException.class)
                .hasMessageContaining("position");

        assertThat(task.getState()).isEqualTo(WorkflowState.BACKLOG);
        assertThat(task.getPosition()).isZero();
        assertThat(task.getUpdatedAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void should_reject_null_state_when_moving_and_leave_task_untouched() {
        Task task = newTask();

        assertThatThrownBy(() -> task.moveTo(null, 1, UPDATED_AT))
                .isInstanceOf(InvalidTaskException.class)
                .hasMessageContaining("state");

        assertThat(task.getState()).isEqualTo(WorkflowState.BACKLOG);
        assertThat(task.getUpdatedAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void should_keep_project_reference_immutable_across_updates_and_moves() {
        Task task = newTask();

        task.updateDetails("Edited", null, Priority.URGENT, UPDATED_AT);
        task.moveTo(WorkflowState.IN_PROGRESS, 2, UPDATED_AT);

        assertThat(task.getProjectId()).isEqualTo(PROJECT_ID);
    }

    @Test
    void should_update_title_description_and_priority_when_details_change() {
        Task task = newTask();

        task.updateDetails("  Edited  ", "  New notes  ", Priority.URGENT, UPDATED_AT);

        assertThat(task.getTitle()).isEqualTo("Edited");
        assertThat(task.getDescription()).isEqualTo("New notes");
        assertThat(task.getPriority()).isEqualTo(Priority.URGENT);
        assertThat(task.getUpdatedAt()).isEqualTo(UPDATED_AT);
    }

    @Test
    void should_leave_state_and_position_untouched_when_details_change() {
        Task task = newTask();
        task.moveTo(WorkflowState.REVIEW, 5, CREATED_AT);

        task.updateDetails("Edited", null, Priority.HIGH, UPDATED_AT);

        assertThat(task.getState()).isEqualTo(WorkflowState.REVIEW);
        assertThat(task.getPosition()).isEqualTo(5);
    }

    @Test
    void should_leave_task_untouched_when_an_update_is_rejected() {
        Task task = newTask();

        assertThatThrownBy(() -> task.updateDetails("   ", "Notes", Priority.HIGH, UPDATED_AT))
                .isInstanceOf(InvalidTaskException.class);

        assertThat(task.getTitle()).isEqualTo("Write tests");
        assertThat(task.getDescription()).isEqualTo("Cover the invariants");
        assertThat(task.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(task.getUpdatedAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void should_reject_null_priority_when_details_change() {
        Task task = newTask();

        assertThatThrownBy(() -> task.updateDetails("Edited", null, null, UPDATED_AT))
                .isInstanceOf(InvalidTaskException.class)
                .hasMessageContaining("priority");

        assertThat(task.getPriority()).isEqualTo(Priority.MEDIUM);
    }

    @Test
    void should_keep_stored_values_when_reconstituted() {
        UUID id = UUID.randomUUID();

        Task task = Task.reconstitute(id, PROJECT_ID, "  Stored  ", "  Notes  ",
                WorkflowState.DONE, Priority.HIGH, 7, CREATED_AT, UPDATED_AT);

        assertThat(task.getId()).isEqualTo(id);
        assertThat(task.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(task.getTitle()).isEqualTo("Stored");
        assertThat(task.getDescription()).isEqualTo("Notes");
        assertThat(task.getState()).isEqualTo(WorkflowState.DONE);
        assertThat(task.getPriority()).isEqualTo(Priority.HIGH);
        assertThat(task.getPosition()).isEqualTo(7);
        assertThat(task.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(task.getUpdatedAt()).isEqualTo(UPDATED_AT);
    }

    @Test
    void should_reject_negative_position_when_reconstituting() {
        assertThatThrownBy(() -> Task.reconstitute(UUID.randomUUID(), PROJECT_ID, "Stored", null,
                WorkflowState.DONE, Priority.HIGH, -1, CREATED_AT, UPDATED_AT))
                .isInstanceOf(InvalidTaskException.class);
    }

    @Test
    void should_reject_missing_id_when_reconstituting() {
        assertThatThrownBy(() -> Task.reconstitute(null, PROJECT_ID, "Stored", null,
                WorkflowState.DONE, Priority.HIGH, 0, CREATED_AT, UPDATED_AT))
                .isInstanceOf(NullPointerException.class);
    }
}
