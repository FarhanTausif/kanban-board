package com.example.kanban.service;

import com.example.kanban.dto.BoardColumnResponse;
import com.example.kanban.dto.BoardResponse;
import com.example.kanban.dto.CreatedResponse;
import com.example.kanban.dto.MoveTaskRequest;
import com.example.kanban.dto.ReorderTaskRequest;
import com.example.kanban.dto.TaskRequest;
import com.example.kanban.dto.TaskResponse;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.exception.TaskNotFoundException;
import com.example.kanban.exception.WorkflowStateNotFoundException;
import com.example.kanban.model.Priority;
import com.example.kanban.model.Project;
import com.example.kanban.model.ProjectMember;
import com.example.kanban.model.Task;
import com.example.kanban.model.TaskType;
import com.example.kanban.model.User;
import com.example.kanban.model.WorkflowState;
import com.example.kanban.repository.ProjectMemberRepository;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.TaskRepository;
import com.example.kanban.repository.UserRepository;
import com.example.kanban.repository.WorkflowStateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class TaskService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final WorkflowStateRepository workflowStateRepository;
    private final UserRepository userRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectAccessPolicy accessPolicy;

    public TaskService(ProjectRepository projectRepository, TaskRepository taskRepository,
                       WorkflowStateRepository workflowStateRepository, UserRepository userRepository,
                       ProjectMemberRepository projectMemberRepository,
                       CurrentUserProvider currentUserProvider) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.workflowStateRepository = workflowStateRepository;
        this.userRepository = userRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.accessPolicy = new ProjectAccessPolicy(projectRepository, projectMemberRepository,
                currentUserProvider);
    }

    /**
     * Creates a task at the end of the project's first workflow column and allocates the next project-local
     * ticket number. The project row is locked for the allocation, so concurrent creates in one project
     * cannot share a number; the unique constraint is the final safety net (ADR-0020). The reporter is
     * resolved from {@code CurrentUserProvider} and never accepted from a request DTO (ADR-0021).
     */
    @Transactional
    public CreatedResponse createTask(UUID projectId, TaskRequest request) {
        UUID currentUserId = accessPolicy.currentUserId();
        Project project = findProjectForUpdate(projectId);
        WorkflowState initialState = workflowStateRepository.findByProjectIdOrderByPositionAsc(projectId)
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Project " + projectId + " has no workflow states"));
        String title = TextValidation.requireMaxLength(request.title(), "title", Task.MAX_TITLE_LENGTH);
        String description = TextValidation.requireOptionalMaxLength(request.description(), "description",
                Task.MAX_DESCRIPTION_LENGTH);
        Integer storyPoints = validateStoryPoints(request.storyPoints());
        reconcileAssignment(project, request.assigneeId(), request.testerId());
        Priority priority = request.priority() == null ? Priority.MEDIUM : request.priority();
        TaskType type = request.type() == null ? TaskType.TASK : request.type();
        int position = taskRepository.nextPosition(projectId, initialState.getId());
        long ticketNumber = project.nextTicketNumber();
        Task task = Task.builder()
                .projectId(projectId)
                .ticketNumber(ticketNumber)
                .title(title)
                .description(description)
                .type(type)
                .storyPoints(storyPoints)
                .stateId(initialState.getId())
                .priority(priority)
                .position(position)
                .assigneeId(request.assigneeId())
                .reporterId(currentUserId)
                .testerId(request.testerId())
                .build();
        Task saved = taskRepository.save(task);
        return new CreatedResponse(saved.getId());
    }

    @Transactional(readOnly = true)
    public TaskResponse getTask(UUID projectId, UUID taskId) {
        Project project = findProject(projectId);
        Task task = findTask(projectId, taskId);
        return toResponse(task, project, findState(projectId, task.getStateId()).getName());
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listTasks(UUID projectId) {
        Project project = findProject(projectId);
        Map<UUID, String> stateNames = stateNames(projectId);
        return taskRepository.findAllForProject(projectId).stream()
                .map(task -> toResponse(task, project, stateName(stateNames, task)))
                .toList();
    }

    @Transactional
    public TaskResponse updateTask(UUID projectId, UUID taskId, TaskRequest request) {
        // Lock the accessible project row so assignment auto-membership inserts serialize per project:
        // concurrent updates adding the same outsider cannot both pass the check (M1).
        Project project = findProjectForUpdate(projectId);
        Task task = findTask(projectId, taskId);
        accessPolicy.requireCanModifyTicket(task);
        String title = TextValidation.requireMaxLength(request.title(), "title", Task.MAX_TITLE_LENGTH);
        String description = TextValidation.requireOptionalMaxLength(request.description(), "description",
                Task.MAX_DESCRIPTION_LENGTH);
        Integer storyPoints = validateStoryPoints(request.storyPoints());
        // Only validate and (for managers/admins) auto-add membership for targets that actually changed.
        // An unchanged assignee or tester - including one that was removed or disabled - must not be
        // re-added as a member, nor block the edit (H1/H2).
        UUID newAssignee = Objects.equals(request.assigneeId(), task.getAssigneeId())
                ? null : request.assigneeId();
        UUID newTester = Objects.equals(request.testerId(), task.getTesterId())
                ? null : request.testerId();
        reconcileAssignment(project, newAssignee, newTester);
        task.setTitle(title);
        task.setDescription(description);
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        if (request.type() != null) {
            task.setType(request.type());
        }
        task.setStoryPoints(storyPoints);
        task.setAssigneeId(request.assigneeId());
        task.setTesterId(request.testerId());
        task.touch();
        taskRepository.save(task);
        return toResponse(task, project, findState(projectId, task.getStateId()).getName());
    }

    @Transactional
    public void deleteTask(UUID projectId, UUID taskId) {
        findProject(projectId);
        Task task = findTask(projectId, taskId);
        accessPolicy.requireCanModifyTicket(task);
        taskRepository.delete(task);
    }

    /**
     * Moves a task to the end of another workflow column. The project row is locked so concurrent moves read
     * distinct next positions (ADR-0023); same-state moves are no-ops.
     */
    @Transactional
    public TaskResponse moveTask(UUID projectId, UUID taskId, MoveTaskRequest request) {
        Project project = findProjectForUpdate(projectId);
        Task task = findTask(projectId, taskId);
        accessPolicy.requireCanModifyTicket(task);
        UUID targetStateId = request.stateId();
        if (task.getStateId().equals(targetStateId)) {
            return toResponse(task, project, findState(projectId, task.getStateId()).getName());
        }
        WorkflowState target = findState(projectId, targetStateId);
        // Read the destination position before mutating the task: Hibernate flushes pending changes before a
        // JPQL query, so changing the state id first would make this task count itself in the target column.
        int position = taskRepository.nextPosition(projectId, targetStateId);
        task.setStateId(targetStateId);
        task.setPosition(position);
        task.touch();
        taskRepository.save(task);
        return toResponse(task, project, target.getName());
    }

    /**
     * Reorders a task within its current workflow column. {@code position} is the desired zero-based index
     * after removing the task from its current spot. The project row is locked so concurrent reorders cannot
     * overwrite one another from stale column snapshots. Neighbouring tasks are normalized to {@code 0..n-1};
     * only tasks whose position changed (plus the moved task) are touched. Cross-column moves remain
     * append-to-end via {@link #moveTask} (ADR-0023).
     */
    @Transactional
    public TaskResponse reorderTask(UUID projectId, UUID taskId, ReorderTaskRequest request) {
        Project project = findProjectForUpdate(projectId);
        Task task = findTask(projectId, taskId);
        accessPolicy.requireCanModifyTicket(task);
        WorkflowState state = findState(projectId, task.getStateId());
        List<Task> column = new ArrayList<>(
                taskRepository.findAllForProjectState(projectId, task.getStateId()));
        int currentIndex = indexOfTask(column, taskId);
        if (currentIndex < 0) {
            throw new IllegalStateException(
                    "Task " + taskId + " is missing from workflow state " + task.getStateId());
        }
        Integer requestedPosition = request.position();
        if (requestedPosition == null || requestedPosition < 0 || requestedPosition >= column.size()) {
            throw new InvalidRequestException("position",
                    "position must be between 0 and " + (column.size() - 1));
        }
        int targetIndex = requestedPosition;
        if (targetIndex == currentIndex) {
            return toResponse(task, project, state.getName());
        }
        Task moved = column.remove(currentIndex);
        column.add(targetIndex, moved);
        List<Task> changed = new ArrayList<>();
        for (int index = 0; index < column.size(); index++) {
            Task current = column.get(index);
            boolean positionChanged = current.getPosition() != index;
            if (positionChanged) {
                current.setPosition(index);
            }
            if (positionChanged || current == moved) {
                current.touch();
                changed.add(current);
            }
        }
        taskRepository.saveAll(changed);
        return toResponse(moved, project, state.getName());
    }

    private static int indexOfTask(List<Task> tasks, UUID taskId) {
        for (int index = 0; index < tasks.size(); index++) {
            if (taskId.equals(tasks.get(index).getId())) {
                return index;
            }
        }
        return -1;
    }

    @Transactional(readOnly = true)
    public BoardResponse getBoard(UUID projectId) {
        Project project = findProject(projectId);
        List<WorkflowState> states = workflowStateRepository.findByProjectIdOrderByPositionAsc(projectId);
        Map<UUID, String> names = new HashMap<>();
        for (WorkflowState state : states) {
            names.put(state.getId(), state.getName());
        }
        Map<UUID, List<TaskResponse>> tasksByState = new HashMap<>();
        for (Task task : taskRepository.findAllForProject(projectId)) {
            tasksByState.computeIfAbsent(task.getStateId(), ignored -> new ArrayList<>())
                    .add(toResponse(task, project, stateName(names, task)));
        }
        List<BoardColumnResponse> columns = states.stream()
                .map(state -> new BoardColumnResponse(
                        state.getId(),
                        state.getName(),
                        state.getPosition(),
                        List.copyOf(tasksByState.getOrDefault(state.getId(), List.of()))))
                .toList();
        return new BoardResponse(project.getId(), project.getProjectPrefix(), project.getName(), columns);
    }

    private Task findTask(UUID projectId, UUID taskId) {
        return taskRepository.findByProjectIdAndId(projectId, taskId)
                .orElseThrow(() -> new TaskNotFoundException(projectId, taskId));
    }

    private Project findProject(UUID projectId) {
        return accessPolicy.requireAccessibleProject(projectId);
    }

    /**
     * Locks the accessible project row so position allocation and reindexing are serialized per project:
     * concurrent creates, moves, and within-column reorders cannot read the same next position or overwrite
     * each other from stale column snapshots.
     */
    private Project findProjectForUpdate(UUID projectId) {
        return accessPolicy.lockAccessibleProject(projectId);
    }

    private WorkflowState findState(UUID projectId, UUID stateId) {
        return workflowStateRepository.findByProjectIdAndId(projectId, stateId)
                .orElseThrow(() -> new WorkflowStateNotFoundException(projectId, stateId));
    }

    private Map<UUID, String> stateNames(UUID projectId) {
        Map<UUID, String> names = new HashMap<>();
        for (WorkflowState state : workflowStateRepository.findByProjectIdOrderByPositionAsc(projectId)) {
            names.put(state.getId(), state.getName());
        }
        return names;
    }

    private static String stateName(Map<UUID, String> stateNames, Task task) {
        String name = stateNames.get(task.getStateId());
        if (name == null) {
            throw new IllegalStateException(
                    "Task " + task.getId() + " references unknown workflow state " + task.getStateId());
        }
        return name;
    }

    private static Integer validateStoryPoints(Integer storyPoints) {
        if (storyPoints != null && storyPoints < 0) {
            throw new InvalidRequestException("storyPoints", "storyPoints must be zero or more");
        }
        return storyPoints;
    }

    /**
     * Validates assignment targets and, for administrators/project managers, grants explicit membership to
     * non-member accounts in one pass. Assignment by a regular member is limited to accounts that already have
     * project access; unassignment never removes membership.
     */
    private void reconcileAssignment(Project project, UUID assigneeId, UUID testerId) {
        Map<UUID, String> targetFields = new LinkedHashMap<>();
        if (assigneeId != null) {
            targetFields.putIfAbsent(assigneeId, "assigneeId");
        }
        if (testerId != null) {
            targetFields.putIfAbsent(testerId, "testerId");
        }
        Map<UUID, User> outsideMembers = new LinkedHashMap<>();
        for (Map.Entry<UUID, String> target : targetFields.entrySet()) {
            UUID userId = target.getKey();
            String field = target.getValue();
            String label = "assigneeId".equals(field) ? "Assignee" : "Tester";
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new InvalidRequestException(field,
                            label + " " + userId + " was not found"));
            if (!user.isEnabled()) {
                throw new InvalidRequestException(field, label + " " + user.getUsername() + " is disabled");
            }
            if (accessPolicy.hasProjectAccess(project, user)) {
                continue;
            }
            if (!accessPolicy.canAssignOutsideProjectMembers()) {
                throw new InvalidRequestException(field,
                        label + " must already be a member of this project");
            }
            outsideMembers.put(userId, user);
        }
        for (User user : outsideMembers.values()) {
            projectMemberRepository.save(new ProjectMember(project.getId(), user.getId()));
        }
    }

    private TaskResponse toResponse(Task task, Project project, String stateName) {
        return new TaskResponse(task.getId(), task.getProjectId(), task.getTicketNumber(),
                ticketKey(project, task), task.getTitle(), task.getDescription(), task.getType(),
                task.getStoryPoints(), task.getStateId(), stateName, task.getPriority(), task.getPosition(),
                task.getAssigneeId(), task.getReporterId(), task.getTesterId(), task.getUpdatedAt());
    }

    private static String ticketKey(Project project, Task task) {
        return project.getProjectPrefix() + "-" + task.getTicketNumber();
    }
}
