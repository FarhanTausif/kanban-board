package com.example.kanban.domain.model;

import com.example.kanban.domain.exception.InvalidProjectException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProjectTest {

    private static final Instant CREATED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-12-02T11:30:00Z");

    @Test
    void should_generate_id_and_copy_timestamps_when_project_is_created() {
        Project project = Project.create("Demo", "First board", CREATED_AT);

        assertThat(project.getId()).isNotNull();
        assertThat(project.getName()).isEqualTo("Demo");
        assertThat(project.getDescription()).isEqualTo("First board");
        assertThat(project.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(project.getUpdatedAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void should_generate_distinct_ids_when_two_projects_are_created() {
        Project first = Project.create("Same name", null, CREATED_AT);
        Project second = Project.create("Same name", null, CREATED_AT);

        assertThat(first.getId()).isNotEqualTo(second.getId());
    }

    @Test
    void should_trim_name_when_project_is_created() {
        Project project = Project.create("   Demo   ", null, CREATED_AT);

        assertThat(project.getName()).isEqualTo("Demo");
    }

    @Test
    void should_reject_null_name_when_project_is_created() {
        assertThatThrownBy(() -> Project.create(null, null, CREATED_AT))
                .isInstanceOf(InvalidProjectException.class)
                .hasMessageContaining("required");
    }

    @Test
    void should_reject_blank_name_when_project_is_created() {
        assertThatThrownBy(() -> Project.create("   ", null, CREATED_AT))
                .isInstanceOf(InvalidProjectException.class)
                .hasMessageContaining("blank");
    }

    @Test
    void should_accept_name_at_the_maximum_length() {
        String name = "a".repeat(Project.MAX_NAME_LENGTH);

        Project project = Project.create(name, null, CREATED_AT);

        assertThat(project.getName()).hasSize(Project.MAX_NAME_LENGTH);
    }

    @Test
    void should_reject_name_above_the_maximum_length() {
        String name = "a".repeat(Project.MAX_NAME_LENGTH + 1);

        assertThatThrownBy(() -> Project.create(name, null, CREATED_AT))
                .isInstanceOf(InvalidProjectException.class)
                .hasMessageContaining("at most");
    }

    @Test
    void should_reject_whitespace_padded_name_above_the_maximum_length() {
        String padded = "  " + "a".repeat(Project.MAX_NAME_LENGTH + 1) + "  ";

        assertThatThrownBy(() -> Project.create(padded, null, CREATED_AT))
                .isInstanceOf(InvalidProjectException.class);
    }

    @Test
    void should_keep_description_when_present() {
        Project project = Project.create("Demo", "  First board  ", CREATED_AT);

        assertThat(project.getDescription()).isEqualTo("First board");
    }

    @Test
    void should_store_null_description_when_description_is_blank() {
        Project project = Project.create("Demo", "   ", CREATED_AT);

        assertThat(project.getDescription()).isNull();
    }

    @Test
    void should_update_name_and_description_and_advance_updated_at() {
        Project project = Project.create("Demo", "First board", CREATED_AT);

        project.update("  Renamed  ", "  Second board  ", UPDATED_AT);

        assertThat(project.getName()).isEqualTo("Renamed");
        assertThat(project.getDescription()).isEqualTo("Second board");
        assertThat(project.getUpdatedAt()).isEqualTo(UPDATED_AT);
    }

    @Test
    void should_preserve_id_and_created_at_across_an_update() {
        Project project = Project.create("Demo", null, CREATED_AT);
        UUID id = project.getId();

        project.update("Renamed", null, UPDATED_AT);

        assertThat(project.getId()).isEqualTo(id);
        assertThat(project.getCreatedAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void should_leave_project_untouched_when_update_is_rejected() {
        Project project = Project.create("Demo", "First board", CREATED_AT);

        assertThatThrownBy(() -> project.update("   ", "Second board", UPDATED_AT))
                .isInstanceOf(InvalidProjectException.class);

        assertThat(project.getName()).isEqualTo("Demo");
        assertThat(project.getDescription()).isEqualTo("First board");
        assertThat(project.getUpdatedAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void should_clear_description_when_updated_with_blank_text() {
        Project project = Project.create("Demo", "First board", CREATED_AT);

        project.update("Demo", "  ", UPDATED_AT);

        assertThat(project.getDescription()).isNull();
    }

    @Test
    void should_keep_stored_values_when_reconstituted() {
        UUID id = UUID.randomUUID();

        Project project = Project.reconstitute(id, "  Stored  ", "  Notes  ", CREATED_AT, UPDATED_AT);

        assertThat(project.getId()).isEqualTo(id);
        assertThat(project.getName()).isEqualTo("Stored");
        assertThat(project.getDescription()).isEqualTo("Notes");
        assertThat(project.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(project.getUpdatedAt()).isEqualTo(UPDATED_AT);
    }

    @Test
    void should_reject_blank_name_when_reconstituting() {
        assertThatThrownBy(() -> Project.reconstitute(UUID.randomUUID(), " ", null, CREATED_AT, UPDATED_AT))
                .isInstanceOf(InvalidProjectException.class);
    }

    @Test
    void should_reject_missing_id_when_reconstituting() {
        assertThatThrownBy(() -> Project.reconstitute(null, "Demo", null, CREATED_AT, UPDATED_AT))
                .isInstanceOf(NullPointerException.class);
    }
}
