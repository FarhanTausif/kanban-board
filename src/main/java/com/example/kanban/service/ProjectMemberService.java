package com.example.kanban.service;

import com.example.kanban.dto.AddProjectMemberRequest;
import com.example.kanban.dto.ProjectMemberResponse;
import com.example.kanban.dto.UserSummaryResponse;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.ProjectMemberNotFoundException;
import com.example.kanban.model.Project;
import com.example.kanban.model.ProjectMember;
import com.example.kanban.model.Task;
import com.example.kanban.model.User;
import com.example.kanban.model.UserRole;
import com.example.kanban.repository.ProjectMemberRepository;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.TaskRepository;
import com.example.kanban.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Manages explicit project membership (ADR-0027). Membership rows grant a non-owner access to a project's
 * board and tickets. Listing requires project access; adding or removing members requires the project owner,
 * an administrator, or an accessible project manager.
 */
@Service
public class ProjectMemberService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final ProjectAccessPolicy accessPolicy;

    public ProjectMemberService(ProjectRepository projectRepository,
                                ProjectMemberRepository projectMemberRepository,
                                UserRepository userRepository,
                                TaskRepository taskRepository,
                                CurrentUserProvider currentUserProvider) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
        this.accessPolicy = new ProjectAccessPolicy(projectRepository, projectMemberRepository,
                currentUserProvider);
    }

    @Transactional(readOnly = true)
    public List<ProjectMemberResponse> listMembers(UUID projectId) {
        Project project = accessPolicy.requireAccessibleProject(projectId);
        return toResponses(project.getId(), projectMemberRepository.findByProjectIdOrderByCreatedAtAscIdAsc(projectId));
    }

    @Transactional(readOnly = true)
    public boolean canManageMembers(UUID projectId) {
        Project project = accessPolicy.requireAccessibleProject(projectId);
        return accessPolicy.canManageMembers(project);
    }

    /**
     * Whether the current caller may assign or test with accounts outside the project, which grants those
     * accounts explicit membership (ADR-0027).
     */
    @Transactional(readOnly = true)
    public boolean canAssignOutsideProjectMembers(UUID projectId) {
        accessPolicy.requireAccessibleProject(projectId);
        return accessPolicy.canAssignOutsideProjectMembers();
    }

    /**
     * Active accounts the current caller may choose when assigning or testing a ticket. Regular members see
     * only accounts that already have project access (owner, explicit members, and global administrators);
     * administrators and project managers may choose any active account because assignment auto-adds an
     * outside account as a member.
     */
    @Transactional(readOnly = true)
    public List<UserSummaryResponse> listAssignableUsers(UUID projectId) {
        Project project = accessPolicy.requireAccessibleProject(projectId);
        List<User> activeUsers = userRepository.findAllOrderedByUsername().stream()
                .filter(User::isEnabled)
                .toList();
        if (accessPolicy.canAssignOutsideProjectMembers()) {
            return toUserSummaries(activeUsers);
        }
        Set<UUID> accessibleIds = new HashSet<>();
        accessibleIds.add(project.getOwnerId());
        for (ProjectMember member : projectMemberRepository.findByProjectIdOrderByCreatedAtAscIdAsc(projectId)) {
            accessibleIds.add(member.getUserId());
        }
        return activeUsers.stream()
                .filter(user -> user.getRole() == UserRole.ADMIN || accessibleIds.contains(user.getId()))
                .map(user -> new UserSummaryResponse(user.getId(), user.getUsername()))
                .toList();
    }

    /**
     * Number of distinct project tickets that reference each explicit member as reporter, assignee, or tester.
     * Removing a member leaves those ticket references intact, so the board surfaces these counts as a
     * warning in the Members modal. A ticket referencing the same account in more than one role counts once.
     */
    @Transactional(readOnly = true)
    public Map<UUID, Long> countMemberTicketReferences(UUID projectId) {
        accessPolicy.requireAccessibleProject(projectId);
        Set<UUID> memberIds = projectMemberRepository.findByProjectIdOrderByCreatedAtAscIdAsc(projectId).stream()
                .map(ProjectMember::getUserId)
                .collect(Collectors.toSet());
        if (memberIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, Long> counts = new HashMap<>();
        for (Task task : taskRepository.findAllForProject(projectId)) {
            Set<UUID> referencedMemberIds = new HashSet<>();
            if (memberIds.contains(task.getReporterId())) {
                referencedMemberIds.add(task.getReporterId());
            }
            if (task.getAssigneeId() != null && memberIds.contains(task.getAssigneeId())) {
                referencedMemberIds.add(task.getAssigneeId());
            }
            if (task.getTesterId() != null && memberIds.contains(task.getTesterId())) {
                referencedMemberIds.add(task.getTesterId());
            }
            for (UUID memberId : referencedMemberIds) {
                counts.merge(memberId, 1L, Long::sum);
            }
        }
        return counts;
    }

    /**
     * Accounts that can still be added to the project's explicit member list: active directory accounts that
     * are neither the owner nor already members. Only callers who can manage membership may read this list.
     */
    @Transactional(readOnly = true)
    public List<UserSummaryResponse> listAddableUsers(UUID projectId) {
        Project project = accessPolicy.requireAccessibleProject(projectId);
        accessPolicy.requireCanManageMembers(project);
        Set<UUID> excluded = new HashSet<>();
        excluded.add(project.getOwnerId());
        for (ProjectMember member : projectMemberRepository.findByProjectIdOrderByCreatedAtAscIdAsc(projectId)) {
            excluded.add(member.getUserId());
        }
        return userRepository.findAllOrderedByUsername().stream()
                .filter(User::isEnabled)
                .map(user -> new UserSummaryResponse(user.getId(), user.getUsername()))
                .filter(user -> !excluded.contains(user.id()))
                .toList();
    }

    @Transactional
    public ProjectMemberResponse addMember(UUID projectId, AddProjectMemberRequest request) {
        // Lock the accessible project row so concurrent member adds serialize per project: the first
        // transaction inserts, the second waits on the lock, then sees the membership exists and gets a
        // clean 400 instead of a DataIntegrityViolationException server error (M1).
        Project project = accessPolicy.lockAccessibleProject(projectId);
        accessPolicy.requireCanManageMembers(project);
        UUID userId = request == null ? null : request.userId();
        if (userId == null) {
            throw new InvalidRequestException("userId", "userId is required");
        }
        if (userId.equals(project.getOwnerId())) {
            throw new InvalidRequestException("userId",
                    "The project owner already has access to this project");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidRequestException("userId", "User " + userId + " was not found"));
        if (!user.isEnabled()) {
            throw new InvalidRequestException("userId", "User " + user.getUsername() + " is disabled");
        }
        if (projectMemberRepository.existsByProjectIdAndUserId(projectId, userId)) {
            throw new InvalidRequestException("userId", "User " + user.getUsername()
                    + " is already a member of this project");
        }
        ProjectMember saved = projectMemberRepository.save(new ProjectMember(projectId, userId));
        return new ProjectMemberResponse(saved.getId(), saved.getProjectId(), saved.getUserId(),
                user.getUsername(), saved.getCreatedAt());
    }

    @Transactional
    public void removeMember(UUID projectId, UUID userId) {
        Project project = accessPolicy.requireAccessibleProject(projectId);
        accessPolicy.requireCanManageMembers(project);
        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ProjectMemberNotFoundException(projectId, userId));
        projectMemberRepository.delete(member);
    }

    private static List<UserSummaryResponse> toUserSummaries(List<User> users) {
        return users.stream()
                .map(user -> new UserSummaryResponse(user.getId(), user.getUsername()))
                .toList();
    }

    private List<ProjectMemberResponse> toResponses(UUID projectId, List<ProjectMember> members) {
        if (members.isEmpty()) {
            return List.of();
        }
        Map<UUID, String> usernames = userRepository.findAllById(
                        members.stream().map(ProjectMember::getUserId).toList()).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername));
        return members.stream()
                .map(member -> new ProjectMemberResponse(member.getId(), projectId, member.getUserId(),
                        usernames.getOrDefault(member.getUserId(), "unknown"), member.getCreatedAt()))
                .toList();
    }
}
