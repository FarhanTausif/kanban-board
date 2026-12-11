# Kanban Board — Plan

Single source of truth for scope, design, and progress. This document supersedes `kanban-plan.pdf` wherever
they conflict. Binding rules live in `AGENTS.md`; architecture detail in `docs/architecture/README.md`.

Last refined: 2026-12-08.

## Status

| Phase | State | Notes |
| --- | --- | --- |
| 0 — Environment | ✅ done | Java 25.0.5.1, Gradle 9.9.2, Boot 4.0.10, PostgreSQL 18.6, Flyway history created |
| 1 — Foundation & architecture | ✅ done | PR #1: build, datasource, layered packages, ADR-0012/0013/0014/0015/0016, ERD, V1–V3 schema, architecture guard, docs and skills aligned |
| 2 — Backend | ✅ done | `Project`/`Task` model, repositories + JPQL, `ProjectService`/`TaskService`, DTOs, exceptions, `CurrentUserProvider` + local user bootstrap, 37 model/repository/service tests |
| 3 — Web UI | ✅ done | Thymeleaf page controllers, form DTOs, templates + fragments, vendored Bootstrap 5.3.9, scoped page `@ControllerAdvice`, 24 MockMvc page tests |
| 4 — REST API | ✅ done | `ProjectController`/`TaskController`/`BoardController`, 4 request DTOs, scoped `RestExceptionHandler`, 24 MockMvc slice tests + 2 full-path tests; delivered before phase 3 |
| 5 — API contract | ⬜ not started | OpenAPI spec, example payloads, error catalog |
| 6 — Quality | ⬜ not started | Full test pyramid, ADRs, docs |

### Phase 0–1 — complete (environment, foundation, architecture; PR #1)

- [x] Rename the base package to `com.example.kanban`.
- [x] Initialize git and commit the project and harness.
- [x] Ignore `.env` and `.env.local`.
- [x] Create the OpenCode harness.
- [x] Keep the Thymeleaf starter and template configuration for the page controllers.
- [x] Create the layered package skeleton under `com.example.kanban`
  (`config`, `controller`, `dto`, `exception`, `model`, `repository`, `service`).
- [x] Add `V1__create_projects_and_tasks.sql` (see schema below).
- [x] Add `src/test/resources/application-test.yaml` targeting `kanban_test`.
- [x] Add the `testcontainers` tag split in `build.gradle`.
- [x] Add `.env.example`.
- [x] Replace the hexagonal packages with the layered skeleton; each layer keeps a `package-info.java`.
- [x] Record the architecture decision in `ADR-0012` (layered architecture) and `ADR-0013` (constructor
      injection only); mark the superseded ADRs.
- [x] Align `AGENTS.md`, `PLAN.md`, `docs/architecture/README.md`, `docs/development.md`,
      `docs/definition-of-done.md`, the skills, commands, and subagents.
- [x] Add the ERD design at `docs/architecture/ERD.md`.
- [x] Add `V2__create_users.sql` as Spring Security groundwork (ADR-0014).
- [x] Add `V3__add_project_owner.sql`: `projects.owner_id` references `users(id)` (ADR-0015).
- [x] Record `ADR-0016`: one configured local user until Spring Security.
- [x] Extend `scripts/verify-architecture.sh` to guard every layer, forbid `@Autowired` in `src/main`, and
      keep JPA/templates/schema rules mechanical.
- [x] Gate: `./scripts/verify-architecture.sh` and `./gradlew check` are green.

Local environment: `kanban_test` exists and is owned by `kanban_user`; V1, V2, and V3 are applied to both
databases. `contextLoads` runs under `@ActiveProfiles("test")`, so tests never touch `kanban_db`.

### Phase 2 — Backend

Absorbs the former Phase 3 (model), Phase 4 (repository), and Phase 5 (service) into one backend phase. It
contains no page templates or REST controllers; those are Phases 3 and 4.

- [x] `model.WorkflowState` and `model.Priority` enums.
- [x] `model.Project` (`ownerId` immutable) and `model.Task` JPA entities with explicit column mappings.
- [x] `AppConfig` with the `Clock` bean and the `CurrentUserProvider` bean; `LocalUserProperties`,
  `LocalCurrentUserProvider`, and `LocalUserBootstrap` (ADR-0016).
- [x] `ProjectRepository` and `TaskRepository` with JPQL ordering, scoped lookups, `nextPosition`,
  `countByProject`, and `deleteByProjectId`.
- [x] `ProjectService`, `TaskService`, request/response DTOs, and `ProjectNotFoundException` /
  `TaskNotFoundException`; owner resolution through `CurrentUserProvider`.
- [x] Model unit tests, persistence tests against `kanban_test` with a local-user fixture, and Mockito
  service tests.
- [x] Gate: `./scripts/verify-architecture.sh` and `./gradlew check` green.

### Phase 3 — Web UI

- [x] `ProjectPageController` (`/`, `/projects`, project create/edit/delete) and `BoardPageController` (board,
      task create/edit/move/delete); POST-redirect-GET, one service call per method.
- [x] `ProjectForm`, `TaskForm`, and `MoveTaskForm` records with `@Valid @ModelAttribute` + `BindingResult`;
      a failed submit re-renders the page with field errors, the entered values, and the modal open.
- [x] `projects.html` and `board.html` with the `header`, `project-card`, `project-modal`, `task-card`, and
      `task-modal` fragments, plus `error/400` and `error/404`.
- [x] Vendored Bootstrap 5.3.9 under `static/vendor/bootstrap/` with a `VERSION`/checksum manifest and its MIT
      licence; `static/css/app.css` for the four-column board and priority badges; `static/js/app.js` only for
      modal auto-open, edit-modal prefilling, and delete confirmation. No CDN.
- [x] `PageExceptionHandler` scoped with `assignableTypes` and ordered first, so page failures render HTML
      while the REST advice keeps `ProblemDetail`.
- [x] 24 `@WebMvcTest` page tests: renders, redirects, validation re-render with modal flags, 400/404 pages,
      HTML escaping, and locally served Bootstrap assets.
- [x] Architecture guard now also rejects CDN references in templates.
- [x] Gate: `./scripts/verify-architecture.sh` and `./gradlew check` green.

### Phase 4 — REST API (delivered before phase 3)

The services and DTOs from phase 2 are the whole contract, so the API needed no phase 3 work:

- [x] `ProjectController` (`/api/v1/projects`), `TaskController` (`/api/v1/projects/{projectId}/tasks`), and
  `BoardController` (`/api/v1/projects/{projectId}/board`); every method makes one service call.
- [x] `CreateProjectRequest`, `UpdateProjectRequest`, `CreateTaskRequest`, `UpdateTaskRequest`; existing
  `MoveTaskRequest` reused. Controllers map them to the service `ProjectRequest`/`TaskRequest`.
- [x] `RestExceptionHandler`, scoped with `assignableTypes` and ordered first: 404 for missing or
  cross-project resources, 400 with an `errors` array for validation, 400 for unreadable bodies. A 415 or a
  non-UUID path segment falls through to Spring Boot's own `ProblemDetail` handling.
- [x] `201` with `Location` and `{ "id": … }` on create, `204` on delete, `200` on reads and updates.
- [x] 24 `@WebMvcTest` slice tests with mocked services, plus 2 full-path tests over the real service layer,
  repositories, Flyway schema, and local-user fixture.
- [x] Fixed `TaskService.moveTask` to read `nextPosition` before changing the task's state; Hibernate's
  auto-flush made the moving task count itself and land at `max + 2`.
- [x] Gate: `./scripts/verify-architecture.sh` and `./gradlew check` green.

Phase 5 (API contract) is next and stays a separate change set.

## 1. Product scope

Two inbound surfaces over one service layer:

```
Pages (Thymeleaf, HTML)                     API (JSON)
GET /projects                               GET  /api/v1/projects
  └── GET /projects/{projectId}/board         └── GET /api/v1/projects/{projectId}/board
        BACKLOG | IN PROGRESS | REVIEW | DONE
          └── task: title, description, priority, position, updatedAt
```

- Single-user MVP. No authentication or authorization yet; the schema records project ownership
  (`projects.owner_id`) for the future security phase.
- One project owns exactly one board. A board is a projection of that project's tasks; there is no board table.
- Every project uses the same four workflow states.
- Tasks carry a priority, are created in `BACKLOG`, and move between states through an explicit state resource.
- The MVP ships a server-rendered Thymeleaf UI **and** a JSON REST API. Both call the same services.
- Drag-and-drop, per-board custom states, and priority filters are post-MVP.

## 2. Domain model (JPA entities)

### Project

| Attribute | Type | Rules |
|---|---|---|
| `id` | `UUID` | Assigned by Hibernate (`@GeneratedValue(strategy = GenerationType.UUID)`) |
| `ownerId` | `UUID` | Immutable; the user who owns the project; set on creation |
| `name` | `String` | Trimmed, non-empty, at most 120 chars; duplicates allowed |
| `description` | `String` | Optional |
| `createdAt` | `Instant` | Set on creation |
| `updatedAt` | `Instant` | Set on creation and on update |

### Task

| Attribute | Type | Rules |
|---|---|---|
| `id` | `UUID` | Assigned by Hibernate (`@GeneratedValue(strategy = GenerationType.UUID)`) |
| `projectId` | `UUID` | Immutable; the task belongs to exactly one project |
| `title` | `String` | Trimmed, non-empty, at most 150 chars |
| `description` | `String` | Optional |
| `state` | `WorkflowState` | Required |
| `priority` | `Priority` | Required, default `MEDIUM` |
| `position` | `int` | `>= 0`, unique ordering within a project + state |
| `createdAt` | `Instant` | Set on creation |
| `updatedAt` | `Instant` | Set on every mutation |

```java
public enum WorkflowState { BACKLOG, IN_PROGRESS, REVIEW, DONE }

public enum Priority { LOW, MEDIUM, HIGH, URGENT }
```

Invariants:

1. A project name is non-null, trimmed, and non-empty.
2. A task title is non-null, trimmed, and non-empty.
3. A task always has exactly one project and one state.
4. `priority` is never null; new tasks default to `MEDIUM`.
5. `position >= 0`.
6. Creating a task or moving it to another state appends it to the end of that state's column.
7. Moving to the current state is a no-op and does not change `updatedAt`.
8. `createdAt` and `updatedAt` are set by the entity: the constructor uses `Instant.now()` and `touch()`
   refreshes `updatedAt` on mutation (ADR-0017).
9. A task from another project is indistinguishable from a missing task: both produce a 404.
10. A project has exactly one owner; a user may own zero or many projects. Tasks inherit ownership through
    their project and have no owner of their own.

The `users` table (V2) and `projects.owner_id` (V3) exist in the schema, but no `User` entity or security
wiring does. Until Spring Security lands, the MVP still lists all projects; owner-scoped queries, cross-owner
404s, and owner assignment from the authenticated principal are security-phase work (ADR-0014, ADR-0015).
Never accept `owner_id` from a request DTO; the service resolves the owner through `CurrentUserProvider`
(ADR-0016).

## 3. Services

Twelve service methods. Each takes plain Java input (DTOs or primitives) and returns plain Java output
(DTOs or void). Page forms and API request records are mapped to these service DTOs by the controllers; the
service layer never sees Spring MVC, Jackson, or Thymeleaf types.

| Service method | Input | Result | Depends on |
| --- | --- | --- | --- |
| `ProjectService.createProject` | `ProjectRequest` | `CreatedResponse` | `ProjectRepository` |
| `ProjectService.getProject` | `projectId` | `ProjectResponse` | `ProjectRepository` |
| `ProjectService.updateProject` | `projectId`, `ProjectRequest` | `ProjectResponse` | `ProjectRepository` |
| `ProjectService.deleteProject` | `projectId` | void | `ProjectRepository`, `TaskRepository` |
| `ProjectService.listProjects` | — | `List<ProjectSummaryResponse>` | `ProjectRepository`, `TaskRepository` |
| `TaskService.createTask` | `projectId`, `TaskRequest` | `CreatedResponse` | `ProjectRepository`, `TaskRepository` |
| `TaskService.getTask` | `projectId`, `taskId` | `TaskResponse` | `TaskRepository` |
| `TaskService.listTasks` | `projectId` | `List<TaskResponse>` | `TaskRepository` |
| `TaskService.updateTask` | `projectId`, `taskId`, `TaskRequest` | `TaskResponse` | `TaskRepository` |
| `TaskService.deleteTask` | `projectId`, `taskId` | void | `TaskRepository` |
| `TaskService.moveTask` | `projectId`, `taskId`, `targetState` | `TaskResponse` | `TaskRepository` |
| `TaskService.getBoard` | `projectId` | `BoardResponse` | `ProjectRepository`, `TaskRepository` |

### Behaviors

- Services accept request DTOs and return response DTOs; entities never leave the service layer.
- `createProject` resolves the owner from a current-user source, never from the request body. Until Spring
  Security is wired, `CurrentUserProvider` returns the configured local user, seeded by `LocalUserBootstrap`
  outside the test profile (ADR-0016); the security phase replaces it with the authenticated principal.
- `createTask` verifies the project exists (else `ProjectNotFoundException`), then appends at
  `nextPosition(projectId, BACKLOG)`.
- `moveTask` verifies project + task, no-ops on the same state, otherwise sets the destination state and
  `nextPosition(projectId, targetState)`, then returns the updated response.
- `updateTask` changes title, description, and priority only. State and position move through `moveTask`.
- `updateProject`, `updateTask`, and `moveTask` return the updated response. The REST controller answers `200`
  with it; the page controller redirects and ignores it.
- `deleteProject` deletes the project's tasks first, then the project, in one `@Transactional` method. The
  project list exposes the task count; the UI confirms with it, and API clients use it as they see fit.
- `listProjects` loads projects ordered by name and joins task counts from `countByProject()`.
- `listTasks` returns the project's tasks ordered by `position`, without grouping.

## 4. Database schema (V1 + V2 + V3)

`V1__create_projects_and_tasks.sql` is the first migration; there is no V0. `V2__create_users.sql` adds the
`users` table as Spring Security groundwork (ADR-0014). `V3__add_project_owner.sql` links every project to its
owner (ADR-0015). Never edit an applied migration.

```sql
CREATE TABLE projects (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT chk_project_name_not_blank CHECK (btrim(name) <> '')
);

CREATE TABLE tasks (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    state VARCHAR(30) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    position INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_tasks_project
        FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE RESTRICT,
    CONSTRAINT chk_task_title_not_blank CHECK (btrim(title) <> ''),
    CONSTRAINT chk_task_state
        CHECK (state IN ('BACKLOG', 'IN_PROGRESS', 'REVIEW', 'DONE')),
    CONSTRAINT chk_task_priority
        CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    CONSTRAINT chk_task_position CHECK (position >= 0)
);

CREATE INDEX idx_tasks_project_state_position
    ON tasks (project_id, state, position);
```

### V2 — users (security groundwork)

`V2__create_users.sql` adds the table Spring Security will use later. `V3` then links each project to its
owner. No login flow exists. See ADR-0014 and ADR-0015.

```sql
CREATE TABLE users (
    id UUID PRIMARY KEY,
    username VARCHAR(120) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'USER',
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT chk_users_username_not_blank CHECK (btrim(username) <> ''),
    CONSTRAINT chk_users_password_hash_not_blank CHECK (btrim(password_hash) <> ''),
    CONSTRAINT chk_users_role CHECK (role IN ('USER', 'ADMIN'))
);
```

### V3 — project ownership

`V3__add_project_owner.sql` links every project to exactly one user. Tasks inherit ownership through their
project, so `tasks` gets no `owner_id`.

```sql
ALTER TABLE projects
    ADD COLUMN owner_id UUID NOT NULL,
    ADD CONSTRAINT fk_projects_owner
        FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE RESTRICT;

CREATE INDEX idx_projects_owner_id ON projects (owner_id);
```

Notes:

- `ON DELETE RESTRICT` is deliberate. Deletion is explicit in the service; direct SQL cannot silently wipe
  a board.
- No `UNIQUE (project_id, state, position)`: append-to-end plus future reordering allows gaps.
- `priority` and `state` are stored as enum names (`@Enumerated(EnumType.STRING)`); ordinals are forbidden.
- `Task` stores `projectId` as a `UUID` column, not a `@ManyToOne` association; the MVP does not need a JPA
  association and avoids lazy-loading leaks.
- `users` owns `projects` (1:N): `projects.owner_id` is `NOT NULL` and references `users(id)`. Tasks inherit
  ownership and have no `owner_id`. Ownership is recorded now; auth and owner-scoped queries are security-phase
  work (ADR-0015).
- No Spring Security dependency, `User` entity, or login flow yet; `password_hash` stores encoded passwords
  only. `role` is `USER` or `ADMIN` and `enabled` allows an account to be disabled without deleting it.
- The projects table is empty before the backend phase, so V3 adds `owner_id` as `NOT NULL` without a
  back-fill. `LocalUserBootstrap` seeds the configured local user before the first project is created
  (ADR-0016); the test profile disables the bootstrap and fixtures insert the same user.

## 5. Web UI (Thymeleaf)

Server-rendered HTML in `controller` (`@Controller` classes). Mutations use POST-redirect-GET because HTML
forms cannot send `PUT` or `DELETE`; the JSON API keeps the full verb set.

### Pages and templates

```
templates/
├── projects.html                  # all projects
├── board.html                     # one project board
├── fragments/
│   ├── header.html                # nav: All projects
│   ├── project-card.html          # name, description, count, updated, actions
│   ├── project-modal.html         # create/edit project
│   ├── task-card.html             # title, description, priority badge, actions
│   └── task-modal.html            # create/edit task
└── error/
    ├── 400.html
    └── 404.html
```

- `projects.html` iterates `ProjectSummaryResponse` items and shows an empty state when none exist.
- `board.html` renders four columns from `BoardResponse.columns`, a `Map` in enum order.
- `task-card.html` shows title, short description, priority badge, updated date, edit/move/delete controls.
- `task-modal.html` is shared by create and edit; opened by a model flag after validation failure.
- Do not sort in templates. Column order comes from the `Map` (enum order); card order comes from `position`.
- No business rules in templates. Escape user content with `th:text`; `th:utext` is forbidden.

### Page routes

| Method | Path | Service method | Result |
| --- | --- | --- | --- |
| GET | `/` | — | redirect to `/projects` |
| GET | `/projects` | `listProjects` | `projects` view |
| POST | `/projects` | `createProject` | redirect to `/projects` |
| POST | `/projects/{projectId}` | `updateProject` | redirect to `/projects` |
| POST | `/projects/{projectId}/delete` | `deleteProject` | redirect to `/projects` |
| GET | `/projects/{projectId}/board` | `getBoard` | `board` view |
| POST | `/projects/{projectId}/tasks` | `createTask` | redirect to the board |
| POST | `/projects/{projectId}/tasks/{taskId}` | `updateTask` | redirect to the board |
| POST | `/projects/{projectId}/tasks/{taskId}/state` | `moveTask` | redirect to the board |
| POST | `/projects/{projectId}/tasks/{taskId}/delete` | `deleteTask` | redirect to the board |

Every task route includes the project id. Never build a task-only URL.

### Form DTOs (`dto`)

```java
public record ProjectForm(@NotBlank @Size(max = 120) String name, String description) {}
public record TaskForm(@NotBlank @Size(max = 150) String title, String description,
                       @NotNull Priority priority) {}
public record MoveTaskForm(@NotNull WorkflowState state) {}
```

- `@Valid @ModelAttribute` plus `BindingResult`; on failure re-render the page with the modal open and the
  entered values preserved (`th:field`).
- `description` is optional. Unknown enum values cannot come from a rendered select; a hand-crafted value is a
  binding error: the create/edit task modals re-render with a priority field error, and the move form (which has
  no `BindingResult`) renders `error/400`.
- The controller maps forms to service calls; services return DTOs for the page model. The controller never
  sees or maps JPA entities.

### Page model contract

- `projects` view: `List<ProjectSummaryResponse>`, plus a create form and the project being edited.
- `board` view: `BoardResponse`, plus create/edit task forms and the selected task.
- Modal state flags: `openProjectModal`, `openTaskModal`.
- No JPA entities, no Spring types, no Thymeleaf types in page model attributes.

### Page error handling

`PageExceptionHandler` is a `@ControllerAdvice` scoped to the page controllers with `assignableTypes`:

- `ProjectNotFoundException` / `TaskNotFoundException` → `404` with the `error/404` view.
- Malformed or unreadable request input → `400` with the `error/400` view.
- Field validation is handled by `BindingResult`, not by the advice.

Scoping matters: `spring.mvc.problemdetails.enabled` is on for the API, so an unscoped `@RestControllerAdvice`
would answer a browser request with JSON. Because page and REST controllers share the `controller` package,
`basePackages` cannot distinguish them: scope each advice with `assignableTypes` instead.

- Page advice: `assignableTypes = {ProjectPageController.class, BoardPageController.class}`, ordered first
  (`@Order(Ordered.HIGHEST_PRECEDENCE)`) for the same reason as the REST advice: Boot's general
  `ProblemDetailsExceptionHandler` also maps binding and type-mismatch failures, and would otherwise answer a
  page route with `application/problem+json`.
- REST advice: `assignableTypes = {ProjectController.class, TaskController.class, BoardController.class}`.

### Static assets

- Vendor Bootstrap 5 under `src/main/resources/static/vendor/bootstrap/`; no CDN.
- `static/css/app.css` for board layout and priority badges.
- `static/js/app.js` only for opening/closing modals and delete confirmation. Mutations stay as form POSTs.
- Drag-and-drop is out of scope.

### Accessibility and UX

- Every input has a `<label for>`; icon-only buttons have `aria-label`.
- Columns are labelled headings; cards are keyboard reachable.
- Task updated date uses `<time datetime=...>`.
- Empty states for no projects, empty columns, and no tasks.
- Delete actions use POST + confirmation, never a GET link, and the project dialog states the task count.
- Priority is conveyed by text, not colour alone.

## 6. REST API

Base path `/api/v1`. Resources are plural nouns; state changes use a sub-resource, never a verb in the path.

| Method | Path | Service method | Success | Body |
| --- | --- | --- | --- | --- |
| GET | `/api/v1/projects` | `listProjects` | 200 | `ProjectSummaryResponse[]` |
| POST | `/api/v1/projects` | `createProject` | 201 + `Location` | `CreatedResponse` |
| GET | `/api/v1/projects/{projectId}` | `getProject` | 200 | `ProjectResponse` |
| PUT | `/api/v1/projects/{projectId}` | `updateProject` | 200 | `ProjectResponse` |
| DELETE | `/api/v1/projects/{projectId}` | `deleteProject` | 204 | — |
| GET | `/api/v1/projects/{projectId}/board` | `getBoard` | 200 | `BoardResponse` |
| GET | `/api/v1/projects/{projectId}/tasks` | `listTasks` | 200 | `TaskResponse[]` |
| POST | `/api/v1/projects/{projectId}/tasks` | `createTask` | 201 + `Location` | `CreatedResponse` |
| GET | `/api/v1/projects/{projectId}/tasks/{taskId}` | `getTask` | 200 | `TaskResponse` |
| PUT | `/api/v1/projects/{projectId}/tasks/{taskId}` | `updateTask` | 200 | `TaskResponse` |
| PUT | `/api/v1/projects/{projectId}/tasks/{taskId}/state` | `moveTask` | 200 | `TaskResponse` |
| DELETE | `/api/v1/projects/{projectId}/tasks/{taskId}` | `deleteTask` | 204 | — |

Conventions:

- JSON only. Requests and responses use `application/json`; errors use `application/problem+json`.
- `POST` returns `201 Created` with a `Location` header pointing at the new resource and a
  `{ "id": "<uuid>" }` body.
- `PUT` is idempotent and returns the updated representation with `200`.
- `DELETE` returns `204 No Content`; the resource is gone after the call.
- `GET` collections return `200` with an array; single resources return `200` with an object.
- Validation failures and malformed bodies return `400`; unknown project/task and cross-project task access
  return `404`; an unsupported media type returns `415`.
- Enums are serialized by name (`IN_PROGRESS`, `URGENT`). Timestamps are ISO-8601 UTC `Instant` values.
- Lists are ordered: projects by `LOWER(name), name`; tasks by `position`.
- The API is versioned in the URL: `/api/v1` is the current contract (ADR-0018). Page routes stay
  unversioned. Additive changes stay in `v1`; a breaking change adds `/api/v2` beside it.
- No pagination in the MVP.
- CORS is not configured until a browser client exists.

### Request DTOs (`dto`)

```java
public record CreateProjectRequest(@NotBlank @Size(max = 120) String name, String description) {}
public record UpdateProjectRequest(@NotBlank @Size(max = 120) String name, String description) {}
public record CreateTaskRequest(@NotBlank @Size(max = 150) String title, String description,
                                Priority priority) {}                    // null -> MEDIUM
public record UpdateTaskRequest(@NotBlank @Size(max = 150) String title, String description,
                                @NotNull Priority priority) {}
public record MoveTaskRequest(@NotNull WorkflowState state) {}
```

### Response DTOs (`dto`)

```java
public record CreatedResponse(UUID id) {}
public record ProjectSummaryResponse(UUID id, String name, String description,
                                     long taskCount, Instant updatedAt) {}
public record ProjectResponse(UUID id, String name, String description,
                              Instant createdAt, Instant updatedAt) {}
public record TaskResponse(UUID id, UUID projectId, String title, String description,
                           WorkflowState state, Priority priority, int position, Instant updatedAt) {}
public record BoardResponse(UUID projectId, String projectName,
                            Map<WorkflowState, List<TaskResponse>> columns) {}
```

Services map entities to these DTOs; controllers never import JPA entities, and services never import Jackson.

### Error format (RFC 9457)

`RestExceptionHandler`, a `@RestControllerAdvice(assignableTypes = {ProjectController.class, TaskController.class,
BoardController.class})`, returns `ProblemDetail`:

```json
{
  "type": "https://kanban.example/errors/not-found",
  "title": "Not Found",
  "status": 404,
  "detail": "Task 6f1c... was not found in project 2b9e...",
  "instance": "/api/v1/projects/2b9e.../tasks/6f1c..."
}
```

Validation errors add an `errors` array of `{ "field": "...", "message": "..." }` and use
`type: https://kanban.example/errors/validation`. Exception messages never include stack traces or SQL.

## 7. JPQL query inventory

All JPQL lives in `repository` Spring Data interfaces. Derived queries are fine for equality lookups;
explicit JPQL is used for ordering, aggregation, and max position.

```java
// ProjectRepository
@Query("SELECT p FROM Project p ORDER BY LOWER(p.name), p.name")
List<Project> findAllOrderedByName();

// TaskRepository
@Query("""
       SELECT t FROM Task t
       WHERE t.projectId = :projectId
       ORDER BY t.position ASC
       """)
List<Task> findAllForProject(@Param("projectId") UUID projectId);

@Query("""
       SELECT COALESCE(MAX(t.position), -1) + 1
       FROM Task t
       WHERE t.projectId = :projectId AND t.state = :state
       """)
int nextPosition(@Param("projectId") UUID projectId,
                 @Param("state") WorkflowState state);

@Query("""
       SELECT t.projectId AS projectId, COUNT(t) AS total
       FROM Task t
       GROUP BY t.projectId
       """)
List<ProjectTaskCount> countByProject();

@Modifying
@Transactional
@Query("DELETE FROM Task t WHERE t.projectId = :projectId")
void deleteByProjectId(@Param("projectId") UUID projectId);
```

`ProjectTaskCount` is a repository-local interface projection:

```java
interface ProjectTaskCount {
    UUID getProjectId();
    long getTotal();
}
```

Rules: JPQL only, native SQL only for PostgreSQL-specific behavior with a written reason; no queries in
service/controller; no `SELECT *`; no entity leakage outside `repository`/`model`.

## 8. Roadmap and gates

One phase per change set. A phase is done only when the deliverable and gate pass.

Delivery order: phase 4 (REST API) shipped before phase 3 (Web UI). The numbers stay and each phase remains its
own change set; neither gate depends on the other because both call the same service layer.

| Phase | Deliverable | Gate |
| --- | --- | --- |
| 1 — Foundation & architecture | Build, layered packages, ADR-0012–0016, ERD, V1–V3 schema, architecture guard, aligned docs/skills | `./scripts/verify-architecture.sh` + `./gradlew check` |
| 2 — Backend | `Project` (with `ownerId`), `Task`, enums, `ProjectRepository`, `TaskRepository`, JPQL, `ProjectService`, `TaskService`, DTOs, exceptions, local user | Model + repository + service tests; schema validation |
| 3 — Web UI | Page controllers, form DTOs, templates, fragments, scoped `@ControllerAdvice` | MockMvc render/redirect/validation/404-page tests |
| 4 — REST API | `@RestController` classes, request/response DTOs, scoped `@RestControllerAdvice` | MockMvc tests for status codes, JSON, `Location`, `ProblemDetail` |
| 5 — API contract | `docs/api/openapi.yaml` (documents `v1`), example payloads, error catalog | Spec validates and matches the implemented `/api/v1` routes |
| 6 — Quality | Complete test pyramid, ADRs, docs | `./gradlew check`, arch guard, DoD |

Use `/phase <n>`. Run `/verify` before claiming a gate passed.

## 9. Decisions

### Inherited from validation

| Topic | Decision |
| --- | --- |
| Base package | `com.example.kanban` |
| Layered packages | `config`, `controller`, `dto`, `exception`, `model`, `repository`, `service` |
| Integration tests | Local `kanban_test` by default; Testcontainers tagged and excluded |
| Transactions | `@Transactional` on service mutations and multi-read queries; single repository reads rely on Spring Data's read-only repository transaction |
| DI style | Constructor injection; no `@Autowired` on fields or constructors |
| Optimistic locking | Deferred; documented, not half-implemented |
| IDs | Hibernate-generated UUIDs via `@GeneratedValue(strategy = GenerationType.UUID)`; services never generate ids |
| Timestamps | Entity-owned: constructors use `Instant.now()`, `touch()` refreshes `updatedAt`; `Clock` only for non-entity time such as the bootstrap |
| Board ordering | Enum-order columns; cards by `position` |
| Boundary enforcement | `scripts/verify-architecture.sh` |
| Reordering | Append-to-end only in MVP |

### Multi-project, UI, and REST refinement

| Topic | Decision |
| --- | --- |
| Projects per app | Many; each has exactly one implicit board |
| Board storage | No board table; projection over project tasks |
| Workflow states | Global enum shared by all projects |
| Task project reference | Immutable `projectId` stored as a UUID column; no JPA association |
| Scoping | All task service methods and routes are project-scoped; cross-project access is 404 |
| Positions | Per `(projectId, state)`; append-to-end; gaps allowed |
| Priority | `LOW/MEDIUM/HIGH/URGENT`, default `MEDIUM`, string + check constraint, no ordering/filtering |
| Project fields | Name + optional description + timestamps; duplicate names allowed |
| Project ordering | `LOWER(name), name` |
| Project deletion | Explicit cascade: delete tasks then project in one `@Transactional` method; FK `RESTRICT`; the list exposes the count |
| Project list counts | One grouped JPQL count query, not N+1 |
| Controllers | Two styles in `controller`: `@Controller` (Thymeleaf pages) and `@RestController` (`/api/v1` JSON); both call services |
| DTO boundary | Services accept request DTOs and return response DTOs; entities never leave the service layer |
| Web routing | POST-redirect-GET; page mutations are POST because HTML forms cannot send `PUT`/`DELETE` |
| API style | Resource-oriented `/api/v1` paths, standard verbs, `Location` on create, RFC 9457 errors |
| Error handling | Two `assignableTypes`-scoped advices: page views for page controllers, `ProblemDetail` for REST controllers |
| API versioning | URL versioning adopted: `/api/v1` is the current contract; additive changes stay in `v1`, breaking changes add `/api/v2`; pages stay unversioned (ADR-0018) |
| Users table | `users` exists in V2; no security dependency, login, or user CRUD yet (ADR-0014) |
| Project ownership | `projects.owner_id` references `users`; one owner per project, zero-to-many projects per user; tasks inherit ownership; owner-scoped queries and cross-owner 404 are security-phase work (ADR-0015) |
| Local user | Fixed configured UUID behind `CurrentUserProvider`; dev bootstrap seeds it outside tests; no production seed migration or `User` entity (ADR-0016) |

### Deltas from `kanban-plan.pdf`

- Multiple boards: future extension in the PDF, now MVP (one board per project).
- Task priority: future extension in the PDF, now MVP.
- Interface: the server-rendered UI is kept, and a JSON REST API is added beside it under `/api/v1`.
- Routes: the single `/board` becomes page routes plus `/api/v1/projects` and `/api/v1/projects/{id}/board`.
- Schema: `tasks` alone becomes `projects` + `tasks` with `project_id` and `priority`.
- Service methods: seven task service methods plus five project service methods; 12 total.
- Architecture: Clean Architecture/Ports & Adapters replaced by Spring Boot Layered Architecture (ADR-0012),
  with constructor injection only (ADR-0013).
- DTO boundary: services return DTOs; controllers never see JPA entities.
- Tests: add project isolation, cascade-deletion, page rendering, and REST status/error coverage.

## 10. Testing summary

1. **Model** — entity field mapping, enum string persistence, constraint validation.
2. **Service** — every service method with mocked repositories; cross-project lookup returns not found;
   cascade order; count aggregation; same-state no-op; updated responses returned by update/move.
3. **Persistence** — the three tables, both FKs, checks, unique username, ownership, enum strings,
   per-project positions, JPQL ordering/counts.
4. **Web** — view names, model attributes, redirects, rendered fragments, validation re-render, 404 page,
   `th:text` escaping.
5. **REST** — status codes, `Location`, JSON bodies, enum names, validation 400, missing/cross-project 404,
   `ProblemDetail` media type.

Full conventions: `.opencode/skills/testing/SKILL.md`.

## 11. Definition of done (MVP)

- App starts on Java 25 and connects to PostgreSQL.
- Flyway creates `users`, `projects`, and `tasks`, with `projects.owner_id` referencing `users`; Hibernate
  validates.
- Every project has exactly one owner; a user may own zero or many projects, and tasks inherit ownership.
  Verify: `flyway_schema_history` has V3; an insert without `owner_id` or with an unknown owner is rejected.
- Project creation resolves its owner from `CurrentUserProvider`, not from a request body. In the MVP that is
  the configured local user seeded by `LocalUserBootstrap` (ADR-0016).
- `GET /projects` renders every project with its task count and last update.
- `GET /projects/{id}/board` renders that project's four columns.
- Every project's board is independent; a task never appears on another project's board.
- Projects can be created, edited, and deleted from the UI; deleting removes their tasks in one transaction.
- Tasks can be created, edited, moved between all four states, and deleted from the board.
- Tasks have a priority that is required, defaulted to `MEDIUM`, editable, and shown as a badge.
- Positions are isolated per project and state.
- Cross-project task access returns 404 on both surfaces.
- `GET /api/v1/projects` lists every project; `GET /api/v1/projects/{id}/board` returns the board as JSON.
- The REST API supports all 12 service methods with `201` + `Location`, `204`, and RFC 9457 `ProblemDetail`.
- Service tests run with mocked repositories (no Spring context needed for pure logic).
- Services return DTOs; controllers never import or return JPA entities.
- No `@Autowired` in `src/main`; constructor injection is used everywhere.
- Persistence, web, and REST integration tests pass.
- `docs/architecture/README.md`, `docs/architecture/ERD.md`, and the ADRs match the code.
- `./gradlew check` and `./scripts/verify-architecture.sh` are green.

Detailed checklist: `docs/definition-of-done.md`.

## 12. Out of scope

Authentication/authorization enforcement, user management, and owner-scoped queries/cross-owner 404 behavior
(the `users` table and `projects.owner_id` are groundwork), multiple boards per project, per-board workflow
states, drag-and-drop, priority ordering/filtering, due dates, labels, comments, activity history,
notifications, pagination, CORS, project name uniqueness, archiving, soft delete. API versioning is no longer
out of scope: the `/api/v1` prefix is adopted (ADR-0018). Design so the remaining items can be added.

## 13. Working agreement

1. Read this plan; pick one phase; read the layer skill.
2. Write tests with the code, never later.
3. Run the gate; do not start the next phase in the same change set.
4. Update the status table only after the gate passes.
5. If code and plan disagree, stop and record the decision in an ADR.
6. Keep this file, `AGENTS.md`, and the skills consistent; stale instructions are bugs.
7. Keep commits focused and small: the smallest commits that each build on their own, no mixed concerns, no
   oversized single commit. A pull request may hold several commits.
