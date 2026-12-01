---
name: Clean Architecture Boundaries
description: Layer responsibilities, dependency matrix, allowed imports, project scoping, and boundary review checklist for this multi-project Clean Architecture / Ports and Adapters codebase.
---

# Clean Architecture Boundaries

## Layers and responsibilities

| Layer | Package | Owns | May import |
| --- | --- | --- | --- |
| Domain | `com.example.kanban.domain` | `Project`, `Task`, `Priority`, `WorkflowState`, invariants, `InvalidProjectException`, `InvalidTaskException` | JDK only |
| Application | `com.example.kanban.application` | 12 input ports, `ProjectRepository`, `TaskRepository`, commands, views, `ProjectNotFoundException`, `TaskNotFoundException` | domain, JDK |
| Web adapter | `com.example.kanban.adapter.in.web` | `ProjectPageController`, `BoardPageController`, form DTOs, `WebMapper`, `PageExceptionHandler` | application, domain types, Spring MVC, Thymeleaf |
| REST adapter | `com.example.kanban.adapter.in.rest` | `ProjectController`, `TaskController`, `BoardController`, request/response DTOs, `RestMapper`, `RestExceptionHandler` | application, domain types, Spring MVC, Jackson |
| Outbound adapter | `com.example.kanban.adapter.out.persistence` | `ProjectJpaEntity`, `TaskJpaEntity`, Spring Data interfaces, adapters, mappers | application ports, domain, Jakarta Persistence, Spring Data |
| Infrastructure | `com.example.kanban.infrastructure.config` | wiring, `Clock`, transaction decorators, configuration properties | everything (composition root) |

`KanbanBoardApplication` sits at the root and only bootstraps Spring.

## Dependency matrix

`→` means "may depend on". Anything not shown is forbidden.

```
infrastructure → adapter, application, domain
adapter/in/web → application, domain
adapter/in/rest → application, domain
adapter/out   → application, domain
application   → domain
domain        → (nothing)
```

`application` must not see `adapter` or `infrastructure`. `domain` must not see anything outside the JDK.
Adapters never depend on each other: the page adapter and the REST adapter must not import each other.

## Allowed / forbidden imports

| Package | Forbidden |
| --- | --- |
| `domain` | `org.springframework..`, `org.thymeleaf..`, `jakarta..`, `com.fasterxml..`, `org.hibernate..`, `org.flywaydb..`, `com.example.kanban.adapter..`, `com.example.kanban.infrastructure..` |
| `application` | any Web/Thymeleaf/JPA/Jackson/Flyway package; `com.example.kanban.adapter..`; `com.example.kanban.infrastructure..` |
| `adapter/in/web` | `..adapter.in.rest..`, `..adapter.out.persistence..`, `org.springframework.data.jpa..`, `jakarta.persistence..`, `..application.port.out..` |
| `adapter/in/rest` | `..adapter.in.web..`, `..adapter.out.persistence..`, `org.springframework.data.jpa..`, `jakarta.persistence..`, `..application.port.out..` |
| `adapter/out/persistence` | `..adapter.in.web..`, `..adapter.in.rest..`, `org.springframework.web..`, `com.fasterxml..`, `org.thymeleaf..` |

Controllers inject inbound ports only. A controller that needs an outbound port is a design smell: add or extend
a use case.

## Aggregates and use cases

- `Project` is the aggregate root for project metadata. A board is a projection of that project's tasks; there
  is no `Board` entity.
- `Task` references a project by immutable `projectId`; it does not hold a `Project` object.
- 12 inbound ports:
  - project: `CreateProjectUseCase`, `GetProjectUseCase`, `UpdateProjectUseCase`, `DeleteProjectUseCase`,
    `ListProjectsUseCase`;
  - task: `CreateTaskUseCase`, `GetTaskUseCase`, `ListTasksUseCase`, `UpdateTaskUseCase`,
    `DeleteTaskUseCase`, `MoveTaskUseCase`, `GetBoardUseCase`.
- Two outbound ports: `ProjectRepository`, `TaskRepository`.
- Ports use domain types and plain Java. No `Pageable`, JPA `Sort`, Spring types, or web DTOs.
- Commands/results are records under `application/command` and `application/result`.
- Services are `final` classes with constructor injection and **no annotations**; construct them in
  `UseCaseConfig`.

## Project scoping is part of the port contract

```java
public interface TaskRepository {
    Task save(Task task);
    Optional<Task> findByProjectIdAndId(UUID projectId, UUID taskId);
    List<Task> findByProjectId(UUID projectId);       // position ASC
    int nextPosition(UUID projectId, WorkflowState state);
    Map<UUID, Long> countByProject();
    void deleteById(UUID id);
    void deleteByProjectId(UUID projectId);
}
```

- Do not add an unscoped task `findById`/`deleteById` path that application services can use.
- A task from another project must be indistinguishable from a missing one. The use case returns the same
  `TaskNotFoundException`; both inbound adapters map it to 404 (the page renders `error/404`, the API returns
  `ProblemDetail`).
- `CreateTask` checks `ProjectRepository.existsById` before constructing the task.
- `MoveTask` and `UpdateTask` load through `findByProjectIdAndId`.

## Transactions

Keep services framework-free; wrap inbound ports with decorators in infrastructure.

```java
public final class TransactionalMoveTaskUseCase implements MoveTaskUseCase {
    private final TransactionTemplate tx;
    private final MoveTaskUseCase delegate;

    @Override
    public TaskView execute(UUID projectId, UUID taskId, WorkflowState targetState) {
        return tx.execute(status -> delegate.execute(projectId, taskId, targetState));
    }
}
```

Project deletion is the widest boundary: one transaction deletes all tasks, then the project.

```java
public void execute(UUID projectId) {
    tx.executeWithoutResult(status -> {
        delegate.execute(projectId); // deleteByProjectId -> deleteById
    });
}
```

Read use cases use a read-only `TransactionTemplate`. No `@Transactional` on services, controllers, or adapters.
No nested transaction decorators.

## Side-effectful dependencies

- Time: application services receive a `Clock`; domain methods receive an `Instant`. Domain never calls
  `Instant.now()` directly.
- IDs: domain factories call `UUID.randomUUID()`.
- Counts/aggregation: use outbound port methods; do not reach into the adapter.
- Notifications, random values, external I/O: add an outbound port, never a static call in the core.

## Layering examples

Good:

```java
// application service — no framework imports
public final class CreateTaskService implements CreateTaskUseCase {
    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final Clock clock;

    @Override
    public UUID execute(CreateTaskCommand command) {
        if (!projects.existsById(command.projectId())) {
            throw new ProjectNotFoundException(command.projectId());
        }
        int position = tasks.nextPosition(command.projectId(), WorkflowState.BACKLOG);
        Task task = Task.create(command.projectId(), command.title(), command.description(),
                WorkflowState.BACKLOG, command.priority(), position, clock.instant());
        return tasks.save(task).getId();
    }
}
```

Good:

```java
// REST adapter — maps DTOs and delegates; no domain rules
@RestController
@RequestMapping("/api/projects/{projectId}/tasks")
public final class TaskController {
    private final CreateTaskUseCase createTask;

    @PostMapping
    public ResponseEntity<CreatedResponse> create(@PathVariable UUID projectId,
                                                  @Valid @RequestBody CreateTaskRequest request) {
        UUID id = createTask.execute(RestMapper.toCommand(projectId, request));
        URI location = URI.create("/api/projects/" + projectId + "/tasks/" + id);
        return ResponseEntity.created(location).body(new CreatedResponse(id));
    }
}
```

Good:

```java
// Web adapter — maps forms to commands and renders a view; no domain rules
@Controller
@RequestMapping("/projects/{projectId}/tasks")
public final class BoardPageController {
    private final CreateTaskUseCase createTask;

    @PostMapping
    String create(@PathVariable UUID projectId,
                  @Valid @ModelAttribute("createTaskForm") TaskForm form,
                  BindingResult binding,
                  Model model) {
        if (binding.hasErrors()) {
            return "board";                       // re-render with errors, modal open
        }
        createTask.execute(WebMapper.toCommand(projectId, form));
        return "redirect:/projects/" + projectId + "/board";
    }
}
```

Bad:

```java
@Controller
public class TaskPageController {
    @PostMapping("/projects/{p}/tasks")
    String create(@PathVariable UUID p, TaskForm form) { ... }   // HTML

    @PostMapping(value = "/api/projects/{p}/tasks",
                 produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody                                                 // JSON in the same class
    TaskResponse createJson(@PathVariable UUID p, CreateTaskRequest request) { ... }
}
```

Bad:

```java
@Entity                                  // framework leak
public class Task {
    @ManyToOne ProjectJpaEntity project; // persistence leak and cross-project risk
}
```

Bad:

```java
@RestController
public class TaskController {
    private final TaskRepository tasks;  // controller reaching past the use case
    private final EntityManager em;      // JPA in the REST adapter
}
```

## Mechanical enforcement

Add an ArchUnit test (Phase 2) under `src/test/java/com/example/kanban/architecture/`:

```java
@AnalyzeClasses(packages = "com.example.kanban",
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domain_is_framework_free = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "org.thymeleaf..", "jakarta..",
                    "com.fasterxml..", "org.hibernate..");

    @ArchTest
    static final ArchRule application_does_not_see_adapters = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..adapter..", "..infrastructure..");

    @ArchTest
    static final ArchRule rest_does_not_see_persistence = noClasses()
            .that().resideInAPackage("..adapter.in.rest..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..adapter.out.persistence..", "..application.port.out..");

    @ArchTest
    static final ArchRule web_does_not_see_persistence = noClasses()
            .that().resideInAPackage("..adapter.in.web..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..adapter.out.persistence..", "..application.port.out..");

    @ArchTest
    static final ArchRule web_does_not_see_rest = noClasses()
            .that().resideInAPackage("..adapter.in.web..")
            .should().dependOnClassesThat().resideInAPackage("..adapter.in.rest..");

    @ArchTest
    static final ArchRule rest_does_not_see_web = noClasses()
            .that().resideInAPackage("..adapter.in.rest..")
            .should().dependOnClassesThat().resideInAPackage("..adapter.in.web..");
}
```

ArchUnit has no single "A and B must not be coupled either way" rule, hence the two directed rules.

`archunit-junit5` is not managed by the Spring Boot BOM; pin its current version explicitly. Until the test
exists, `scripts/verify-architecture.sh` is the gate, and it checks both adapters plus the cross-adapter rule.

## Review checklist

- [ ] No controller touches a repository, `EntityManager`, or JPA entity.
- [ ] Page controllers are `@Controller` and return view names/redirects; API controllers are `@RestController`.
- [ ] Both adapters inject inbound ports only.
- [ ] `adapter/in/web` and `adapter/in/rest` do not import each other.
- [ ] No `@Entity`, `@Id`, `@Column`, `@Transactional`, `@Service` in `domain` or `application`.
- [ ] Every task operation takes a `projectId` and uses a scoped port method.
- [ ] No unscoped task lookup or cross-project existence leak.
- [ ] Domain invariants are enforced in constructors/methods, not only in DTO validation.
- [ ] Persistence mapping happens only in the persistence adapter.
- [ ] Form mapping happens only in the web adapter; request/response mapping only in the REST adapter.
- [ ] Project deletion cascades explicitly inside one transaction.
- [ ] Priority is required but never used for ordering.
- [ ] Domain exceptions are translated per surface: error views for pages, `ProblemDetail` for the API.
- [ ] New dependency arrows point inward; no adapter-to-adapter calls.
- [ ] `./scripts/verify-architecture.sh` passes.
