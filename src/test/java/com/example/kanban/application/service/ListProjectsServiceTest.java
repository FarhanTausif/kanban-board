package com.example.kanban.application.service;

import com.example.kanban.application.port.out.ProjectRepository;
import com.example.kanban.application.port.out.TaskRepository;
import com.example.kanban.application.result.ProjectSummary;
import com.example.kanban.domain.model.Project;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListProjectsServiceTest {

    private static final Instant CREATED_AT = Instant.parse("2026-11-30T09:00:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final UUID FIRST_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID SECOND_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a2");

    @Mock
    private ProjectRepository projects;

    @Mock
    private TaskRepository tasks;

    private ListProjectsService service;

    @BeforeEach
    void setUp() {
        service = new ListProjectsService(projects, tasks);
    }

    @Test
    void should_join_task_counts_and_keep_the_repository_order() {
        Project first = Project.reconstitute(FIRST_ID, "Alpha", "Notes", CREATED_AT, UPDATED_AT);
        Project second = Project.reconstitute(SECOND_ID, "Beta", null, CREATED_AT, CREATED_AT);
        when(projects.findAllOrderedByName()).thenReturn(List.of(first, second));
        when(tasks.countByProject()).thenReturn(Map.of(FIRST_ID, 3L));

        List<ProjectSummary> summaries = service.execute();

        assertThat(summaries).extracting(ProjectSummary::name).containsExactly("Alpha", "Beta");
        assertThat(summaries.get(0).taskCount()).isEqualTo(3L);
        assertThat(summaries.get(1).taskCount()).isZero();
        assertThat(summaries.get(0).updatedAt()).isEqualTo(UPDATED_AT);
    }

    @Test
    void should_return_an_empty_list_when_no_projects_exist() {
        when(projects.findAllOrderedByName()).thenReturn(List.of());
        when(tasks.countByProject()).thenReturn(Map.of());

        assertThat(service.execute()).isEmpty();
    }
}
