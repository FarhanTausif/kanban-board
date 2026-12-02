---
name: Layered Architecture
description: Layer responsibilities, dependency matrix, allowed imports, project scoping, and boundary review checklist for the Spring Boot layered architecture codebase.
---

# Layered Architecture Boundaries

## Layers and responsibilities

All code lives under `com.example.kanban`:

| Layer | Package | Owns | May import |
| --- | --- | --- | --- |
| Model | `com.example.kanban.model` | `Project`, `Task`, `Priority`, `WorkflowState` JPA entities | JDK, Jakarta Persistence |
| Repository | `com.example.kanban.repository` | Spring Data JPA repositories + JPQL | model, Jakarta Persistence, Spring Data |
| Service | `com.example.kanban.service` | `ProjectService`, `TaskService`, transaction boundaries, entity ↔ DTO mapping | model, repository, dto, exception, JDK, Spring stereotype/transaction |
| DTO | `com.example.kanban.dto` | Request/response records and page form records | JDK, Jakarta Validation, model enums |
| Controller | `com.example.kanban.controller` | `@Controller` (Thymeleaf), `@RestController` (`/api`), exception handlers | service, dto, exception, Spring MVC, Thymeleaf, Jackson |
| Config | `com.example.kanban.config` | `Clock` bean, wiring | JDK, Spring, any layer |
| Exception | `com.example.kanban.exception` | `ProjectNotFoundException`, `TaskNotFoundException` | JDK |

`KanbanBoardApplication` sits at the root and only bootstraps Spring. Each package keeps a `package-info.java`
so the layer intent is visible even when the package is empty.

## Dependency matrix

`→` means "may depend on". Anything not shown is forbidden.

```
config → model, repository, service, dto, exception, controller
controller → service, dto, exception
service → model, repository, dto, exception
repository → model
dto → model (enums only)
exception → (nothing)
model → (nothing)
```

- `service` must not see `controller` or `config`.
- `model` must not see anything outside JDK + Jakarta Persistence.
- `repository` must not see `service`, `dto`, `controller`, or `config`.
- `dto` must stay framework-free (no Spring, no Jackson, no JPA).
- `controller` must not see `repository` or JPA entities.
- Controllers and services live in different layers; a controller that reaches a repository is a design smell:
  add or extend a service method.

## Allowed / forbidden imports

| Package | Forbidden |
| --- | --- |
| `model` | `org.springframework..`, `org.thymeleaf..`, `jakarta.servlet..`, `com.fasterxml..`, `org.flywaydb..`, `com.example.kanban.controller..`, `com.example.kanban.service..`, `com.example.kanban.repository..`, `com.example.kanban.dto..`, `com.example.kanban.exception..`, `com.example.kanban.config..` |
| `repository` | `org.springframework.web..`, `org.thymeleaf..`, `com.fasterxml..`, `com.example.kanban.controller..`, `com.example.kanban.service..`, `com.example.kanban.dto..`, `com.example.kanban.config..` |
| `service` | `org.springframework.web..`, `org.thymeleaf..`, `com.fasterxml..`, `jakarta.persistence..`, `com.example.kanban.controller..`, `com.example.kanban.config..` |
| `dto` | `org.springframework..`, `org.thymeleaf..`, `com.fasterxml..`, `jakarta.persistence..`, `com.example.kanban.service..`, `com.example.kanban.repository..`, `com.example.kanban.controller..`, `com.example.kanban.config..` |
| `exception` | `org.springframework..`, `org.thymeleaf..`, `com.fasterxml..`, `jakarta..`, any other `com.example.kanban` layer |
| `controller` | `org.springframework.data..` (no repository imports; go through service), `jakarta.persistence..` (no entities), `com.example.kanban.repository..` |

## DTO boundary

- Services accept request DTOs and return response DTOs. Entities never leave the service layer.
- Controllers bind HTTP input to form/request DTOs and pass them to services; they never import or return
  `Project` or `Task`.
- Page form records and API request records are separate even when they look similar. Sharing one record
  between the page and JSON surfaces couples two contracts.
- Mapping (entity ↔ DTO) happens in the service layer, inside the transaction.

## Aggregates and entities

- `Project` is the aggregate root for project metadata. A board is a projection of that project's tasks; there
  is no `Board` entity.
- `Task` references a project by immutable `projectId`; it does not hold a `Project` object.
- 12 service methods:
  - project: `createProject`, `getProject`, `updateProject`, `deleteProject`, `listProjects`;
  - task: `createTask`, `getTask`, `listTasks`, `updateTask`, `deleteTask`, `moveTask`, `getBoard`.
- Two Spring Data repositories: `ProjectRepository`, `TaskRepository`.
- Entities contain no business logic; they are data carriers with JPA annotations only.

## Project scoping is part of the repository contract

```java
public interface TaskRepository extends JpaRepository<Task, UUID> {

    Optional<Task> findByProjectIdAndId(UUID projectId, UUID taskId);

    List<Task> findAllForProject(UUID projectId);       // position ASC

    int nextPosition(UUID projectId, WorkflowState state);

    List<ProjectTaskCount> countByProject();

    void deleteByProjectId(UUID projectId);
}
```

- Do not add an unscoped task `findById(UUID)` that services can use.
- A task from another project must be indistinguishable from a missing one. The service returns the same
  `TaskNotFoundException`; both controller styles map it to 404.
- `createTask` checks `ProjectRepository.existsById` before constructing the task.
- `moveTask` and `updateTask` load through `findByProjectIdAndId`.

## Scoping rules

1. Every task belongs to exactly one project; task access is project-scoped, never global.
2. A task from another project is reported as missing (404), never fetched or modified.
3. Positions are scoped to `(project, state)`; priority never participates in ordering.
4. Project deletion: tasks first, then the project, in one `@Transactional` service method.

## Error handling boundaries

Both advices live in `controller`, but page and REST controllers share the package. Scope each advice with
`assignableTypes`:

```java
@ControllerAdvice(assignableTypes = {ProjectPageController.class, BoardPageController.class})
class PageExceptionHandler { /* returns "error/404" or "error/400" */ }

@RestControllerAdvice(assignableTypes = {ProjectController.class, TaskController.class, BoardController.class})
class RestExceptionHandler { /* returns ProblemDetail */ }
```

`basePackages` cannot distinguish the two styles here. An unscoped REST advice would answer a browser request
with JSON; an unscoped page advice could intercept an API request.

## Dependency rule enforcement

`scripts/verify-architecture.sh` enforces the mechanical part:

- `model` must be plain JPA + JDK only.
- `repository` must not see web, service, DTO, controller, or config code.
- `service` must not see Spring MVC, Thymeleaf, Jackson, JPA, or controller/config classes.
- `dto` and `exception` stay framework-free.
- `controller` must not reach repositories or JPA entities directly.
- No `@Autowired` in `src/main`; constructor injection only.
- No `@Entity`/`@Table`/`@Id`/`@Column`/`@Enumerated` outside `model`.
- No `@Transactional` outside `service`/`repository`.
- No `th:utext` in templates and no unsafe `ddl-auto` value.

## Review checklist

- [ ] No controller touches a repository or a JPA entity; all go through services.
- [ ] No `@Autowired` in `src/main`; constructor injection only.
- [ ] No `@Entity`, `@Id`, `@Column`, `@Transactional` outside `model`/`service`/`repository`.
- [ ] Services return DTOs; entities never leave the service layer.
- [ ] Every task operation takes a `projectId` and uses a scoped repository method.
- [ ] No unscoped task lookup or cross-project existence leak.
- [ ] Entities contain no business logic; they are data carriers.
- [ ] Mapping (entity ↔ DTO) happens in the service, not in `model` or the controller.
- [ ] Project deletion cascades explicitly inside one `@Transactional` method.
- [ ] Priority is required but never used for ordering.
- [ ] Both exception advices are scoped with `assignableTypes`.
- [ ] `./scripts/verify-architecture.sh` passes.
