package com.example.kanban.controller;

import com.example.kanban.dto.MoveTaskForm;
import com.example.kanban.dto.MoveTaskRequest;
import com.example.kanban.dto.TaskForm;
import com.example.kanban.dto.TaskRequest;
import com.example.kanban.model.Priority;
import com.example.kanban.model.WorkflowState;
import com.example.kanban.service.TaskService;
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
 * Thymeleaf page for one project's board. Every route carries the project id; a task id from another project
 * is reported as missing (404), exactly like the JSON API.
 */
@Controller
public class BoardPageController {

    static final String CREATE_FORM = "createTaskForm";
    static final String EDIT_FORM = "editTaskForm";
    static final String OPEN_MODAL = "openTaskModal";

    private final TaskService taskService;

    public BoardPageController(TaskService taskService) {
        this.taskService = taskService;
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
        taskService.createTask(projectId, new TaskRequest(form.title(), form.description(), form.priority()));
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
        taskService.updateTask(projectId, taskId,
                new TaskRequest(form.title(), form.description(), form.priority()));
        return redirectToBoard(projectId);
    }

    @PostMapping("/projects/{projectId}/tasks/{taskId}/state")
    public String moveTask(@PathVariable UUID projectId, @PathVariable UUID taskId,
                           @Valid @ModelAttribute("moveTaskForm") MoveTaskForm form) {
        taskService.moveTask(projectId, taskId, new MoveTaskRequest(form.state()));
        return redirectToBoard(projectId);
    }

    @PostMapping("/projects/{projectId}/tasks/{taskId}/delete")
    public String deleteTask(@PathVariable UUID projectId, @PathVariable UUID taskId) {
        taskService.deleteTask(projectId, taskId);
        return redirectToBoard(projectId);
    }

    private String renderBoard(UUID projectId, Model model) {
        model.addAttribute("board", taskService.getBoard(projectId));
        if (!model.containsAttribute(CREATE_FORM)) {
            model.addAttribute(CREATE_FORM, new TaskForm("", "", Priority.MEDIUM));
        }
        if (!model.containsAttribute(EDIT_FORM)) {
            model.addAttribute(EDIT_FORM, new TaskForm("", "", Priority.MEDIUM));
        }
        model.addAttribute("priorities", Priority.values());
        model.addAttribute("states", WorkflowState.values());
        return "board";
    }

    private String redirectToBoard(UUID projectId) {
        return "redirect:/projects/" + projectId + "/board";
    }
}
