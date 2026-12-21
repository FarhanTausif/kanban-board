package com.example.kanban.controller;

import com.example.kanban.dto.ProjectEditForm;
import com.example.kanban.dto.ProjectForm;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.dto.ProjectResponse;
import com.example.kanban.dto.WorkflowStateRequest;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.ProjectPrefixAlreadyUsedException;
import com.example.kanban.exception.WorkflowStateInUseException;
import com.example.kanban.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Thymeleaf pages for projects. Mutations use POST-redirect-GET because HTML forms cannot send PUT or DELETE;
 * every method makes one service call and the page model carries DTOs only. The edit modal is loaded from
 * {@code GET /projects?edit={id}} so its workflow state rows are rendered from the project's current states.
 */
@Controller
public class ProjectPageController {

    static final String CREATE_FORM = "createProjectForm";
    static final String EDIT_FORM = "editProjectForm";
    static final String OPEN_MODAL = "openProjectModal";
    static final String EDITING_PROJECT_ID = "editingProjectId";

    private static final List<String> DEFAULT_WORKFLOW_STATE_NAMES = List.of(
            "Backlog", "To Do", "In Progress", "Review", "Verification", "Blocked", "Done");

    private final ProjectService projectService;

    public ProjectPageController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/projects";
    }

    @GetMapping("/projects")
    public String projects(@RequestParam(required = false) UUID edit, Model model) {
        if (edit != null) {
            ProjectResponse project = projectService.getProject(edit);
            if (!model.containsAttribute(EDIT_FORM)) {
                model.addAttribute(EDIT_FORM, ProjectEditForm.from(project));
            }
            model.addAttribute(EDITING_PROJECT_ID, edit);
            model.addAttribute(OPEN_MODAL, "edit");
        }
        return renderProjects(model);
    }

    @PostMapping("/projects")
    public String createProject(@Valid @ModelAttribute(CREATE_FORM) ProjectForm form,
                                BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute(OPEN_MODAL, "create");
            return renderProjects(model);
        }
        try {
            projectService.createProject(new ProjectRequest(form.name(), form.description(),
                    form.projectPrefix(), newStateRequests(form.workflowStateNames())));
        } catch (ProjectPrefixAlreadyUsedException exception) {
            binding.rejectValue("projectPrefix", "duplicate",
                    "This prefix is already used by another project.");
            model.addAttribute(OPEN_MODAL, "create");
            return renderProjects(model);
        } catch (InvalidRequestException exception) {
            binding.rejectValue(formField(exception), "invalid", exception.getMessage());
            model.addAttribute(OPEN_MODAL, "create");
            return renderProjects(model);
        }
        return "redirect:/projects";
    }

    @PostMapping("/projects/{projectId}")
    public String updateProject(@PathVariable UUID projectId,
                                @Valid @ModelAttribute(EDIT_FORM) ProjectEditForm form,
                                BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute(EDITING_PROJECT_ID, projectId);
            model.addAttribute(OPEN_MODAL, "edit");
            return renderProjects(model);
        }
        Optional<ProjectRequest> request = ProjectEditRequests.toProjectRequest(binding, form);
        if (request.isEmpty()) {
            model.addAttribute(EDITING_PROJECT_ID, projectId);
            model.addAttribute(OPEN_MODAL, "edit");
            return renderProjects(model);
        }
        try {
            projectService.updateProject(projectId, request.get());
        } catch (InvalidRequestException exception) {
            binding.rejectValue(formField(exception), "invalid", exception.getMessage());
            model.addAttribute(EDITING_PROJECT_ID, projectId);
            model.addAttribute(OPEN_MODAL, "edit");
            return renderProjects(model);
        } catch (WorkflowStateInUseException exception) {
            binding.rejectValue("workflowStateNames", "in-use",
                    "A removed workflow state still contains tasks. Move or delete its tasks first.");
            model.addAttribute(EDITING_PROJECT_ID, projectId);
            model.addAttribute(OPEN_MODAL, "edit");
            return renderProjects(model);
        }
        return "redirect:/projects";
    }

    @PostMapping("/projects/{projectId}/delete")
    public String deleteProject(@PathVariable UUID projectId) {
        projectService.deleteProject(projectId);
        return "redirect:/projects";
    }

    private String renderProjects(Model model) {
        model.addAttribute("projects", projectService.listProjects());
        if (!model.containsAttribute(CREATE_FORM)) {
            model.addAttribute(CREATE_FORM,
                    new ProjectForm("", "", "", DEFAULT_WORKFLOW_STATE_NAMES));
        }
        if (!model.containsAttribute(EDIT_FORM)) {
            model.addAttribute(EDIT_FORM, new ProjectEditForm("", "", "", List.of(), List.of()));
        }
        Object editingId = model.getAttribute(EDITING_PROJECT_ID);
        model.addAttribute("editProjectAction",
                editingId == null ? "/projects" : "/projects/" + editingId);
        return "projects";
    }

    private static List<WorkflowStateRequest> newStateRequests(List<String> stateNames) {
        return stateNames.stream()
                .map(name -> new WorkflowStateRequest(null, name))
                .toList();
    }

    /**
     * Maps a service validation failure to the form field it belongs to. State-list and any other
     * workflow-related messages attach to the state list; name and prefix messages attach to their own field.
     */
    private static String formField(InvalidRequestException exception) {
        String field = exception.getField();
        if ("name".equals(field) || "projectPrefix".equals(field)) {
            return field;
        }
        return "workflowStateNames";
    }
}
