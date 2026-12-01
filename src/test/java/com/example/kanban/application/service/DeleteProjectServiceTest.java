package com.example.kanban.application.service;

import com.example.kanban.application.exception.ProjectNotFoundException;
import com.example.kanban.application.port.out.ProjectRepository;
import com.example.kanban.application.port.out.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeleteProjectServiceTest {

    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

    @Mock
    private ProjectRepository projects;

    @Mock
    private TaskRepository tasks;

    private DeleteProjectService service;

    @BeforeEach
    void setUp() {
        service = new DeleteProjectService(projects, tasks);
    }

    @Test
    void should_delete_the_tasks_before_the_project() {
        when(projects.existsById(PROJECT_ID)).thenReturn(true);

        service.execute(PROJECT_ID);

        InOrder order = inOrder(tasks, projects);
        order.verify(tasks).deleteByProjectId(PROJECT_ID);
        order.verify(projects).deleteById(PROJECT_ID);
    }

    @Test
    void should_throw_and_delete_nothing_when_the_project_does_not_exist() {
        when(projects.existsById(PROJECT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.execute(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);

        verify(tasks, never()).deleteByProjectId(any());
        verify(projects, never()).deleteById(any());
    }
}
