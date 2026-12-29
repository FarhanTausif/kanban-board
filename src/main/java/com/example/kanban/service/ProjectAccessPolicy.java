package com.example.kanban.service;

import com.example.kanban.exception.ForbiddenOperationException;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.model.Project;
import com.example.kanban.model.Task;
import com.example.kanban.model.User;
import com.example.kanban.model.UserRole;
import com.example.kanban.repository.ProjectMemberRepository;
import com.example.kanban.repository.ProjectRepository;

import java.util.UUID;

/**
 * Central authorization rules for project and ticket access (ADR-0027).
 *
 * <p>A project is accessible to its owner, its explicit members, and global administrators. Inaccessible
 * projects and tickets from inaccessible projects are reported as missing ({@link ProjectNotFoundException}),
 * while an accessible project or ticket that the caller may not modify raises
 * {@link ForbiddenOperationException}. Administrators and project managers manage projects; only the owner,
 * administrators, and project managers manage membership; regular members may modify only tickets they
 * created.
 */
final class ProjectAccessPolicy {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final CurrentUserProvider currentUserProvider;

    ProjectAccessPolicy(ProjectRepository projectRepository, ProjectMemberRepository projectMemberRepository,
                        CurrentUserProvider currentUserProvider) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.currentUserProvider = currentUserProvider;
    }

    UUID currentUserId() {
        return currentUserProvider.currentUserId();
    }

    UserRole currentRole() {
        return currentUserProvider.currentUserRole();
    }

    boolean isAdmin() {
        return currentRole() == UserRole.ADMIN;
    }

    boolean isProjectManager() {
        return currentRole() == UserRole.PROJECT_MANAGER;
    }

    void requireCanCreateProject() {
        if (!isAdmin() && !isProjectManager()) {
            throw new ForbiddenOperationException(
                    "Only administrators and project managers can create projects.");
        }
    }

    void requireCanManageProject() {
        if (!isAdmin() && !isProjectManager()) {
            throw new ForbiddenOperationException(
                    "Only administrators and project managers can modify or delete projects.");
        }
    }

    Project requireAccessibleProject(UUID projectId) {
        UUID userId = currentUserId();
        if (isAdmin()) {
            return projectRepository.findById(projectId)
                    .orElseThrow(() -> new ProjectNotFoundException(projectId));
        }
        return projectRepository.findAccessibleByUser(projectId, userId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
    }

    /**
     * Locks an accessible project row so ticket allocation and position changes serialize per project. The
     * lock query itself carries the access predicate, so an inaccessible project stays indistinguishable from a
     * missing one and is never locked.
     */
    Project lockAccessibleProject(UUID projectId) {
        UUID userId = currentUserId();
        if (isAdmin()) {
            return projectRepository.findByIdForUpdate(projectId)
                    .orElseThrow(() -> new ProjectNotFoundException(projectId));
        }
        return projectRepository.findAccessibleByUserForUpdate(projectId, userId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
    }

    /**
     * Regular members may update, delete, move, and reorder only tickets they reported; administrators and
     * project managers may modify any ticket in an accessible project.
     */
    void requireCanModifyTicket(Task task) {
        if (isAdmin() || isProjectManager()) {
            return;
        }
        if (!currentUserId().equals(task.getReporterId())) {
            throw new ForbiddenOperationException("You can only modify tickets you created.");
        }
    }

    boolean canManageMembers(Project project) {
        if (isAdmin() || isProjectManager()) {
            return true;
        }
        return currentUserId().equals(project.getOwnerId());
    }

    void requireCanManageMembers(Project project) {
        if (!canManageMembers(project)) {
            throw new ForbiddenOperationException(
                    "Only the project owner, administrators, and project managers can manage members.");
        }
    }

    boolean isMember(UUID projectId, UUID userId) {
        return projectMemberRepository.existsByProjectIdAndUserId(projectId, userId);
    }

    /**
     * Only administrators and project managers may assign a ticket to an account outside the project, which
     * also grants that account membership. Regular members must choose existing project-accessible accounts.
     */
    boolean canAssignOutsideProjectMembers() {
        return isAdmin() || isProjectManager();
    }

    /**
     * Whether the target account can already access the project without creating a membership row: the owner,
     * global administrators, and explicit members qualify. A project manager without ownership or membership
     * does not.
     */
    boolean hasProjectAccess(Project project, User user) {
        if (user.getRole() == UserRole.ADMIN || user.getId().equals(project.getOwnerId())) {
            return true;
        }
        return isMember(project.getId(), user.getId());
    }
}
