package com.example.kanban.application.service;

import com.example.kanban.application.exception.ProjectNotFoundException;
import com.example.kanban.application.port.out.ProjectRepository;
import com.example.kanban.application.result.ProjectView;
import com.example.kanban.domain.model.Project;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetProjectServiceTest {

    private static final Instant CREATED_AT = Instant.parse("2026-11-30T09:00:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

    @Mock
    private ProjectRepository projects;

    private GetProjectService service;

    @BeforeEach
    void setUp() {
        service = new GetProjectService(projects);
    }

    @Test
    void should_return_the_project_view_when_the_project_exists() {
        Project project = Project.reconstitute(PROJECT_ID, "Demo", "Notes", CREATED_AT, UPDATED_AT);
        when(projects.findById(PROJECT_ID)).thenReturn(Optional.of(project));

        ProjectView view = service.execute(PROJECT_ID);

        assertThat(view.id()).isEqualTo(PROJECT_ID);
        assertThat(view.name()).isEqualTo("Demo");
        assertThat(view.description()).isEqualTo("Notes");
        assertThat(view.createdAt()).isEqualTo(CREATED_AT);
        assertThat(view.updatedAt()).isEqualTo(UPDATED_AT);
    }

    @Test
    void should_throw_when_the_project_does_not_exist() {
        when(projects.findById(PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class)
                .hasMessageContaining(PROJECT_ID.toString());
    }
}
