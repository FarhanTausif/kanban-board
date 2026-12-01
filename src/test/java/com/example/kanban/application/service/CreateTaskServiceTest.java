package com.example.kanban.application.service;

import com.example.kanban.application.command.CreateTaskCommand;
import com.example.kanban.application.exception.ProjectNotFoundException;
import com.example.kanban.application.port.out.ProjectRepository;
import com.example.kanban.application.port.out.TaskRepository;
import com.example.kanban.domain.exception.InvalidTaskException;
import com.example.kanban.domain.model.Priority;
import com.example.kanban.domain.model.Task;
import com.example.kanban.domain.model.WorkflowState;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateTaskServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final UUID PROJECT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

    @Mock
    private ProjectRepository projects;

    @Mock
    private TaskRepository tasks;

    private CreateTaskService service;

    @BeforeEach
    void setUp() {
        service = new CreateTaskService(projects, tasks, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void should_create_the_task_in_the_backlog_at_the_next_position() {
        when(projects.existsById(PROJECT_ID)).thenReturn(true);
        when(tasks.nextPosition(PROJECT_ID, WorkflowState.BACKLOG)).thenReturn(4);
        when(tasks.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UUID id = service.execute(new CreateTaskCommand(PROJECT_ID, "  Write tests  ", "Notes", Priority.HIGH));

        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        verify(tasks).save(saved.capture());
        Task task = saved.getValue();
        assertThat(id).isEqualTo(task.getId());
        assertThat(task.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(task.getTitle()).isEqualTo("Write tests");
        assertThat(task.getState()).isEqualTo(WorkflowState.BACKLOG);
        assertThat(task.getPriority()).isEqualTo(Priority.HIGH);
        assertThat(task.getPosition()).isEqualTo(4);
        assertThat(task.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void should_default_to_medium_when_the_command_has_no_priority() {
        when(projects.existsById(PROJECT_ID)).thenReturn(true);
        when(tasks.nextPosition(PROJECT_ID, WorkflowState.BACKLOG)).thenReturn(0);
        when(tasks.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.execute(new CreateTaskCommand(PROJECT_ID, "Write tests", null, null));

        ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
        verify(tasks).save(saved.capture());
        assertThat(saved.getValue().getPriority()).isEqualTo(Priority.MEDIUM);
    }

    @Test
    void should_throw_when_the_project_does_not_exist() {
        when(projects.existsById(PROJECT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.execute(
                new CreateTaskCommand(PROJECT_ID, "Write tests", null, Priority.LOW)))
                .isInstanceOf(ProjectNotFoundException.class);

        verifyNoInteractions(tasks);
    }

    @Test
    void should_reject_a_blank_title_without_saving() {
        when(projects.existsById(PROJECT_ID)).thenReturn(true);
        when(tasks.nextPosition(PROJECT_ID, WorkflowState.BACKLOG)).thenReturn(0);

        assertThatThrownBy(() -> service.execute(
                new CreateTaskCommand(PROJECT_ID, "   ", null, Priority.LOW)))
                .isInstanceOf(InvalidTaskException.class);

        verify(tasks, never()).save(any());
    }
}
