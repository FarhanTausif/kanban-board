package com.example.kanban.controller;

import com.example.kanban.dto.AddProjectMemberRequest;
import com.example.kanban.dto.BoardResponse;
import com.example.kanban.dto.MoveTaskForm;
import com.example.kanban.dto.MoveTaskRequest;
import com.example.kanban.dto.ProjectEditForm;
import com.example.kanban.dto.ProjectMemberForm;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.ProjectResponse;
import com.example.kanban.dto.ReorderTaskForm;
import com.example.kanban.dto.ReorderTaskRequest;
import com.example.kanban.dto.TaskForm;
import com.example.kanban.dto.TaskRequest;
import com.example.kanban.dto.UserSummaryResponse;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.ProjectNotFoundException;
import com.example.kanban.model.Priority;
import com.example.kanban.model.TaskType;
import com.example.kanban.service.ProjectMemberService;
import com.example.kanban.service.ProjectService;
import com.example.kanban.service.TaskService;
import com.example.kanban.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Thymeleaf page for one project's board. Every route carries the project id; a task id from another project
 * is reported as missing (404), exactly like the JSON API. The board hosts the project edit modal in place so
 * workflow states can be edited without leaving the board.
 */
@Controller
public class BoardPageController {

    static final String CREATE_FORM = "createTaskForm";
    static final String EDIT_FORM = "editTaskForm";
    static final String OPEN_MODAL = "openTaskModal";
    static final String EDIT_PROJECT_FORM = "editProjectForm";
    static final String OPEN_PROJECT_MODAL = "openProjectModal";
    static final String EDITING_PROJECT_ID = "editingProjectId";
    static final String EDIT_PROJECT_ACTION = "editProjectAction";
    static final String MEMBER_FORM = "addMemberForm";
    static final String OPEN_MEMBERS_MODAL = "openMembersModal";

    private final TaskService taskService;
    private final UserService userService;
    private final ProjectService projectService;
    private final ProjectMemberService projectMemberService;

    public BoardPageController(TaskService taskService, UserService userService,
                               ProjectService projectService, ProjectMemberService projectMemberService) {
        this.taskService = taskService;
        this.userService = userService;
        this.projectService = projectService;
        this.projectMemberService = projectMemberService;
    }

    @GetMapping("/projects/{projectId}/board")
    public String board(@PathVariable UUID projectId, Model model) {
        return renderBoard(projectId, model);
    }

    @PostMapping("/projects/{projectId}/tasks")
    public String createTask(@PathVariable UUID projectId,
                             @Valid @ModelAttribute(CREATE_FORM) TaskForm form,
                             BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute(OPEN_MODAL, "create");
            return renderBoard(projectId, model);
        }
        try {
            taskService.createTask(projectId, toTaskRequest(form));
        } catch (InvalidRequestException exception) {
            binding.rejectValue(exception.getField(), "invalid", exception.getMessage());
            model.addAttribute(OPEN_MODAL, "create");
            return renderBoard(projectId, model);
        }
        return redirectToBoard(projectId);
    }

    @PostMapping("/projects/{projectId}/tasks/{taskId}")
    public String updateTask(@PathVariable UUID projectId, @PathVariable UUID taskId,
                             @Valid @ModelAttribute(EDIT_FORM) TaskForm form,
                             BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("editingTaskId", taskId);
            model.addAttribute(OPEN_MODAL, "edit");
            return renderBoard(projectId, model);
        }
        try {
            taskService.updateTask(projectId, taskId, toTaskRequest(form));
        } catch (InvalidRequestException exception) {
            binding.rejectValue(exception.getField(), "invalid", exception.getMessage());
            model.addAttribute("editingTaskId", taskId);
            model.addAttribute(OPEN_MODAL, "edit");
            return renderBoard(projectId, model);
        }
        return redirectToBoard(projectId);
    }

    @PostMapping("/projects/{projectId}/tasks/{taskId}/state")
    public String moveTask(@PathVariable UUID projectId, @PathVariable UUID taskId,
                           @Valid @ModelAttribute("moveTaskForm") MoveTaskForm form) {
        taskService.moveTask(projectId, taskId, new MoveTaskRequest(form.stateId()));
        return redirectToBoard(projectId);
    }

    @PostMapping("/projects/{projectId}/tasks/{taskId}/position")
    public String reorderTask(@PathVariable UUID projectId, @PathVariable UUID taskId,
                              @Valid @ModelAttribute("reorderTaskForm") ReorderTaskForm form) {
        taskService.reorderTask(projectId, taskId, new ReorderTaskRequest(form.position()));
        return redirectToBoard(projectId);
    }

    @PostMapping("/projects/{projectId}/board/edit")
    public String updateProjectFromBoard(@PathVariable UUID projectId,
                                         @Valid @ModelAttribute(EDIT_PROJECT_FORM) ProjectEditForm form,
                                         BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            return rerenderBoardWithProjectModal(projectId, model);
        }
        Optional<ProjectRequest> request = ProjectEditRequests.toProjectRequest(binding, form);
        if (request.isEmpty()) {
            return rerenderBoardWithProjectModal(projectId, model);
        }
        if (!ProjectEditRequests.updateProject(projectService, projectId, request.get(), binding)) {
            return rerenderBoardWithProjectModal(projectId, model);
        }
        return redirectToBoard(projectId);
    }

    @PostMapping("/projects/{projectId}/tasks/{taskId}/delete")
    public String deleteTask(@PathVariable UUID projectId, @PathVariable UUID taskId) {
        taskService.deleteTask(projectId, taskId);
        return redirectToBoard(projectId);
    }

    @PostMapping("/projects/{projectId}/members")
    public String addMember(@PathVariable UUID projectId,
                            @Valid @ModelAttribute(MEMBER_FORM) ProjectMemberForm form,
                            BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute(OPEN_MEMBERS_MODAL, true);
            return renderBoard(projectId, model);
        }
        try {
            projectMemberService.addMember(projectId, new AddProjectMemberRequest(form.userId()));
        } catch (InvalidRequestException exception) {
            binding.rejectValue("userId", "invalid", exception.getMessage());
            model.addAttribute(OPEN_MEMBERS_MODAL, true);
            return renderBoard(projectId, model);
        }
        return redirectToBoard(projectId);
    }

    @PostMapping("/projects/{projectId}/members/{userId}/delete")
    public String removeMember(@PathVariable UUID projectId, @PathVariable UUID userId) {
        projectMemberService.removeMember(projectId, userId);
        // L4: if the caller removed their own membership (a non-owner project manager), they no longer
        // have project access and the board would 404. Fall back to the projects list instead.
        try {
            projectMemberService.canManageMembers(projectId);
        } catch (ProjectNotFoundException exception) {
            return "redirect:/projects";
        }
        return redirectToBoard(projectId);
    }

    private String rerenderBoardWithProjectModal(UUID projectId, Model model) {
        model.addAttribute(EDITING_PROJECT_ID, projectId);
        model.addAttribute(OPEN_PROJECT_MODAL, "edit");
        return renderBoard(projectId, model);
    }

    private String renderBoard(UUID projectId, Model model) {
        BoardResponse board = taskService.getBoard(projectId);
        model.addAttribute("board", board);
        if (!model.containsAttribute(CREATE_FORM)) {
            model.addAttribute(CREATE_FORM, new TaskForm("", "", Priority.MEDIUM));
        }
        if (!model.containsAttribute(EDIT_FORM)) {
            model.addAttribute(EDIT_FORM, new TaskForm("", "", Priority.MEDIUM));
        }
        if (!model.containsAttribute(EDIT_PROJECT_FORM)) {
            ProjectResponse project = projectService.getProject(projectId);
            model.addAttribute(EDIT_PROJECT_FORM, ProjectEditForm.from(project));
        }
        model.addAttribute(EDITING_PROJECT_ID, projectId);
        model.addAttribute(EDIT_PROJECT_ACTION, "/projects/" + projectId + "/board/edit");
        List<UserSummaryResponse> directoryUsers = userService.listUsers();
        Map<UUID, String> userNames = new LinkedHashMap<>();
        for (UserSummaryResponse user : directoryUsers) {
            userNames.put(user.id(), user.username());
        }
        model.addAttribute("userNames", userNames);
        model.addAttribute("assignableUsers", projectMemberService.listAssignableUsers(projectId));
        model.addAttribute("canAssignOutsideProjectMembers",
                projectMemberService.canAssignOutsideProjectMembers(projectId));
        boolean canManageMembers = projectMemberService.canManageMembers(projectId);
        model.addAttribute("canManageMembers", canManageMembers);
        model.addAttribute("members", projectMemberService.listMembers(projectId));
        model.addAttribute("memberTicketReferences",
                projectMemberService.countMemberTicketReferences(projectId));
        model.addAttribute("addableMembers", canManageMembers
                ? projectMemberService.listAddableUsers(projectId)
                : List.of());
        if (!model.containsAttribute(MEMBER_FORM)) {
            model.addAttribute(MEMBER_FORM, new ProjectMemberForm(null));
        }
        model.addAttribute("priorities", Priority.values());
        model.addAttribute("types", TaskType.values());
        return "board";
    }

    private static TaskRequest toTaskRequest(TaskForm form) {
        return new TaskRequest(form.title(), form.description(), form.priority(), form.type(),
                form.storyPoints(), form.assigneeId(), form.testerId());
    }

    private String redirectToBoard(UUID projectId) {
        return "redirect:/projects/" + projectId + "/board";
    }
}
