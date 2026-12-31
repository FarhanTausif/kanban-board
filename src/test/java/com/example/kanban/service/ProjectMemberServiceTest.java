package com.example.kanban.service;

import com.example.kanban.dto.AddProjectMemberRequest;
import com.example.kanban.dto.ProjectMemberResponse;
import com.example.kanban.dto.UserSummaryResponse;
import com.example.kanban.exception.ForbiddenOperationException;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.ProjectMemberNotFoundException;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.model.Priority;
import com.example.kanban.model.Project;
import com.example.kanban.model.ProjectMember;
import com.example.kanban.model.Task;
import com.example.kanban.model.User;
import com.example.kanban.model.UserRole;
import com.example.kanban.repository.ProjectMemberRepository;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.TaskRepository;
import com.example.kanban.repository.UserRepository;
import com.example.kanban.support.TestEntities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectMemberServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MEMBER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID ADDABLE_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID DISABLED_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID PROJECT_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID MEMBERSHIP_ID = UUID.fromString("66666666-6666-6666-6666-666666666666");
    private static final UUID ADMIN_ID = UUID.fromString("77777777-7777-7777-7777-777777777777");
    private static final UUID STATE_ID = UUID.fromString("88888888-8888-8888-8888-888888888888");

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    private ProjectMemberService service;

    @BeforeEach
    void setUp() {
        service = new ProjectMemberService(projectRepository, projectMemberRepository, userRepository,
                taskRepository, currentUserProvider);
        lenient().when(currentUserProvider.currentUserId()).thenReturn(OWNER_ID);
        lenient().when(currentUserProvider.currentUserRole()).thenReturn(UserRole.PROJECT_MANAGER);
    }

    @Test
    void listMembersMapsUsernamesInMembershipOrder() {
        Project project = project(OWNER_ID, "KAN", "Board");
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project));
        ProjectMember member = member(MEMBER_ID);
        when(projectMemberRepository.findByProjectIdOrderByCreatedAtAscIdAsc(PROJECT_ID))
                .thenReturn(List.of(member));
        when(userRepository.findAllById(anyCollection())).thenReturn(List.of(
                TestEntities.withId(new User("bob", "bob@example.test", "hash", UserRole.USER, true),
                        MEMBER_ID)));

        List<ProjectMemberResponse> members = service.listMembers(PROJECT_ID);

        assertThat(members).hasSize(1);
        ProjectMemberResponse response = members.getFirst();
        assertThat(response.id()).isEqualTo(MEMBERSHIP_ID);
        assertThat(response.projectId()).isEqualTo(PROJECT_ID);
        assertThat(response.userId()).isEqualTo(MEMBER_ID);
        assertThat(response.username()).isEqualTo("bob");
        assertThat(response.createdAt()).isEqualTo(member.getCreatedAt());
    }

    @Test
    void listMembersReturnsEmptyWithoutReadingUsersWhenThereAreNoMembers() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));
        when(projectMemberRepository.findByProjectIdOrderByCreatedAtAscIdAsc(PROJECT_ID))
                .thenReturn(List.of());

        assertThat(service.listMembers(PROJECT_ID)).isEmpty();
        verifyNoInteractions(userRepository);
    }

    @Test
    void listMembersUsesGlobalLookupForAdministrators() {
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.ADMIN);
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));
        when(projectMemberRepository.findByProjectIdOrderByCreatedAtAscIdAsc(PROJECT_ID)).thenReturn(List.of());

        assertThat(service.listMembers(PROJECT_ID)).isEmpty();
        verify(projectRepository, never()).findAccessibleByUser(any(), any());
    }

    @Test
    void listMembersHidesInaccessibleProjectAsMissing() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.listMembers(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
        verifyNoInteractions(projectMemberRepository, userRepository);
    }

    @Test
    void canManageMembersAllowsOwnerAdministratorsAndProjectManagers() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));
        assertThat(service.canManageMembers(PROJECT_ID)).isTrue();

        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.USER);
        when(currentUserProvider.currentUserId()).thenReturn(MEMBER_ID);
        when(projectRepository.findAccessibleByUser(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));
        assertThat(service.canManageMembers(PROJECT_ID)).isFalse();

        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.ADMIN);
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));
        assertThat(service.canManageMembers(PROJECT_ID)).isTrue();
    }

    @Test
    void listAddableUsersExcludesOwnerMembersAndDisabledAccounts() {
        Project project = project(OWNER_ID, "KAN", "Board");
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdOrderByCreatedAtAscIdAsc(PROJECT_ID))
                .thenReturn(List.of(member(MEMBER_ID)));
        when(userRepository.findAllOrderedByUsername()).thenReturn(List.of(
                user(OWNER_ID, "owner", true),
                user(MEMBER_ID, "bob", true),
                user(ADDABLE_ID, "carol", true),
                user(DISABLED_ID, "dave", false)));

        List<UserSummaryResponse> addable = service.listAddableUsers(PROJECT_ID);

        assertThat(addable).containsExactly(new UserSummaryResponse(ADDABLE_ID, "carol"));
        verify(projectMemberRepository, never()).save(any());
    }

    @Test
    void listAssignableUsersForRegularMembersIncludesOnlyActiveAccessibleAccounts() {
        Project project = project(OWNER_ID, "KAN", "Board");
        when(currentUserProvider.currentUserId()).thenReturn(MEMBER_ID);
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.USER);
        when(projectRepository.findAccessibleByUser(PROJECT_ID, MEMBER_ID)).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdOrderByCreatedAtAscIdAsc(PROJECT_ID))
                .thenReturn(List.of(member(MEMBER_ID)));
        when(userRepository.findAllOrderedByUsername()).thenReturn(List.of(
                user(ADDABLE_ID, "carol", UserRole.USER, true),
                user(OWNER_ID, "owner", UserRole.USER, true),
                user(MEMBER_ID, "bob", UserRole.USER, true),
                user(ADMIN_ID, "admin", UserRole.ADMIN, true),
                user(DISABLED_ID, "dave", UserRole.USER, false)));

        List<UserSummaryResponse> assignable = service.listAssignableUsers(PROJECT_ID);

        assertThat(assignable).containsExactly(
                new UserSummaryResponse(OWNER_ID, "owner"),
                new UserSummaryResponse(MEMBER_ID, "bob"),
                new UserSummaryResponse(ADMIN_ID, "admin"));
        verify(projectMemberRepository).findByProjectIdOrderByCreatedAtAscIdAsc(PROJECT_ID);
        verify(projectMemberRepository, never()).save(any());
    }

    @Test
    void listAssignableUsersForManagersAndAdminsIncludesEveryActiveAccount() {
        Project project = project(OWNER_ID, "KAN", "Board");
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project));
        when(userRepository.findAllOrderedByUsername()).thenReturn(List.of(
                user(ADDABLE_ID, "carol", UserRole.USER, true),
                user(DISABLED_ID, "dave", UserRole.USER, false),
                user(OWNER_ID, "owner", UserRole.PROJECT_MANAGER, true)));

        assertThat(service.listAssignableUsers(PROJECT_ID)).containsExactly(
                new UserSummaryResponse(ADDABLE_ID, "carol"),
                new UserSummaryResponse(OWNER_ID, "owner"));
        verify(projectMemberRepository, never()).findByProjectIdOrderByCreatedAtAscIdAsc(any());

        when(currentUserProvider.currentUserId()).thenReturn(ADMIN_ID);
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.ADMIN);
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project));

        assertThat(service.listAssignableUsers(PROJECT_ID)).containsExactly(
                new UserSummaryResponse(ADDABLE_ID, "carol"),
                new UserSummaryResponse(OWNER_ID, "owner"));
        verify(projectRepository).findById(PROJECT_ID);
    }

    @Test
    void assignOutsideProjectMembersAllowedOnlyForManagersAndAdminsWithProjectAccess() {
        Project project = project(OWNER_ID, "KAN", "Board");
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID)).thenReturn(Optional.of(project));

        assertThat(service.canAssignOutsideProjectMembers(PROJECT_ID)).isTrue();

        when(currentUserProvider.currentUserId()).thenReturn(MEMBER_ID);
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.USER);
        when(projectRepository.findAccessibleByUser(PROJECT_ID, MEMBER_ID)).thenReturn(Optional.of(project));

        assertThat(service.canAssignOutsideProjectMembers(PROJECT_ID)).isFalse();

        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.ADMIN);
        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.of(project));

        assertThat(service.canAssignOutsideProjectMembers(PROJECT_ID)).isTrue();

        when(projectRepository.findById(PROJECT_ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.canAssignOutsideProjectMembers(PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
    }

    @Test
    void countMemberTicketReferencesCoversReporterAssigneeTesterAndCountsEachTicketOnce() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));
        when(projectMemberRepository.findByProjectIdOrderByCreatedAtAscIdAsc(PROJECT_ID))
                .thenReturn(List.of(member(MEMBER_ID), member(ADDABLE_ID)));
        when(taskRepository.findAllForProject(PROJECT_ID)).thenReturn(List.of(
                task(1, MEMBER_ID, MEMBER_ID, ADDABLE_ID),
                task(2, OWNER_ID, MEMBER_ID, null),
                task(3, ADDABLE_ID, null, null)));

        Map<UUID, Long> counts = service.countMemberTicketReferences(PROJECT_ID);

        assertThat(counts)
                .containsEntry(MEMBER_ID, 2L)
                .containsEntry(ADDABLE_ID, 2L)
                .doesNotContainKey(OWNER_ID);
    }

    @Test
    void countMemberTicketReferencesSkipsTaskReadsWhenThereAreNoMembers() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));
        when(projectMemberRepository.findByProjectIdOrderByCreatedAtAscIdAsc(PROJECT_ID))
                .thenReturn(List.of());

        assertThat(service.countMemberTicketReferences(PROJECT_ID)).isEmpty();
        verifyNoInteractions(taskRepository);
    }

    @Test
    void listAddableUsersRequiresMemberManagementPermission() {
        when(currentUserProvider.currentUserId()).thenReturn(MEMBER_ID);
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.USER);
        when(projectRepository.findAccessibleByUser(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));

        assertThatThrownBy(() -> service.listAddableUsers(PROJECT_ID))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("manage members");
        verifyNoInteractions(userRepository);
    }

    @Test
    void addMemberPersistsTheGrantAndReturnsTheDirectoryUsername() {
        Project project = project(OWNER_ID, "KAN", "Board");
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(project));
        when(userRepository.findById(MEMBER_ID)).thenReturn(Optional.of(
                new User("bob", "bob@example.test", "hash", UserRole.USER, true)));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, MEMBER_ID)).thenReturn(false);
        when(projectMemberRepository.save(any(ProjectMember.class))).thenAnswer(invocation ->
                TestEntities.withId(invocation.getArgument(0), MEMBERSHIP_ID));

        ProjectMemberResponse response = service.addMember(PROJECT_ID,
                new AddProjectMemberRequest(MEMBER_ID));

        ArgumentCaptor<ProjectMember> saved = ArgumentCaptor.forClass(ProjectMember.class);
        verify(projectMemberRepository).save(saved.capture());
        assertThat(saved.getValue().getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(saved.getValue().getUserId()).isEqualTo(MEMBER_ID);
        assertThat(response.id()).isEqualTo(MEMBERSHIP_ID);
        assertThat(response.projectId()).isEqualTo(PROJECT_ID);
        assertThat(response.userId()).isEqualTo(MEMBER_ID);
        assertThat(response.username()).isEqualTo("bob");
    }

    @Test
    void addMemberLocksTheProjectRowSoConcurrentAddsSerializeM1() {
        Project project = project(OWNER_ID, "KAN", "Board");
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(project));
        when(userRepository.findById(MEMBER_ID)).thenReturn(Optional.of(
                new User("bob", "bob@example.test", "hash", UserRole.USER, true)));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, MEMBER_ID)).thenReturn(false);
        when(projectMemberRepository.save(any(ProjectMember.class))).thenAnswer(invocation ->
                TestEntities.withId(invocation.getArgument(0), MEMBERSHIP_ID));

        service.addMember(PROJECT_ID, new AddProjectMemberRequest(MEMBER_ID));

        // M1: the project row is locked (PESSIMISTIC_WRITE) before the membership check/insert, so
        // concurrent add requests serialize per project instead of both passing and one hitting the
        // unique constraint with a server error.
        verify(projectRepository).findAccessibleByUserForUpdate(PROJECT_ID, OWNER_ID);
    }

    @Test
    void addMemberRejectsMissingBodyAndUserId() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));

        assertThatThrownBy(() -> service.addMember(PROJECT_ID, null))
                .isInstanceOf(InvalidRequestException.class)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("userId");
        assertThatThrownBy(() -> service.addMember(PROJECT_ID, new AddProjectMemberRequest(null)))
                .isInstanceOf(InvalidRequestException.class)
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("userId");
        verify(projectMemberRepository, never()).save(any());
    }

    @Test
    void addMemberRejectsTheOwner() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));

        assertThatThrownBy(() -> service.addMember(PROJECT_ID, new AddProjectMemberRequest(OWNER_ID)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("owner");
        verifyNoInteractions(userRepository);
        verify(projectMemberRepository, never()).save(any());
    }

    @Test
    void addMemberRejectsUnknownUsersAndDuplicates() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));
        when(userRepository.findById(MEMBER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addMember(PROJECT_ID, new AddProjectMemberRequest(MEMBER_ID)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("not found");

        when(userRepository.findById(MEMBER_ID)).thenReturn(Optional.of(
                new User("bob", "bob@example.test", "hash", UserRole.USER, true)));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, MEMBER_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.addMember(PROJECT_ID, new AddProjectMemberRequest(MEMBER_ID)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("already a member");
        verify(projectMemberRepository, never()).save(any());
    }

    @Test
    void addMemberRejectsDisabledAccounts() {
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));
        when(userRepository.findById(DISABLED_ID)).thenReturn(Optional.of(
                new User("dave", "dave@example.test", "hash", UserRole.USER, false)));

        assertThatThrownBy(() -> service.addMember(PROJECT_ID, new AddProjectMemberRequest(DISABLED_ID)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("disabled")
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("userId");
        verify(projectMemberRepository, never()).save(any());
    }

    @Test
    void addMemberForbidsRegularMembersAndHidesInaccessibleProjects() {
        when(currentUserProvider.currentUserId()).thenReturn(MEMBER_ID);
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.USER);
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));

        assertThatThrownBy(() -> service.addMember(PROJECT_ID, new AddProjectMemberRequest(ADDABLE_ID)))
                .isInstanceOf(ForbiddenOperationException.class);
        verify(projectMemberRepository, never()).save(any());

        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.addMember(PROJECT_ID, new AddProjectMemberRequest(ADDABLE_ID)))
                .isInstanceOf(ProjectNotFoundException.class);
    }

    @Test
    void ownerWithRegularRoleCanManageMembers() {
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.USER);
        when(projectRepository.findAccessibleByUserForUpdate(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));
        when(userRepository.findById(MEMBER_ID)).thenReturn(Optional.of(
                new User("bob", "bob@example.test", "hash", UserRole.USER, true)));
        when(projectMemberRepository.existsByProjectIdAndUserId(PROJECT_ID, MEMBER_ID)).thenReturn(false);
        when(projectMemberRepository.save(any(ProjectMember.class))).thenAnswer(invocation ->
                TestEntities.withId(invocation.getArgument(0), MEMBERSHIP_ID));

        ProjectMemberResponse response = service.addMember(PROJECT_ID,
                new AddProjectMemberRequest(MEMBER_ID));

        assertThat(response.id()).isEqualTo(MEMBERSHIP_ID);
    }

    @Test
    void removeMemberDeletesTheGrantAndRejectsMissingRows() {
        when(projectRepository.findAccessibleByUser(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));
        ProjectMember member = member(MEMBER_ID);
        when(projectMemberRepository.findByProjectIdAndUserId(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(member));

        service.removeMember(PROJECT_ID, MEMBER_ID);

        verify(projectMemberRepository).delete(member);

        when(projectMemberRepository.findByProjectIdAndUserId(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.removeMember(PROJECT_ID, MEMBER_ID))
                .isInstanceOf(ProjectMemberNotFoundException.class);
    }

    @Test
    void removeMemberForbidsRegularMembersAndHidesInaccessibleProjects() {
        when(currentUserProvider.currentUserId()).thenReturn(MEMBER_ID);
        when(currentUserProvider.currentUserRole()).thenReturn(UserRole.USER);
        when(projectRepository.findAccessibleByUser(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(project(OWNER_ID, "KAN", "Board")));

        assertThatThrownBy(() -> service.removeMember(PROJECT_ID, MEMBER_ID))
                .isInstanceOf(ForbiddenOperationException.class);
        verify(projectMemberRepository, never()).delete(any());

        when(projectRepository.findAccessibleByUser(PROJECT_ID, MEMBER_ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.removeMember(PROJECT_ID, MEMBER_ID))
                .isInstanceOf(ProjectNotFoundException.class);
    }

    private static Project project(UUID ownerId, String prefix, String name) {
        return TestEntities.withId(new Project(ownerId, prefix, name, null), PROJECT_ID);
    }

    private static ProjectMember member(UUID userId) {
        return TestEntities.withId(new ProjectMember(PROJECT_ID, userId), MEMBERSHIP_ID);
    }

    private static Task task(long ticketNumber, UUID reporterId, UUID assigneeId, UUID testerId) {
        return Task.builder()
                .projectId(PROJECT_ID)
                .ticketNumber(ticketNumber)
                .title("Ticket " + ticketNumber)
                .stateId(STATE_ID)
                .priority(Priority.MEDIUM)
                .position((int) ticketNumber)
                .reporterId(reporterId)
                .assigneeId(assigneeId)
                .testerId(testerId)
                .build();
    }

    private static User user(UUID id, String username, boolean enabled) {
        return user(id, username, UserRole.USER, enabled);
    }

    private static User user(UUID id, String username, UserRole role, boolean enabled) {
        return TestEntities.withId(new User(username, username + "@example.test", "hash", role, enabled), id);
    }
}
