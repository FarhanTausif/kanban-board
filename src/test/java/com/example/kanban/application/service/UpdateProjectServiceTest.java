package com.example.kanban.application.service;

import com.example.kanban.application.command.UpdateProjectCommand;
import com.example.kanban.application.exception.ProjectNotFoundException;
import com.example.kanban.application.port.out.ProjectRepository;
import com.example.kanban.application.result.ProjectView;
import com.example.kanban.domain.exception.InvalidProjectException;
import com.example.kanban.domain.model.Project;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateProjectServiceTest {

    private static final Instant CREATED_AT = Instant.parse("2026-11-30T09:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

    @Mock
    private ProjectRepository projects;

    private UpdateProjectService service;

    @BeforeEach
    void setUp() {
        service = new UpdateProjectService(projects, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void should_update_save_and_return_the_changed_view() {
        Project existing = Project.reconstitute(PROJECT_ID, "Old", "Old notes", CREATED_AT, CREATED_AT);
        when(projects.findById(PROJECT_ID)).thenReturn(Optional.of(existing));
        when(projects.save(any(Project.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProjectView view = service.execute(new UpdateProjectCommand(PROJECT_ID, "  New  ", "  New notes  "));

        assertThat(view.id()).isEqualTo(PROJECT_ID);
        assertThat(view.name()).isEqualTo("New");
        assertThat(view.description()).isEqualTo("New notes");
        assertThat(view.createdAt()).isEqualTo(CREATED_AT);
        assertThat(view.updatedAt()).isEqualTo(NOW);
        verify(projects).save(existing);
    }

    @Test
    void should_throw_when_the_project_does_not_exist() {
        when(projects.findById(PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new UpdateProjectCommand(PROJECT_ID, "New", null)))
                .isInstanceOf(ProjectNotFoundException.class);
        verify(projects, never()).save(any());
    }

    @Test
    void should_reject_a_blank_name_without_saving() {
        Project existing = Project.reconstitute(PROJECT_ID, "Old", null, CREATED_AT, CREATED_AT);
        when(projects.findById(PROJECT_ID)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.execute(new UpdateProjectCommand(PROJECT_ID, "  ", null)))
                .isInstanceOf(InvalidProjectException.class);
        verify(projects, never()).save(any());
        assertThat(existing.getName()).isEqualTo("Old");
    }
}
