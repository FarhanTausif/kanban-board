# Architecture Overview

A multi-project Kanban board with a server-rendered Thymeleaf UI and a JSON REST API, built as a Spring Boot
Layered Architecture application. Every project owns one implicit board whose ordered columns are per-project
`workflow_states` rows (seven defaults: Backlog, To Do, In Progress, Review, Verification, Blocked, Done).
Tickets carry human-readable keys (`PREFIX-N`), type, optional story points, and references to users as
assignee, reporter, and tester. The core rule: **source dependencies point inward.** Framework, database, and
HTTP are details around a layered service core.

**Diagrams:** the entity relationship diagram is in [ERD.md](ERD.md). Decisions are in
[ADR-0012](ADR-0012-layered-architecture.md) (layered architecture),
[ADR-0013](ADR-0013-constructor-injection.md) (constructor injection),
[ADR-0014](ADR-0014-users-table-ahead-of-spring-security.md) (users table groundwork),
[ADR-0015](ADR-0015-project-ownership.md) (project ownership),
[ADR-0016](ADR-0016-single-local-user.md) (one local user until Spring Security),
[ADR-0017](ADR-0017-hibernate-ids-and-entity-timestamps.md) (generated ids, entity-owned timestamps),
[ADR-0018](ADR-0018-api-url-versioning.md) (versioned `/api/v1` JSON surface; strict rule superseded
pre-release by ADR-0022),
[ADR-0019](ADR-0019-per-project-workflow-states.md) (per-project workflow states),
[ADR-0020](ADR-0020-human-readable-ticket-keys.md) (ticket keys and numbering),
[ADR-0021](ADR-0021-read-only-user-references.md) (read-only ticket user references), and
[ADR-0022](ADR-0022-pre-release-api-evolution.md) (pre-release `v1` evolution).

## Layers

```
┌──────────────────────────────────────────────────────────────────┐
│ Frameworks & drivers                                             │
│  Spring Boot 4 · Spring MVC (Thymeleaf + REST/JSON)              │
│  Jackson · Hibernate/JPA · PostgreSQL · RFC 9457 ProblemDetail   │
│  config  (composition root: Clock, CurrentUserProvider, bootstrap)│
│  ┌────────────────────────────────────────────────────────────┐  │
│  │ Controller layer                                           │  │
│  │ @Controller (Thymeleaf pages) @RestController (/api/v1)    │  │
│  │  ┌──────────────────────────────────────────────────────┐  │  │
│  │  │ Service layer                                        │  │  │
│  │  │  ProjectService · TaskService · UserService          │  │  │
│  │  │  ┌────────────────────────────────────────────────┐  │  │  │
│  │  │  │ Repository layer                               │  │  │  │
│  │  │  │  ProjectRepository · TaskRepository            │  │  │  │
│  │  │  │  WorkflowStateRepository · UserRepository      │  │  │  │
│  │  │  │  ┌──────────────────────────────────────────┐  │  │  │  │
│  │  │  │  │ Model layer                              │  │  │  │  │
│  │  │  │  │ Project · Task · User · WorkflowState   │  │  │  │  │
│  │  │  │  │ Priority · TaskType · UserRole           │  │  │  │  │
│  │  │  │  └──────────────────────────────────────────┘  │  │  │  │
│  │  │  └────────────────────────────────────────────────┘  │  │  │
│  │  └──────────────────────────────────────────────────────┘  │  │
│  └────────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────┘
```

## Responsibilities

| Layer | Package | Question it answers | Key types |
| --- | --- | --- | --- |
| Model | `com.example.kanban.model` | What is a project, state, task, or user, and what is always true? | Entities `Project`, `WorkflowState`, `Task`, `User`; enums `Priority`, `TaskType`, `UserRole` |
| Repository | `com.example.kanban.repository` | How is state stored and queried? | `ProjectRepository`, `TaskRepository`, `WorkflowStateRepository`, read-only `UserRepository` |
| Service | `com.example.kanban.service` | What operations does the system offer? | `ProjectService`, `TaskService`, `UserService`, `CurrentUserProvider`, `TextValidation`, `WorkflowStateDefaults` (public `NAMES` shared with the create form), package-private `WorkflowStateReconciler` |
| DTO | `com.example.kanban.dto` | What crosses the HTTP boundary? | Request/response records, page form records, `UserSummaryResponse`, workflow state records |
| Controller | `com.example.kanban.controller` | How is a page or JSON response rendered? | `@Controller` (Thymeleaf), `@RestController` (`/api/v1`), scoped exception handlers |
| Config | `com.example.kanban.config` | How is everything assembled? | `AppConfig` (`Clock`, `CurrentUserProvider`), `LocalUserProperties`, `LocalCurrentUserProvider`, `LocalUserBootstrap` |
| Exception | `com.example.kanban.exception` | Which application failures are expected? | `ProjectNotFoundException`, `TaskNotFoundException`, `ProjectPrefixAlreadyUsedException`, `WorkflowStateNotFoundException`, `WorkflowStateInUseException`, `InvalidRequestException` |

Both controller styles call the same service layer. Neither knows the other exists. Services accept request
DTOs and return response DTOs; entities never leave the service layer. `UserService` is a read-only directory
(ADR-0021); there is no login, user creation, or account mutation in this phase.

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
depends on `config`. Controllers never import JPA entities (`Project`, `Task`, `User`, `WorkflowState`) and
`UserRepository` never exposes `password_hash`.

## Package map

```
com.example.kanban
├── KanbanBoardApplication
├── config           AppConfig (Clock + CurrentUserProvider), LocalUserProperties,
│                    LocalCurrentUserProvider, LocalUserBootstrap
├── controller       ProjectPageController, BoardPageController,
│                    ProjectController, TaskController, BoardController, UserController,
│                    PageExceptionHandler, RestExceptionHandler
├── dto              ProjectRequest, TaskRequest, MoveTaskRequest, ReorderTaskRequest,
│                    WorkflowStateRequest,
│                    ProjectForm, ProjectEditForm, TaskForm, MoveTaskForm, ReorderTaskForm,
│                    CreateProjectRequest, UpdateProjectRequest, WorkflowStateInput,
│                    CreateTaskRequest, UpdateTaskRequest,
│                    ProjectResponse, ProjectSummaryResponse, TaskResponse, BoardResponse,
│                    BoardColumnResponse, WorkflowStateResponse, UserSummaryResponse,
│                    CreatedResponse
├── exception        ProjectNotFoundException, TaskNotFoundException,
│                    ProjectPrefixAlreadyUsedException, WorkflowStateNotFoundException,
│                    WorkflowStateInUseException, InvalidRequestException
├── model            Project, WorkflowState, Task, User entities;
│                    Priority, TaskType, UserRole enums
├── repository       ProjectRepository, TaskRepository, WorkflowStateRepository,
│                    UserRepository, TaskRepository.ProjectTaskCount
└── service          ProjectService, TaskService, UserService, CurrentUserProvider,
                     TextValidation, WorkflowStateDefaults, WorkflowStateReconciler
```

## Request flows

**List projects (page and API)**

```
GET /projects  or  GET /api/v1/projects
  → ProjectPageController / ProjectController
  → ProjectService.listProjects (read-only @Transactional)
  → ProjectRepository.findAllOrderedByName()
  → TaskRepository.countByProject()             (one grouped JPQL query)
  → List<ProjectSummaryResponse> (includes projectPrefix, taskCount, updatedAt)
```

**Create project (API; page mirrors via form POST)**

```
POST /api/v1/projects
  → ProjectController (@Valid CreateProjectRequest)
  → ProjectService.createProject (write @Transactional)
  → normalize/validate projectPrefix and name (InvalidRequestException → 400)
  → default workflow states unless request supplies an ordered list
  → ProjectRepository.existsByProjectPrefix(prefix)  (else 409)
  → Project(owner = CurrentUserProvider.currentUserId(), prefix, name, description)
  → ProjectRepository.saveAndFlush(project)
    (a concurrent loser's uq_projects_project_prefix violation → ProjectPrefixAlreadyUsedException → 409)
  → WorkflowStateRepository.saveAll(default/user states)
  ← 201 Created, Location, CreatedResponse
```

The prefix is required, unique, uppercase, 2–10 letters/digits starting with a letter, and immutable after
creation. If `workflowStates` is omitted, the seven predefined states are created; if present, it must contain
at least one non-blank name with no duplicate names case-insensitively.

**Update project and workflow states**

```
PUT /api/v1/projects/{p}  or  POST /projects/{p}
  → ProjectService.updateProject (write @Transactional)
  → findProject(p)                               (else 404)
  → validate name; ignore any prefix (immutable)
  → if workflowStates == null: leave states unchanged
  → WorkflowStateReconciler.planUpdate validates the complete ordered list:
      - entries with id must match a project-scoped existing state
        (rename/reorder; duplicate id/name is 400; foreign id is 404)
      - entries without id add states at their list position
      - omitted existing states are removed only if no tasks reference them
        (else WorkflowStateInUseException → 409)
  → project.setName/setDescription/touch/save
  → WorkflowStateReconciler.apply runs state deletes then a temporary-name rename flush
    then saves, normalizing positions to 0..n-1, inside ProjectService's transaction
  ← ProjectResponse (with ordered workflowStates)
```

The page edit form is loaded from `GET /projects?edit={id}` or from the board's in-place **Edit workflow** modal;
it carries existing state ids alongside names, renders validation failures as field errors, and posts to the
project route or `POST /projects/{p}/board/edit` (which delegates to the same `updateProject` service method and
redirects back to the board). Project prefixes stay read-only and immutable. `ProjectService` remains the
transaction owner and project-CRUD orchestrator; `WorkflowStateReconciler` is a package-private helper holding
the workflow-state create/update/apply rules, so reconciliation can be unit-tested without project CRUD.

**Create task (page and API)**

```
POST /projects/{p}/tasks  or  POST /api/v1/projects/{p}/tasks
  → BoardPageController / TaskController (@Valid form/request)
  → TaskService.createTask (write @Transactional)
  → ProjectRepository.findByIdForUpdate(p)       (PESSIMISTIC_WRITE lock; else 404)
  → WorkflowStateRepository.findByProjectIdOrderByPositionAsc(p) first state
  → validate title, storyPoints >= 0, assignee/tester user ids exist
  → defaults: priority = MEDIUM when null, type = TASK when null
  → reporter = CurrentUserProvider.currentUserId()
  → TaskRepository.nextPosition(p, initialState.id)
  → project.nextTicketNumber()                    (counter increment under lock)
  → taskRepository.save(task)
  ← redirect to the board / 201 Created, Location, CreatedResponse
```

**Move task (page and API)**

```
PUT /api/v1/projects/{p}/tasks/{t}/state  or  POST /projects/{p}/tasks/{t}/state
  → MoveTaskRequest / MoveTaskForm with target stateId
  → TaskService.moveTask (write @Transactional)
  → TaskRepository.findByProjectIdAndId(p, t)    (else 404)
  → ProjectRepository.findByIdForUpdate(p)       (PESSIMISTIC_WRITE; serializes position reads)
  → no-op if task.stateId == target stateId
  → WorkflowStateRepository.findByProjectIdAndId(p, target stateId)
    (missing or other-project state → WorkflowStateNotFoundException → 404)
  → nextPosition(p, targetStateId) before task.setStateId/setPosition/touch
    (a JPQL read auto-flushes, so changing state first would make the task count itself)
  → save
  ← 200 TaskResponse / redirect to the board
```

**Reorder task within its column (page and API)**

```
PUT /api/v1/projects/{p}/tasks/{t}/position  or  POST /projects/{p}/tasks/{t}/position
  → ReorderTaskRequest / ReorderTaskForm with zero-based final position
  → TaskService.reorderTask (write @Transactional)
  → TaskRepository.findByProjectIdAndId(p, t)    (else 404)
  → ProjectRepository.findByIdForUpdate(p)       (PESSIMISTIC_WRITE; serializes reindexing)
  → WorkflowStateRepository.findByProjectIdAndId(p, stateId)
  → TaskRepository.findAllForProjectState(p, stateId)  (ORDER BY position ASC, id ASC)
  → validate position in 0..size-1              (else InvalidRequestException → 400)
  → same index: return current response; no timestamp changes
  → remove/reinsert at final index; normalize 0..n-1; touch moved/changed tasks
  → taskRepository.saveAll(changed)
  ← 200 TaskResponse / redirect to the board
```

**Board read (page and API)**

```
GET /projects/{p}/board  or  GET /api/v1/projects/{p}/board
  → TaskService.getBoard (read-only @Transactional)
  → findProject(p)                               (else 404)
  → WorkflowStateRepository.findByProjectIdOrderByPositionAsc(p)
  → TaskRepository.findAllForProject(p)          (ordered by position)
  → group tasks by stateId, preserving task position order within each column
  → BoardResponse(projectId, projectPrefix, projectName,
                  columns: List<BoardColumnResponse(stateId, stateName, position, tasks)>)
```

The board page also loads `ProjectService.getProject(p)` for the in-place edit-workflow modal and
`UserService.listUsers()` for the assignee/tester pickers, exposing `editProjectForm`, `editProjectAction`,
`openProjectModal`, `editingProjectId`, `users`, `userNames`, `priorities`, and `types` in addition to the board
and task forms. Drag-and-drop on the page is a progressive enhancement that submits the existing move form for
cross-column drops and the position form for same-column drops; the select + Move and Move up/down controls
remain accessible fallbacks (ADR-0023).

**Delete project (either surface)**

```
DELETE /api/v1/projects/{p}   or   POST /projects/{p}/delete
  → ProjectService.deleteProject (single @Transactional method)
  → ProjectRepository.existsById(p)               (else 404)
  → TaskRepository.deleteByProjectId(p)
  → WorkflowStateRepository.deleteByProjectId(p)
  → ProjectRepository.deleteById(p)
  ← 204 No Content            or   redirect to /projects
```

`ON DELETE RESTRICT` foreign keys are the final safety net for raw SQL deletes.

**List users (API; page directory for pickers)**

```
GET /api/v1/users  or  UserService.listUsers()
  → UserRepository.findAllOrderedByUsername()     (LOWER(username), username)
  → List<UserSummaryResponse(id, username)>
```

## Invariants and rules

Service-enforced / schema-backed:

1. Project name is non-null, trimmed, non-empty, and at most `Project.MAX_NAME_LENGTH` (120) characters;
   names may repeat.
2. Project prefix is required on create, trimmed/normalized uppercase, 2–10 characters matching
   `^[A-Z][A-Z0-9]{1,9}$`, unique across projects, and immutable after creation. The duplicate-prefix
   pre-check is a fast path; a concurrent insert that still violates `uq_projects_project_prefix` is translated
   to the same conflict (409), while unrelated integrity failures remain server errors.
3. Every project has at least one workflow state; default states are `Backlog`, `To Do`, `In Progress`,
   `Review`, `Verification`, `Blocked`, `Done` in that order, defined once in `WorkflowStateDefaults.NAMES`
   and shared with the create-project page form.
4. Workflow state names are trimmed, non-empty, at most `WorkflowState.MAX_NAME_LENGTH` (80) characters,
   unique per project case-insensitively; positions are normalized to `0..n-1`; a state with tasks cannot be
   removed (409).
5. Task title is non-null, trimmed, non-empty, and at most `Task.MAX_TITLE_LENGTH` (150) characters.
   `TextValidation.requireMaxLength` enforces these limits in the service layer using the entity constants,
   so DTO annotations are not the only guard.
6. A task always has exactly one project and one state from that project; a task or state from another project
   is reported as missing (404).
7. `priority` is never null; new tasks default to `MEDIUM`; `type` is never null and new tasks default to
   `TASK`; both are stored as enum names and `priority` never affects ordering/filtering.
8. `position >= 0`; creating or moving a task appends to the end of the destination `(project, state)` column;
   moving to the same state is a no-op and does not change `updatedAt`. Reordering within the current column
   takes the zero-based final index after removing the task; invalid indexes are `400`, the column is
   normalized to `0..n-1`, and only moved/changed tasks are touched. Create, move, and reorder lock the project
   row (`PESSIMISTIC_WRITE`) so position allocation/reindexing serializes per project. Cross-column
   reorder/insertion at an arbitrary index is out of scope (ADR-0023).
9. Ticket numbers start at 1 per project, are unique within the project, and are immutable. Creation locks the
   project row (`PESSIMISTIC_WRITE`) and increments `ticket_counter`; the derived key is
   `projectPrefix + "-" + ticketNumber`. The same lock serializes task move and reorder positions.
10. `storyPoints` is optional, zero or more when present, and cleared when null on update. `assigneeId` and
    `testerId` are optional, must reference existing user rows, and are cleared when null on update.
11. `reporterId` is required, resolved from `CurrentUserProvider` on create, and never accepted from a request
    DTO or changed by update.
12. `createdAt` and `updatedAt` are set by the entity (`Instant.now()` in constructors, `touch()` on
    mutation); services never read the wall clock. `Project.nextTicketNumber()` owns the counter increment.
13. Services map entities to DTOs; entities never leave the service layer.

Application-enforced:

14. Task operations take a `projectId` and use scoped repository methods only; there is no unscoped task or
    workflow-state lookup available to services. Cross-project task access and state ids are 404.
15. Project deletion removes tasks, then workflow states, then the project in one `@Transactional` method.
16. Board columns are ordered by `workflow_states.position`; cards are ordered by `tasks.position` within a
    column. Priority never participates in ordering.
17. No `@Autowired` in `src/main`; constructor injection only (ADR-0013).
18. A `Project` row is locked for task creation ticket allocation and for move/reorder position changes; the
    `(project_id, ticket_number)` unique constraint is the ticket safety net. Project and workflow-state writes
    and reads stay inside service transactions.
19. User ids are global (not project-scoped); a missing user id is a validation failure (400), not an ignored
    value. `UserSummaryResponse(id, username)` is the only user shape crossing HTTP; credentials never appear
    in controllers, DTOs, page models, or JSON.

Controller-enforced:

20. Page mutations use POST-redirect-GET; no business rules in templates. Project create/edit modals scroll
    internally with fixed header/footer; the board is viewport-pinned with its horizontal scrollbar at the
    bottom of the screen and columns scrolling internally. The board opens the shared edit-workflow modal in
    place and posts to `/projects/{projectId}/board/edit`.
21. Every task route includes the project id; no task-only URL. The page move form submits `stateId`; the API
    move payload carries `stateId`. Reordering submits `position` to the page `/position` route or API
    `PUT .../position`; drag-and-drop submits those forms and keeps select + Move and Move up/down fallbacks.
22. Form validation re-renders the page with field errors and preserved input; project create maps duplicate
    prefixes and project update binds one indexed `states` list of `{ id, name }` rows so each id stays paired
    with its name, mapping invalid state lists and in-use-state removal to field errors via the shared
    `ProjectEditRequests.updateProject` helper used by both page controllers. Board page exceptions for missing
    workflow states map to 404 and invalid input to 400.
23. `th:text` only for user content; `th:utext` is forbidden.
24. Controllers never import JPA entities; they work with DTOs. The board page uses `UserService` for the
    read-only picker directory and `TaskType`/`Priority` enums for selects.
25. Errors render `error/400` or `error/404` on page routes, never JSON. `PageExceptionHandler` maps
    `ProjectNotFoundException`, `TaskNotFoundException`, `WorkflowStateNotFoundException` to 404 and
    `BindException`, `MethodArgumentTypeMismatchException`, `InvalidRequestException` to 400. A bare
    `IllegalArgumentException` is not mapped and surfaces as a server error.
26. Both advices are scoped with `assignableTypes`, because page and REST controllers share `controller`, and
    both are ordered first so Boot's general `ProblemDetailsExceptionHandler` cannot take their failures.
    The REST advice covers `ProjectController`, `TaskController`, `BoardController`, and `UserController`.

REST-enforced:

27. Resource-oriented paths under `/api/v1`; no verbs in URLs. `GET /api/v1/users` is a read-only directory.
28. Create returns `201` + `Location`; delete returns `204`; updates/reads return `200`.
29. Errors use RFC 9457 `ProblemDetail` with `application/problem+json`. `RestExceptionHandler` maps missing
    project/task/state to 404 (`https://kanban.example/errors/not-found`), duplicate prefix and in-use state to
    409 (`.../conflict`), `InvalidRequestException` validation failures to 400 (`.../validation`), field
    validation errors with an `errors` array, and unreadable bodies to 400 (`.../malformed-request`). A bare
    `IllegalArgumentException` from the JDK, Spring, or Hibernate is not mapped and surfaces as a server error.
30. Framework failures the REST advice does not declare (415, non-UUID path segment, unmapped path) fall
    through to Boot and still use `application/problem+json`.
31. JSON only; no cookies, CSRF, or CORS in the MVP. Before the first release, breaking changes evolve
    `/api/v1` in place (ADR-0022); from the first release onward, additive changes stay in `v1` and breaking
    changes add `/api/v2` (ADR-0018).
32. Enums are serialized by name (`MEDIUM`, `URGENT`, `TASK`, `SUB_TASK`); workflow states are exposed by
    `stateId`/`stateName`, not an enum. Timestamps are ISO-8601 UTC `Instant` values. Projects are ordered by
    `LOWER(name), name`; tasks by `position`; users by `LOWER(username), username`; workflow states by
    `position`.

Ownership and user references (schema-enforced, V2/V3/V7):

- Every project has exactly one owner: `projects.owner_id` is `NOT NULL` and references `users(id)`.
  A user may own zero or many projects; deleting a referenced user is blocked by `ON DELETE RESTRICT`.
- Tasks inherit project ownership through their project and have no `owner_id`.
- `users` is mapped by read-only `model.User`; `UserRepository` exposes lookups only (`findById`,
  `existsById`, `findAllOrderedByUsername`) and never save/delete. `password_hash` has no accessor and stays
  out of every DTO.
- Owner and reporter resolution use `service.CurrentUserProvider`. Until Spring Security, the configured
  `config.LocalCurrentUserProvider` supplies one local user, seeded by `LocalUserBootstrap` (ADR-0016).
  Request DTOs never carry an owner id or reporter id.
- Owner-scoped queries and cross-owner 404 behavior are deferred to the security phase (ADR-0015); the MVP
  still lists all projects.
- `assignee_id`, `reporter_id`, and `tester_id` are ticket relationships (ADR-0021), not account roles. A
  ticket may have an assignee or tester cleared on update; the reporter stays fixed after creation.

## Cross-cutting concerns

| Concern | Mechanism | ADR |
| --- | --- | --- |
| Layering | Packages with inward dependencies | 0012 |
| Transactions | `@Transactional` on service mutations and multi-read queries; single reads rely on Spring Data | 0012 |
| Time | Entity-owned timestamps: constructors use `Instant.now()`, `touch()` refreshes `updatedAt`; `Clock` only for non-entity time | 0017 |
| IDs | Hibernate-generated UUIDs via `@GeneratedValue(strategy = GenerationType.UUID)` | 0017, 0020 |
| Ticket keys | Unique immutable `projectPrefix` + locked project `ticket_counter` + immutable project-local `ticketNumber`; derived key `PREFIX-N`; unique constraint safety net | 0020 |
| Position concurrency | `createTask`, `moveTask`, and `reorderTask` lock the project row (`PESSIMISTIC_WRITE`) before allocating or reindexing positions | 0020, 0023 |
| Dependency injection | Constructor injection; no `@Autowired` in `src/main` | 0013 |
| Schema | Flyway migrations V1–V7; Hibernate `validate`; never edit applied migrations | 0004 (historical), 0012 |
| Project/board model | Project entity; one implicit board; board is a projection; no board table | 0007 |
| Workflow states | Per-project `workflow_states` rows ordered by `position`; tasks reference `stateId`; default seven states; at least one state; in-use removal is 409; names unique per project case-insensitively | 0019 |
| Task scoping | Project-scoped task and state repository methods; cross-project access is 404 | 0007, 0019 |
| Priority | String-persisted enum; display only; default `MEDIUM`; no ordering/filtering | 0008 |
| Ticket metadata | `TaskType` enum default `TASK`; optional non-negative `storyPoints`; optional assignee/tester; immutable reporter | 0021 |
| User directory | Read-only `User` entity/repository/service and `GET /api/v1/users`; only `id` and `username` leave HTTP; no login/user CRUD | 0014, 0021 |
| Project deletion | Explicit cascade tasks → workflow states → project in one `@Transactional` method; FKs `RESTRICT` | 0009, 0019 |
| Delivery | Thymeleaf pages plus `/api/v1` JSON over one service layer | 0011 |
| Pages | `@Controller` + POST-redirect-GET + scoped advice; custom `kb-*` CSS and scrollable UI | 0011, 0012, 0023 |
| Board interaction | Viewport-pinned board scrolling, in-place workflow edit modal, HTML5 drag-and-drop over existing forms, within-column reorder via position subresource, accessible fallbacks | 0023 |
| REST contract | `@RestController`, `/api/v1`, status codes, `Location` | 0010, 0011 |
| Pre-release API evolution | Breaking changes evolve `/api/v1` in place before first release; strict `v2` rule afterward; `409 Conflict` documented | 0022 |
| Errors | page advice → error views; REST advice → `ProblemDetail` (`400`/`404`/`409`; framework `415` fall-through) | 0011, 0012, 0022 |
| Users schema | `users` table in V2; `projects.owner_id` in V3; read-only user entity/references added V7; no security wiring or owner scoping yet | 0014, 0015, 0021 |
| Current user | `CurrentUserProvider` port; config-backed local user until Spring Security; supplies owner and reporter | 0016, 0021 |
| Boundary enforcement | `scripts/verify-architecture.sh`; credentials never in controller/dto | 0012, 0021 |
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
| [0018](ADR-0018-api-url-versioning.md) | Version the JSON API in the URL | superseded pre-release by 0022 (strict rule returns after first release) |
| [0019](ADR-0019-per-project-workflow-states.md) | Per-project workflow states | accepted |
| [0020](ADR-0020-human-readable-ticket-keys.md) | Human-readable ticket keys and per-project numbering | accepted |
| [0021](ADR-0021-read-only-user-references.md) | Read-only user references for assignee, reporter, and tester | accepted |
| [0022](ADR-0022-pre-release-api-evolution.md) | Evolve `/api/v1` in place before the first release | accepted |
| [0023](ADR-0023-drag-and-drop-task-reordering.md) | Drag-and-drop and within-column task reordering | accepted |

Template: [template.md](template.md). New decisions: `/adr <title>`.

## Extended later

pagination, CORS, Spring Security and multi-user authorization (ownership is already recorded by
`projects.owner_id`), user management, changing/aliasing a project's ticket prefix, per-state categories or
WIP limits, cross-column insertion at an arbitrary index, multi-select drag, a SPA or mobile client over the
same API, multiple boards per project, priority filters, due dates, labels, comments, activity history,
notifications, archiving. A state-removal workflow that reassigns tasks instead of blocking in-use removal
also needs its own decision. Each needs an ADR and must not bend the dependency rule. The API is already
versioned in the URL (`/api/v1`, ADR-0018) and may evolve in place until the first release (ADR-0022).
