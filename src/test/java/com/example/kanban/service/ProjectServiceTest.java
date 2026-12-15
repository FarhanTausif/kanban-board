package com.example.kanban.service;

import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.ProjectResponse;
import com.example.kanban.dto.ProjectSummaryResponse;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.exception.ProjectPrefixAlreadyUsedException;
import com.example.kanban.model.Project;
import com.example.kanban.model.WorkflowStateDefinition;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.TaskRepository;
import com.example.kanban.repository.WorkflowStateRepository;
import com.example.kanban.support.TestEntities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PROJECT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID OTHER_PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final Instant NOW = Instant.parse("2026-02-01T09:00:00Z");

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private WorkflowStateRepository workflowStateRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    private ProjectService projectService;

    @BeforeEach
    void setUp() {
        projectService = new ProjectService(projectRepository, taskRepository, workflowStateRepository,
                currentUserProvider);
        lenient().when(projectRepository.saveAndFlush(any(Project.class)))
                .thenAnswer(invocation -> TestEntities.withId(invocation.getArgument(0), PROJECT_ID));
    }

    @Test
    void createProjectResolvesOwnerFromProviderAndNormalizesPrefixAndName() {
        when(currentUserProvider.currentUserId()).thenReturn(OWNER_ID);

        Instant before = Instant.now();
        CreatedResponse response = projectService.createProject(
                new ProjectRequest("  Board  ", "Description", "  kan  "));
        Instant after = Instant.now();

        ArgumentCaptor<Project> saved = ArgumentCaptor.forClass(Project.class);
        verify(projectRepository).saveAndFlush(saved.capture());
        Project project = saved.getValue();
        assertThat(response.id()).isEqualTo(PROJECT_ID);
        assertThat(project.getId()).isEqualTo(response.id());
        assertThat(project.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(project.getProjectPrefix()).isEqualTo("KAN");
        assertThat(project.getTicketCounter()).isZero();
        assertThat(project.getName()).isEqualTo("Board");
        assertThat(project.getDescription()).isEqualTo("Description");
        assertThat(project.getCreatedAt()).isBetween(before, after);
        assertThat(project.getUpdatedAt()).isEqualTo(project.getCreatedAt());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<WorkflowStateDefinition>> states = ArgumentCaptor.forClass(List.class);
        verify(workflowStateRepository).saveAll(states.capture());
        assertThat(states.getValue()).extracting(WorkflowStateDefinition::getProjectId)
                .containsOnly(PROJECT_ID);
        assertThat(states.getValue()).extracting(WorkflowStateDefinition::getName)
                .containsExactly("Backlog", "To Do", "In Progress", "Review", "Verification", "Blocked", "Done");
        assertThat(states.getValue()).extracting(WorkflowStateDefinition::getPosition)
                .containsExactly(0, 1, 2, 3, 4, 5, 6);
    }

    @Test
    void createProjectRejectsBlankName() {
        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest("   ", null, "KAN")))
                .isInstanceOf(IllegalArgumentException.class);
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void createProjectRejectsAnInvalidPrefix() {
        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest("Board", null, "1")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("projectPrefix");
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void createProjectRejectsAnAlreadyUsedPrefix() {
        when(projectRepository.existsByProjectPrefix("KAN")).thenReturn(true);

        assertThatThrownBy(() -> projectService.createProject(new ProjectRequest("Board", null, "kan")))
                .isInstanceOf(ProjectPrefixAlreadyUsedException.class);
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(workflowStateRepository);
    }

    @Test
    void getProjectMapsEntityToResponse() {
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project()));

        ProjectResponse response = projectService.getProject(PROJECT_ID);

        assertThat(response.id()).isEqualTo(PROJECT_ID);
        assertThat(response.projectPrefix()).isEqualTo("BOARD");
        assertThat(response.name()).isEqualTo("Board");
        assertThat(response.description()).isEqualTo("Description");
        assertThat(response.createdAt()).isEqualTo(NOW.minusSeconds(60));
        assertThat(response.updatedAt()).isEqualTo(NOW);
    }

    @Test
    void getProjectThrowsWhenMissing() {
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.getProject(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
    }

    @Test
    void updateProjectChangesMutableFieldsAndTimestamp() {
        Project project = project();
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project));

        Instant before = Instant.now();
        ProjectResponse response = projectService.updateProject(PROJECT_ID,
                new ProjectRequest("  Renamed  ", "New description", null));
        Instant after = Instant.now();

        assertThat(response.name()).isEqualTo("Renamed");
        assertThat(response.description()).isEqualTo("New description");
        assertThat(response.projectPrefix()).isEqualTo("BOARD");
        assertThat(response.createdAt()).isEqualTo(NOW.minusSeconds(60));
        assertThat(response.updatedAt()).isBetween(before, after);
        verify(projectRepository).save(project);
    }

    @Test
    void updateProjectThrowsWhenMissing() {
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.updateProject(PROJECT_ID,
                new ProjectRequest("Board", null, null)))
                .isInstanceOf(ProjectNotFoundException.class);
    }

    @Test
    void deleteProjectDeletesTasksThenStatesBeforeTheProject() {
        when(projectRepository.existsById(PROJECT_ID)).thenReturn(true);

        projectService.deleteProject(PROJECT_ID);

        InOrder order = inOrder(taskRepository, workflowStateRepository, projectRepository);
        order.verify(taskRepository).deleteByProjectId(PROJECT_ID);
        order.verify(workflowStateRepository).deleteByProjectId(PROJECT_ID);
        order.verify(projectRepository).deleteById(PROJECT_ID);
    }

    @Test
    void deleteProjectThrowsWhenMissingAndDeletesNothing() {
        when(projectRepository.existsById(PROJECT_ID)).thenReturn(false);

        assertThatThrownBy(() -> projectService.deleteProject(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
        verifyNoInteractions(taskRepository, workflowStateRepository);
    }

    @Test
    void listProjectsMergesTaskCountsAndKeepsRepositoryOrder() {
        Project first = project(PROJECT_ID, "Alpha");
        Project second = project(OTHER_PROJECT_ID, "Beta");
        when(projectRepository.findAllOrderedByName()).thenReturn(List.of(first, second));
        TaskRepository.ProjectTaskCount count = mock(TaskRepository.ProjectTaskCount.class);
        when(count.getProjectId()).thenReturn(PROJECT_ID);
        when(count.getTotal()).thenReturn(3L);
        when(taskRepository.countByProject()).thenReturn(List.of(count));

        List<ProjectSummaryResponse> summaries = projectService.listProjects();

        assertThat(summaries).extracting(ProjectSummaryResponse::name).containsExactly("Alpha", "Beta");
        assertThat(summaries).extracting(ProjectSummaryResponse::projectPrefix).containsExactly("ALPHA", "BETA");
        assertThat(summaries).extracting(ProjectSummaryResponse::taskCount).containsExactly(3L, 0L);
    }

    private Project project() {
        return project(PROJECT_ID, "Board");
    }

    private Project project(UUID id, String name) {
        Project project = new Project(OWNER_ID, name.toUpperCase(), name, "Description");
        return TestEntities.withAudit(project, id, NOW.minusSeconds(60), NOW);
    }
}
