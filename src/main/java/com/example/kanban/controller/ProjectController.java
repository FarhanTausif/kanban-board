package com.example.kanban.controller;

import com.example.kanban.dto.AddProjectMemberRequest;
import com.example.kanban.dto.CreateProjectRequest;
import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.ProjectMemberResponse;
import com.example.kanban.dto.ProjectResponse;
import com.example.kanban.dto.ProjectSummaryResponse;
import com.example.kanban.dto.UpdateProjectRequest;
import com.example.kanban.service.ProjectMemberService;
import com.example.kanban.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * JSON resource for projects under {@code /api/v1/projects}. Every method maps an HTTP request to one service
 * call; owners and ids never come from the request body.
 */
@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectMemberService projectMemberService;

    public ProjectController(ProjectService projectService, ProjectMemberService projectMemberService) {
        this.projectService = projectService;
        this.projectMemberService = projectMemberService;
    }

    @GetMapping
    public List<ProjectSummaryResponse> listProjects() {
        return projectService.listProjects();
    }

    @PostMapping
    public ResponseEntity<CreatedResponse> createProject(@Valid @RequestBody CreateProjectRequest request) {
        CreatedResponse created = projectService.createProject(request.toProjectRequest());
        return ResponseEntity.created(locationOf(created.id())).body(created);
    }

    @GetMapping("/{projectId}")
    public ProjectResponse getProject(@PathVariable UUID projectId) {
        return projectService.getProject(projectId);
    }

    @PutMapping("/{projectId}")
    public ProjectResponse updateProject(@PathVariable UUID projectId,
                                         @Valid @RequestBody UpdateProjectRequest request) {
        return projectService.updateProject(projectId, request.toProjectRequest());
    }

    @DeleteMapping("/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProject(@PathVariable UUID projectId) {
        projectService.deleteProject(projectId);
    }

    @GetMapping("/{projectId}/members")
    public List<ProjectMemberResponse> listMembers(@PathVariable UUID projectId) {
        return projectMemberService.listMembers(projectId);
    }

    @PostMapping("/{projectId}/members")
    public ResponseEntity<CreatedResponse> addMember(@PathVariable UUID projectId,
                                                     @Valid @RequestBody AddProjectMemberRequest request) {
        ProjectMemberResponse member = projectMemberService.addMember(projectId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{userId}")
                .buildAndExpand(member.userId())
                .toUri();
        return ResponseEntity.created(location).body(new CreatedResponse(member.id()));
    }

    @DeleteMapping("/{projectId}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@PathVariable UUID projectId, @PathVariable UUID userId) {
        projectMemberService.removeMember(projectId, userId);
    }

    private URI locationOf(UUID projectId) {
        return ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{projectId}")
                .buildAndExpand(projectId)
                .toUri();
    }
}
