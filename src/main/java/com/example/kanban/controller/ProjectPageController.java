package com.example.kanban.controller;

import com.example.kanban.dto.ProjectEditForm;
import com.example.kanban.dto.ProjectForm;
import com.example.kanban.dto.ProjectRequest;
import com.example.kanban.exception.ProjectPrefixAlreadyUsedException;
import com.example.kanban.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.UUID;

/**
 * Thymeleaf pages for projects. Mutations use POST-redirect-GET because HTML forms cannot send PUT or DELETE;
 * every method makes one service call and the page model carries DTOs only.
 */
@Controller
public class ProjectPageController {

    static final String CREATE_FORM = "createProjectForm";
    static final String EDIT_FORM = "editProjectForm";
    static final String OPEN_MODAL = "openProjectModal";

    private final ProjectService projectService;

    public ProjectPageController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/projects";
    }

    @GetMapping("/projects")
    public String projects(Model model) {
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
            projectService.createProject(
                    new ProjectRequest(form.name(), form.description(), form.projectPrefix()));
        } catch (ProjectPrefixAlreadyUsedException exception) {
            binding.rejectValue("projectPrefix", "duplicate",
                    "This prefix is already used by another project.");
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
            model.addAttribute("editingProjectId", projectId);
            model.addAttribute(OPEN_MODAL, "edit");
            return renderProjects(model);
        }
        projectService.updateProject(projectId,
                new ProjectRequest(form.name(), form.description(), null));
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
            model.addAttribute(CREATE_FORM, new ProjectForm("", "", ""));
        }
        if (!model.containsAttribute(EDIT_FORM)) {
            model.addAttribute(EDIT_FORM, new ProjectEditForm("", "", ""));
        }
        return "projects";
    }
}
