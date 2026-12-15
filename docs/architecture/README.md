# Architecture Overview

A multi-project Kanban board with a server-rendered Thymeleaf UI and a JSON REST API, built as a Spring Boot
Layered Architecture application. The core rule: **source dependencies point inward.** Framework, database,
and HTTP are details around a layered service core.

**Diagrams:** the entity relationship diagram is in [ERD.md](ERD.md). Decisions are in
[ADR-0012](ADR-0012-layered-architecture.md) (layered architecture),
[ADR-0013](ADR-0013-constructor-injection.md) (constructor injection),
[ADR-0014](ADR-0014-users-table-ahead-of-spring-security.md) (users table groundwork),
[ADR-0015](ADR-0015-project-ownership.md) (project ownership),
[ADR-0016](ADR-0016-single-local-user.md) (one local user until Spring Security),
[ADR-0017](ADR-0017-hibernate-ids-and-entity-timestamps.md) (generated ids, entity-owned timestamps),
[ADR-0018](ADR-0018-api-url-versioning.md) (versioned `/api/v1` JSON surface),
[ADR-0019](ADR-0019-per-project-workflow-states.md) (per-project workflow states),
[ADR-0020](ADR-0020-human-readable-ticket-keys.md) (ticket keys and numbering),
[ADR-0021](ADR-0021-read-only-user-references.md) (read-only ticket user references), and
[ADR-0022](ADR-0022-pre-release-api-evolution.md) (pre-release `v1` evolution).

## Layers

```
┌──────────────────────────────────────────────────────────────┐
│ Frameworks & drivers                                         │
│  Spring Boot 4 · Spring MVC (Thymeleaf + REST/JSON)          │
│  Jackson · Hibernate/JPA · PostgreSQL · RFC 9457 ProblemDetail│
│  config  (composition root: Clock bean)                      │
│  ┌────────────────────────────────────────────────────────┐  │
│  │ Controller layer                                       │  │
│  │ @Controller (Thymeleaf pages) @RestController (/api/v1)│  │
│  │  ┌──────────────────────────────────────────────────┐  │  │
│  │  │ Service layer                                    │  │  │
│  │  │  ProjectService · TaskService                    │  │  │
│  │  │  ┌────────────────────────────────────────────┐  │  │  │
│  │  │  │ Repository layer                           │  │  │  │
│  │  │  │  ProjectRepository · TaskRepository        │  │  │  │
│  │  │  │  ┌──────────────────────────────────────┐  │  │  │  │
│  │  │  │  │ Model layer                          │  │  │  │  │
│  │  │  │  │ Project · Task · Priority · WorkflowState │  │  │  │
│  │  │  │  └──────────────────────────────────────┘  │  │  │  │
│  │  │  └────────────────────────────────────────────┘  │  │  │
│  │  └──────────────────────────────────────────────────┘  │  │
│  └────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────┘
```

## Responsibilities

| Layer | Package | Question it answers | Key types |
| --- | --- | --- | --- |
| Model | `com.example.kanban.model` | What is a project, what is a task, what is always true? | `Project`, `Task`, `Priority`, `WorkflowState` JPA entities |
| Repository | `com.example.kanban.repository` | How is state stored? | `ProjectRepository`, `TaskRepository` Spring Data interfaces |
| Service | `com.example.kanban.service` | What operations does the system offer? | `ProjectService`, `TaskService`, `CurrentUserProvider` |
| DTO | `com.example.kanban.dto` | What crosses the HTTP boundary? | Request/response records and page form records |
| Controller | `com.example.kanban.controller` | How is a page or JSON response rendered? | `@Controller` (Thymeleaf), `@RestController` (`/api/v1`), exception handlers |
| Config | `com.example.kanban.config` | How is everything assembled? | `AppConfig` (`Clock`, current-user bean), `LocalCurrentUserProvider`, `LocalUserBootstrap` |
| Exception | `com.example.kanban.exception` | Which application failures are expected? | `ProjectNotFoundException`, `TaskNotFoundException` |

Both controller styles call the same service layer. Neither knows the other exists. Services accept request
DTOs and return response DTOs; entities never leave the service layer.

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

| From \ To | Model | Repository | Service | DTO | Exception | Controller | Config |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Model | — | forbidden | forbidden | forbidden | forbidden | forbidden | forbidden |
| Repository | allowed | — | forbidden | forbidden | forbidden | forbidden | forbidden |
| Service | allowed | allowed | — | allowed | allowed | forbidden | forbidden |
| DTO | allowed (enums) | forbidden | forbidden | — | forbidden | forbidden | forbidden |
| Exception | forbidden | forbidden | forbidden | forbidden | — | forbidden | forbidden |
| Controller | allowed (enums) | forbidden | allowed | allowed | allowed | — | forbidden |
| Config | allowed | allowed | allowed | allowed | allowed | allowed | — |

Dependencies point inward. `config` may depend on everything because it is the composition root, and nothing
depends on `config`.

## Package map (target)

```
com.example.kanban
├── KanbanBoardApplication
├── config           AppConfig (Clock + CurrentUserProvider), LocalUserProperties,
│                    LocalCurrentUserProvider, LocalUserBootstrap
├── controller       ProjectPageController, BoardPageController,
│                    ProjectController, TaskController, BoardController,
│                    RestExceptionHandler, PageExceptionHandler
├── dto              ProjectRequest, TaskRequest, MoveTaskRequest,
│                    ProjectForm, TaskForm, MoveTaskForm,
│                    CreateProjectRequest, UpdateProjectRequest,
│                    CreateTaskRequest, UpdateTaskRequest,
│                    ProjectResponse, TaskResponse, BoardResponse,
│                    ProjectSummaryResponse, CreatedResponse
├── exception        ProjectNotFoundException, TaskNotFoundException
├── model            Project, Task, Priority, WorkflowState
├── repository       ProjectRepository, TaskRepository, ProjectTaskCount
└── service          ProjectService, TaskService, CurrentUserProvider
```

## Request flows

**List projects (page)**

```
GET /projects
  → ProjectPageController (@Controller)
  → ProjectService.listProjects (read-only @Transactional)
  → ProjectRepository.findAllOrderedByName()
  → TaskRepository.countByProject()             (one grouped JPQL query)
  → List<ProjectSummaryResponse> → projects model → projects.html → 200 text/html
```

**List projects (API)**

```
GET /api/v1/projects
  → ProjectController (@RestController)
  → ProjectService.listProjects (read-only @Transactional)
  → ProjectRepository.findAllOrderedByName()
  → TaskRepository.countByProject()
  → List<ProjectSummaryResponse> → ProjectSummaryResponse[] → 200 application/json
```

**Create task (page)**

```
POST /projects/{p}/tasks
  → BoardPageController (@Valid TaskForm + BindingResult)
  → TaskService.createTask (write @Transactional)
  → ProjectRepository.existsById(p)             (else 404 page)
  → TaskRepository.nextPosition(p, BACKLOG)
  → Task entity → TaskRepository.save(task)
  ← 303 redirect to /projects/{p}/board
```

**Create task (API)**

```
POST /api/v1/projects/{p}/tasks
  → TaskController (@Valid CreateTaskRequest)
  → TaskService.createTask (write @Transactional)
  → ProjectRepository.existsById(p)             (else 404)
  → TaskRepository.nextPosition(p, BACKLOG)
  → Task entity → TaskRepository.save(task)
  ← 201 Created, Location: /api/v1/projects/{p}/tasks/{t}, CreatedResponse
```

**Move task (API)**

```
PUT /api/v1/projects/{p}/tasks/{t}/state
  → TaskController (@Valid MoveTaskRequest)
  → TaskService.moveTask (write @Transactional)
  → TaskRepository.findByProjectIdAndId(p, t)   (else 404)
  → no-op if state unchanged
  → nextPosition(p, targetState) before task.setState/setPosition/setUpdatedAt
    (a JPQL read auto-flushes, so changing state first would make the task count itself)
  → save
  ← 200, TaskResponse
```

**Delete project (either surface)**

```
DELETE /api/v1/projects/{p}   or   POST /projects/{p}/delete
  → ProjectService.deleteProject (single @Transactional method)
  → ProjectRepository.existsById(p)               (else 404)
  → TaskRepository.deleteByProjectId(p)
  → ProjectRepository.deleteById(p)
  ← 204 No Content            or   303 redirect to /projects
```

## Invariants and rules

Service-enforced:

1. Project name is non-null, trimmed, and non-empty (≤120).
2. Task title is non-null, trimmed, and non-empty (≤150).
3. A task always has exactly one project and one state.
4. Priority is never null; `MEDIUM` is the default.
5. Position is `>= 0`.
6. `createdAt` and `updatedAt` are set by the entity (`Instant.now()` in the constructor, `touch()` on
   mutation); services never read the wall clock.
7. Moving to the same state is a no-op and does not change `updatedAt`.
8. Services map entities to DTOs; entities never leave the service layer.

Application-enforced:

9. Cross-project task access is reported as missing (404).
10. New/moved tasks append to the end of the destination column. A move reads the destination position before
    it changes the task's state, because Hibernate flushes pending changes before a JPQL query.
11. Positions are scoped per `(project, state)`.
12. Project deletion removes its tasks first, then the project, in one `@Transactional` method.
13. Board columns are ordered by enum; cards by `position`.
14. Priority never affects ordering.
15. No `@Autowired` in `src/main`; constructor injection only (ADR-0013).

Controller-enforced:

16. Page mutations use POST-redirect-GET; no business rules in templates.
17. Every task route includes the project id; no task-only URL.
18. Form validation re-renders the page with field errors and preserved input.
19. `th:text` only for user content; `th:utext` is forbidden.
20. Controllers never import JPA entities; they work with DTOs.
21. Errors render `error/400` or `error/404`, never JSON on a page route.
22. Both advices are scoped with `assignableTypes`, because page and REST controllers share `controller`, and
    both are ordered first so Boot's general `ProblemDetailsExceptionHandler` cannot take their failures.

REST-enforced:

23. Resource-oriented paths under `/api/v1`; no verbs in URLs.
24. Create returns `201` + `Location`; delete returns `204`; updates return `200`.
25. Errors use RFC 9457 `ProblemDetail` with `application/problem+json`.
26. JSON only; no cookies, CSRF, or CORS in the MVP.
27. The scoped REST advice is ordered first so its handlers win over Boot's general `ProblemDetailsExceptionHandler`;
    framework failures it does not declare (415, non-UUID path segment, unmapped path) fall through to Boot and
    still use `application/problem+json`.

Ownership (schema-enforced, V3):

- Every project has exactly one owner: `projects.owner_id` is `NOT NULL` and references `users(id)`.
- A user may own zero or many projects; deleting a user with projects is blocked by `ON DELETE RESTRICT`.
- Tasks inherit ownership through their project and have no `owner_id`.
- Owner-scoped queries and cross-owner 404 behavior are deferred to the security phase (ADR-0015); the MVP
  still lists all projects until then.
- The service resolves the owner through `service.CurrentUserProvider`. Until Spring Security, the configured
  `config.LocalCurrentUserProvider` supplies one local user, seeded by `LocalUserBootstrap` (ADR-0016). Request
  DTOs never carry an owner id.

## Cross-cutting concerns

| Concern | Mechanism | ADR |
| --- | --- | --- |
| Layering | Packages with inward dependencies | 0012 |
| Transactions | `@Transactional` on service mutations and multi-read queries; single reads rely on Spring Data | 0012 |
| Time | Entity-owned timestamps: constructors use `Instant.now()`, `touch()` refreshes `updatedAt`; `Clock` only for non-entity time | 0017 |
| IDs | Hibernate-generated UUIDs via `@GeneratedValue(strategy = GenerationType.UUID)` | 0017 |
| Dependency injection | Constructor injection; no `@Autowired` in `src/main` | 0013 |
| Schema | Flyway migrations; Hibernate `validate` | 0004 (historical), 0012 |
| Project/board model | Project entity; board is a projection | 0007 |
| Task scoping | Project-scoped repository methods; 404 on mismatch | 0007 |
| Priority | String-persisted enum; display only | 0008 |
| Project deletion | Explicit cascade in one `@Transactional` method; FK `RESTRICT` | 0009 |
| Delivery | Thymeleaf pages plus `/api/v1` JSON over one service layer | 0011 |
| Pages | `@Controller` + POST-redirect-GET + scoped advice | 0011, 0012 |
| REST contract | `@RestController`, `/api/v1`, status codes, `Location` | 0010, 0011 |
| Errors | page advice → error views; REST advice → `ProblemDetail` | 0011, 0012 |
| Users schema | `users` table in V2; `projects.owner_id` in V3; no security wiring or owner scoping yet | 0014, 0015 |
| Current user | `CurrentUserProvider` port; config-backed local user until Spring Security | 0016 |
| Boundary enforcement | `scripts/verify-architecture.sh` | 0012 |
| Integration tests | Local `kanban_test` profile; tagged Testcontainers | 0006 |

## Decisions

| ADR | Title | Status |
| --- | --- | --- |
| [0001](ADR-0001-clean-architecture.md) | Clean Architecture with inward dependencies | superseded by 0012 |
| [0002](ADR-0002-single-gradle-module.md) | Single Gradle module | accepted |
| [0003](ADR-0003-enum-workflow-states.md) | Enum-based workflow states | superseded by 0019 |
| [0004](ADR-0004-separate-jpa-model.md) | Separate JPA entity and domain model | superseded by 0012 |
| [0005](ADR-0005-transaction-boundary.md) | Transaction boundary via `TransactionTemplate` decorators | superseded by 0012 |
| [0006](ADR-0006-integration-testing.md) | Integration testing without Docker | accepted |
| [0007](ADR-0007-project-owns-board.md) | Project owns an implicit board | accepted |
| [0008](ADR-0008-priority-enum.md) | Priority enum persisted as a string | accepted |
| [0009](ADR-0009-project-deletion.md) | Explicit application-level project deletion | accepted |
| [0010](ADR-0010-rest-api.md) | JSON REST API replaces the server-rendered UI | superseded by 0011 |
| [0011](ADR-0011-hybrid-delivery.md) | Thymeleaf UI plus JSON REST API over one service layer | accepted |
| [0012](ADR-0012-layered-architecture.md) | Spring Boot Layered Architecture | accepted |
| [0013](ADR-0013-constructor-injection.md) | Constructor injection only | accepted |
| [0014](ADR-0014-users-table-ahead-of-spring-security.md) | Users table ahead of Spring Security | accepted |
| [0015](ADR-0015-project-ownership.md) | Projects belong to a user | accepted |
| [0016](ADR-0016-single-local-user.md) | One local user until Spring Security | accepted |
| [0017](ADR-0017-hibernate-ids-and-entity-timestamps.md) | Hibernate-generated ids and entity-owned timestamps | accepted |
| [0018](ADR-0018-api-url-versioning.md) | Version the JSON API in the URL | superseded by 0022 (pre-release only) |
| [0019](ADR-0019-per-project-workflow-states.md) | Per-project workflow states | accepted |
| [0020](ADR-0020-human-readable-ticket-keys.md) | Human-readable ticket keys and per-project numbering | accepted |
| [0021](ADR-0021-read-only-user-references.md) | Read-only user references for assignee, reporter, and tester | accepted |
| [0022](ADR-0022-pre-release-api-evolution.md) | Evolve `/api/v1` in place before the first release | accepted |

Template: [template.md](template.md). New decisions: `/adr <title>`.

## Extended later

pagination, CORS, Spring Security and multi-user authorization (ownership is already recorded
by `projects.owner_id`), a SPA or mobile client over the same API, multiple boards per project,
drag-and-drop, priority filters, due dates, labels, comments, activity history, notifications,
archiving. Each needs an ADR and must not bend the dependency rule. The API is already versioned in the URL
(`/api/v1`, ADR-0018) and may evolve in place until the first release (ADR-0022).
