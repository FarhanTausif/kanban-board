package com.example.kanban.application.service;

import com.example.kanban.application.command.CreateProjectCommand;
import com.example.kanban.application.port.out.ProjectRepository;
import com.example.kanban.domain.exception.InvalidProjectException;
import com.example.kanban.domain.model.Project;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateProjectServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Mock
    private ProjectRepository projects;

    private CreateProjectService service;

    @BeforeEach
    void setUp() {
        service = new CreateProjectService(projects, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void should_save_a_project_with_the_clock_timestamp_and_return_its_id() {
        when(projects.save(any(Project.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UUID id = service.execute(new CreateProjectCommand("  Demo  ", "  Notes  "));

        ArgumentCaptor<Project> saved = ArgumentCaptor.forClass(Project.class);
        verify(projects).save(saved.capture());
        assertThat(id).isEqualTo(saved.getValue().getId());
        assertThat(saved.getValue().getName()).isEqualTo("Demo");
        assertThat(saved.getValue().getDescription()).isEqualTo("Notes");
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(NOW);
        assertThat(saved.getValue().getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void should_reject_a_blank_name_without_saving() {
        assertThatThrownBy(() -> service.execute(new CreateProjectCommand("   ", null)))
                .isInstanceOf(InvalidProjectException.class);

        verify(projects, never()).save(any());
    }
}
