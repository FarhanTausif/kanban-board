# Kanban Board — Plan

Single source of truth for scope, design, and progress. This document supersedes `kanban-plan.pdf` wherever
they conflict. Binding rules live in `AGENTS.md`; architecture detail in `docs/architecture/README.md`.

Last refined: 2026-12-17.

## Status

| Phase | State | Notes |
| --- | --- | --- |
| 0 — Environment | ✅ done | Java 25.0.5.1, Gradle 9.9.2, Boot 4.0.10, PostgreSQL 18.6, Flyway history created |
| 1 — Foundation & architecture | ✅ done | PR #1: build, datasource, layered packages, ADR-0012/0013/0014/0015/0016, ERD, V1–V3 schema, architecture guard, docs and skills aligned |
| 2 — Backend | ✅ done | `Project`/`Task` model, repositories + JPQL, `ProjectService`/`TaskService`, DTOs, exceptions, `CurrentUserProvider` + local user bootstrap, model/repository/service tests; extended by ADR-0019/0020/0021 for workflow states, ticket keys, and ticket metadata |
| 3 — Web UI | ✅ done | Thymeleaf page controllers, form DTOs, templates + fragments, project workflow state builder, dynamic board columns, metadata task modals, vendored Bootstrap 5.3.9, scoped page advice, MockMvc page tests; extended by the UX follow-up: custom `kb-*` CSS, scrollable modals, viewport-pinned board scroll, in-place workflow editing on the board, drag-and-drop and within-column reordering (ADR-0023) |
| 4 — REST API | ✅ done | `/api/v1` JSON controllers including `GET /api/v1/users` and `PUT .../tasks/{taskId}/position`, request/response DTOs, scoped `RestExceptionHandler` with 409 conflicts, MockMvc slice tests + full-path tests; delivered before phase 3 |
| 5 — API contract | ⬜ not started | OpenAPI spec (`docs/api/openapi.yaml`), example payloads, error catalog for the post-issue-#5 `v1` contract |
| 6 — Quality | ⬜ not started | Complete test pyramid, ADRs, docs |

### Enhancement branch — issue #5 (complete)

Branch `enhancement/5-project-task-enhancement` implements the project/task enhancements in focused slices:

- [x] Per-project workflow states (ADR-0019): `workflow_states` table, default seven states, CRUD via project
      create/update, state-id task references, ordered board columns, `V5`–`V6`.
- [x] Human-readable ticket keys (ADR-0020): immutable unique `project_prefix`, locked `ticket_counter`,
      project-local `ticket_number`, derived `PREFIX-N` keys, `V4`.
- [x] Read-only user references (ADR-0021): `User` entity, read-only `UserRepository`/`UserService`,
      `GET /api/v1/users`, ticket assignee/reporter/tester columns, `V7`.
- [x] Ticket metadata: `TaskType` (default `TASK`), optional non-negative `storyPoints`, optional existing
      assignee/tester, immutable reporter resolved from `CurrentUserProvider`.
- [x] Web UI for workflow state builder, task move by `stateId`, ticket keys, metadata, and user pickers.
- [x] API and tests aligned with the evolving pre-release `v1` contract (ADR-0022).
- [x] Documentation aligned: architecture, ERD, plan, agent guide, development/DoD guides, and skills.

Phase 5 (API contract) is next and stays a separate change set. The OpenAPI document must describe the
post-issue-#5 `v1` shapes, including workflow states, ticket keys, ticket metadata, user directory, the
`409 Conflict` catalog entry, and the additive `PUT .../tasks/{taskId}/position` endpoint.

### UX/UI follow-up — complete

- [x] Project create/edit modals scroll within the viewport so every workflow state remains reachable; the
      header and footer stay fixed and validation errors preserve entered values. The project prefix stays
      read-only and immutable.
- [x] The board exposes **Edit workflow** in place, reusing the shared project edit modal with
      `POST /projects/{projectId}/board/edit` delegating to `ProjectService.updateProject`.
- [x] The board uses a viewport-fitted layout (`100dvh`) whose horizontal scrollbar stays at the bottom of the
      screen while columns scroll vertically.
- [x] Custom project-owned `kb-*` CSS (warm neutral canvas, ink text, teal primary, terracotta accent) replaces
      generic Bootstrap button/component visuals; vendored Bootstrap supplies modal behaviour only.
- [x] Cross-column drag-and-drop appends through the existing move form; same-column drag reorders through the
      additive position endpoint with accessible select + Move and Move up/down fallbacks (ADR-0023).
- [x] Gate: `./scripts/verify-architecture.sh` and `./gradlew check` green.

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

Local environment: `kanban_test` exists and is owned by `kanban_user`; Flyway migrates both databases through
`V1`–`V7`. `contextLoads` runs under `@ActiveProfiles("test")`, so tests never touch `kanban_db`.

### Phase 2 — Backend

Absorbs the former Phase 3 (model), Phase 4 (repository), and Phase 5 (service) into one backend phase. It
contains no page templates or REST controllers; those are Phases 3 and 4. Issue #5 adds the workflow-state,
ticket-key, and user-reference/ticket-metadata evolution described above.

- [x] `model.Project`, `model.Task`, `model.User`, and `model.WorkflowState` JPA entities with explicit column
      mappings; enums `Priority`, `TaskType`, `UserRole`.
- [x] `AppConfig` with the `Clock` bean and the `CurrentUserProvider` bean; `LocalUserProperties`,
      `LocalCurrentUserProvider`, and `LocalUserBootstrap` (ADR-0016).
- [x] Repositories: `ProjectRepository`, `TaskRepository`, `WorkflowStateRepository`, and read-only
      `UserRepository`, with project-scoped lookups, ordered JPQL, `nextPosition`, `countByProject`,
      `deleteByProjectId`, pessimistic project locking, and read-only user queries.
- [x] `ProjectService`, `TaskService`, `UserService`, request/response DTOs, and the six application exceptions;
      owner and reporter resolution through `CurrentUserProvider`.
- [x] Model unit tests, persistence tests against `kanban_test` with a local-user fixture, Mockito service
      tests, and ticket-number concurrency coverage.
- [x] Gate: `./scripts/verify-architecture.sh` and `./gradlew check` green.

### Phase 3 — Web UI

- [x] `ProjectPageController` (`/`, `/projects`, project create/edit/delete with `?edit={id}`) and
      `BoardPageController` (board, task create/edit/move/reorder/delete, in-place project edit); POST-redirect-GET;
      controllers delegate to services and the board page loads the read-only user directory for assignee/tester
      pickers.
- [x] `ProjectForm`, `ProjectEditForm`, `TaskForm`, `MoveTaskForm`, and `ReorderTaskForm` records with
      `@Valid @ModelAttribute` + `BindingResult`; a failed submit re-renders the page with field errors, the
      entered values, and the modal open. Project create maps duplicate-prefix failures and project update maps
      invalid state lists and in-use-state removal to field errors.
- [x] `projects.html` and `board.html` with the `header`, `project-card`, `project-modal`, `workflow-state-builder`,
      `task-card`, and `task-modal` fragments, plus `error/400` and `error/404`.
- [x] Project workflow state builder (add/reorder/remove state rows with preset datalist) and dynamic board
      columns from `BoardResponse.columns`; task cards show ticket key, type, priority, title, description
      preview, assignee, story points, and updated date; task modals capture type, story points, assignee, tester
      and prefill edit fields through `app.js`.
- [x] Vendored Bootstrap 5.3.9 under `static/vendor/bootstrap/` with a `VERSION`/checksum manifest and its MIT
      licence; `static/css/app.css` owns the custom visual system, scrollable modals, board viewport, badges,
      state builder, and drag-and-drop states; `static/js/app.js` handles modal auto-open, edit-modal prefilling,
      delete confirmation, the project state builder, and drag-and-drop form submission. No CDN.
- [x] `PageExceptionHandler` scoped with `assignableTypes` and ordered first, so page failures render HTML
      while the REST advice keeps `ProblemDetail`.
- [x] MockMvc page tests: renders, redirects, validation re-render with modal flags, state-builder fields,
      metadata fields, 400/404 pages, HTML escaping, and locally served Bootstrap assets.
- [x] Architecture guard now also rejects CDN references in templates and credential access in controllers/DTOs.
- [x] Gate: `./scripts/verify-architecture.sh` and `./gradlew check` green.

### Phase 4 — REST API (delivered before phase 3)

The services and DTOs from phase 2 are the whole contract, so the API needed no phase 3 work:

- [x] `ProjectController` (`/api/v1/projects`), `TaskController` (`/api/v1/projects/{projectId}/tasks`),
      `BoardController` (`/api/v1/projects/{projectId}/board`), and `UserController` (`/api/v1/users`); every
      method delegates to one service call.
- [x] Request DTOs: `CreateProjectRequest`, `UpdateProjectRequest` (with `WorkflowStateInput`),
      `CreateTaskRequest`, `UpdateTaskRequest`, `MoveTaskRequest`, `ReorderTaskRequest`; controllers map them to
      the service `ProjectRequest`/`TaskRequest`/`MoveTaskRequest`/`ReorderTaskRequest`.
- [x] Response DTOs: `CreatedResponse`, `ProjectSummaryResponse`, `ProjectResponse`,
      `WorkflowStateResponse`, `TaskResponse`, `BoardResponse`, `BoardColumnResponse`, `UserSummaryResponse`.
- [x] `RestExceptionHandler`, scoped with `assignableTypes` (including `UserController`) and ordered first:
      404 for missing project/task/state or cross-project ids, 409 for duplicate project prefix or in-use state
      removal, 400 with an `errors` array for body validation, 400 for illegal service input, and 400 for
      unreadable bodies. A 415 or a non-UUID path segment falls through to Spring Boot's own `ProblemDetail`
      handling.
- [x] `201` with `Location` and `{ "id": … }` on create, `204` on delete, `200` on reads and updates.
- [x] MockMvc slice tests with mocked services plus full-path tests over the real service layer, repositories,
      Flyway schema, and local-user fixture.
- [x] Fixed `TaskService.moveTask` to read `nextPosition` before changing the task's state; Hibernate's
      auto-flush made the moving task count itself and land at `max + 2`.
- [x] Pre-release API evolution recorded in ADR-0022: `/api/v1` changes in place until first release, with
      `409 Conflict` added to the error catalog.
- [x] Gate: `./scripts/verify-architecture.sh` and `./gradlew check` green.

## 1. Product scope

Two inbound surfaces over one service layer:

```
Pages (Thymeleaf, HTML)                     API (JSON)
GET /projects                               GET  /api/v1/projects
  └── GET /projects/{projectId}/board         ├── GET /api/v1/projects/{projectId}/board
        ordered workflow columns              └── GET /api/v1/users
          └── task card: ticketKey, type, priority, title, description,
              assignee, story points, position, updatedAt
```

- Single-user MVP. No authentication or authorization yet; the schema records project ownership
  (`projects.owner_id`) for the future security phase, and a read-only user directory backs ticket references.
- One project owns exactly one board. A board is a projection of that project's tasks grouped by its ordered
  `workflow_states` rows; there is no board table or entity.
- Every project has at least one workflow state. New projects start with the seven predefined states
  (`Backlog`, `To Do`, `In Progress`, `Review`, `Verification`, `Blocked`, `Done`) unless the create request
  supplies its own ordered list; states can be added, renamed, reordered, and removed when empty on project
  update.
- Tasks have a human-readable ticket key derived from the project prefix and a project-local sequential number,
  a required type and priority, optional story points, and optional assignee/tester references; the reporter is
  resolved from the current user.
- New tasks append to the end of the project's first workflow column and move between columns through an
  explicit state sub-resource carrying a state id; moving across columns appends to the destination. Tasks can
  also be reordered within their column via drag-and-drop, Move up/down buttons, or the position sub-resource.
- The board exposes **Edit workflow** in place, reusing the project edit modal and update validation, without
  leaving the board; project prefixes remain immutable.
- The MVP ships a server-rendered Thymeleaf UI **and** a JSON REST API. Both call the same services. The UI
  uses a project-owned `kb-*` visual system; the board is viewport-pinned with horizontal scrolling and the
  project modals scroll internally.
- Priority filtering, user management/login, and changing a project prefix after creation are post-MVP.

## 2. Domain model (JPA entities)

### Project

| Attribute | Type | Rules |
|---|---|---|
| `id` | `UUID` | Assigned by Hibernate (`@GeneratedValue(strategy = GenerationType.UUID)`) |
| `ownerId` | `UUID` | Immutable; the user who owns the project; set from `CurrentUserProvider` on creation |
| `projectPrefix` | `String` | Required on create; normalized uppercase; 2–10 letters/digits matching `^[A-Z][A-Z0-9]{1,9}$`; unique across projects; immutable after creation |
| `ticketCounter` | `long` | Last allocated project-local ticket number; starts at 0 and increments under the project row lock |
| `name` | `String` | Trimmed, non-empty, at most 120 chars; duplicates allowed |
| `description` | `String` | Optional |
| `createdAt` | `Instant` | Set on creation |
| `updatedAt` | `Instant` | Set on creation and on update |

### WorkflowState

`WorkflowState` is a per-project JPA entity, not a Java enum. Each row is one ordered board column.

| Attribute | Type | Rules |
|---|---|---|
| `id` | `UUID` | Assigned by Hibernate (`@GeneratedValue(strategy = GenerationType.UUID)`) |
| `projectId` | `UUID` | Immutable; the state belongs to exactly one project |
| `name` | `String` | Trimmed, non-empty, at most 80 chars; unique per project case-insensitively |
| `position` | `int` | `>= 0`; normalized to `0..n-1` by the service in list order |
| `createdAt` | `Instant` | Set on creation |
| `updatedAt` | `Instant` | Set on creation and when changed |

### Task

| Attribute | Type | Rules |
|---|---|---|
| `id` | `UUID` | Assigned by Hibernate (`@GeneratedValue(strategy = GenerationType.UUID)`) |
| `projectId` | `UUID` | Immutable; the task belongs to exactly one project |
| `ticketNumber` | `long` | Immutable; `> 0`; unique within the project; allocated from the project counter |
| `title` | `String` | Trimmed, non-empty, at most 150 chars |
| `description` | `String` | Optional |
| `type` | `TaskType` | Required, default `TASK` on create; null on update leaves it unchanged |
| `storyPoints` | `Integer` | Optional; zero or more when present; null on update clears it |
| `stateId` | `UUID` | Required; references a `workflow_states` row belonging to the task's project |
| `priority` | `Priority` | Required, default `MEDIUM` on create; null on update leaves it unchanged |
| `position` | `int` | `>= 0`, ordering within a project + state column; append-to-end on create/move; reorder normalizes the column to `0..n-1` |
| `assigneeId` | `UUID` | Optional; must reference an existing `users` row; null on update clears it |
| `reporterId` | `UUID` | Required; immutable; resolved from `CurrentUserProvider` on create |
| `testerId` | `UUID` | Optional; must reference an existing `users` row; null on update clears it |
| `createdAt` | `Instant` | Set on creation |
| `updatedAt` | `Instant` | Set on every mutation |

### User (read-only)

`User` maps the `users` table for the read-only directory and ticket references (ADR-0021). Password hash is
mapped for Hibernate validation only and has no accessor; no service exposes user creation or mutation.

| Attribute | Type | Rules |
|---|---|---|
| `id` | `UUID` | Hibernate-generated UUID; configured local user id in development |
| `username` | `String` | Unique, non-empty, at most 120 chars; directory display name |
| `passwordHash` | `String` | Encoded hash only, mapped for validation with no accessor; never leaves persistence |
| `role` | `UserRole` | `USER` or `ADMIN`; account classification only, not a ticket role |
| `enabled` | `boolean` | Account enabled flag for future security |
| `createdAt` / `updatedAt` | `Instant` | Entity-owned timestamps |

### Enums

```java
public enum Priority { LOW, MEDIUM, HIGH, URGENT }

public enum TaskType { EPIC, STORY, TASK, BUG, ENHANCEMENT, SUB_TASK }

public enum UserRole { USER, ADMIN }
```

`WorkflowState` is an entity/table, not an enum. `Priority`, `TaskType`, and `UserRole` are stored by enum name
(`EnumType.STRING` / DB check), never ordinals. `Priority` never participates in ordering or filtering.

Invariants:

1. A project name is non-null, trimmed, non-empty, at most `Project.MAX_NAME_LENGTH` (120) characters; duplicate
   project names are allowed.
2. A project prefix is required on create, normalized uppercase, matches `^[A-Z][A-Z0-9]{1,9}$`, is unique
   across projects, and cannot be changed by update.
3. A project always has at least one workflow state. Default create states are `Backlog`, `To Do`, `In Progress`,
   `Review`, `Verification`, `Blocked`, `Done` in order. State names are trimmed, non-empty, at most
   `WorkflowState.MAX_NAME_LENGTH` (80) chars, and unique per project case-insensitively. Positions are
   normalized to `0..n-1`.
4. An existing workflow state omitted from a project update is removed only when no task references it; an
   in-use state produces a conflict (409 on the API, a field error on the page).
5. A task title is non-null, trimmed, non-empty, at most `Task.MAX_TITLE_LENGTH` (150) chars.
6. A task always has exactly one project and one state belonging to that project. A task or state id from
   another project is indistinguishable from a missing one: 404.
7. `priority` is never null; new tasks default to `MEDIUM`. `type` is never null; new tasks default to `TASK`.
8. `position >= 0`. Creating a task or moving it to another state appends it to the end of that state's column.
   Moving to the current state is a no-op and does not change `updatedAt`. Reordering within the current
   column takes the zero-based final index after removing the task from its column, normalizes the column to
   `0..n-1`, and touches only the moved task and tasks whose position changed; an out-of-range index is `400`.
9. Ticket numbers start at 1 per project, are unique within the project, and are immutable. The display key is
   derived as `projectPrefix + "-" + ticketNumber`; the project row is locked during allocation so concurrent
   creates cannot share a number.
10. `storyPoints` is optional and `>= 0`. `assigneeId` and `testerId` are optional existing user ids; null
    clears them on update. A missing user id is a validation failure (400).
11. `reporterId` is required, resolved from `CurrentUserProvider` at creation, and never accepted from a
    request DTO or changed afterwards.
12. `createdAt` and `updatedAt` are set by the entity: constructors use `Instant.now()` and `touch()` refreshes
    `updatedAt` on mutation (ADR-0017). `Project.nextTicketNumber()` increments the counter.
13. A project has exactly one owner; a user may own zero or many projects. Tasks inherit ownership through
    their project and have no `owner_id`.
14. Length limits live as constants on the entities (`Project.MAX_NAME_LENGTH`, `WorkflowState.MAX_NAME_LENGTH`,
    `Task.MAX_TITLE_LENGTH`); `TextValidation.requireMaxLength` enforces them in the service layer as the last
    boundary, independent of DTO annotations.

The `users` table (V2), `projects.owner_id` (V3), and read-only `User` mapping/references (V7) exist, but no
Spring Security dependency, login flow, or user-management service does. Owner-scoped queries, cross-owner
404s, and owner assignment from an authenticated principal are security-phase work (ADR-0014, ADR-0015). Never
accept `owner_id` from a request DTO; the service resolves the owner through `CurrentUserProvider` (ADR-0016).
Similarly, never accept `reporterId` from a request DTO (ADR-0021).

## 3. Services

Fourteen service methods across three services. Each takes plain Java input (DTOs or primitives) and returns
plain Java output (DTOs or void). Page forms and API request records are mapped to these service DTOs by the
controllers; the service layer never sees Spring MVC, Jackson, or Thymeleaf types.

| Service method | Input | Result | Depends on |
|---|---|---|---|
| `ProjectService.createProject` | `ProjectRequest` | `CreatedResponse` | `ProjectRepository`, `WorkflowStateRepository`, `CurrentUserProvider` |
| `ProjectService.getProject` | `projectId` | `ProjectResponse` | `ProjectRepository`, `WorkflowStateRepository` |
| `ProjectService.updateProject` | `projectId`, `ProjectRequest` | `ProjectResponse` | `ProjectRepository`, `TaskRepository`, `WorkflowStateRepository` |
| `ProjectService.deleteProject` | `projectId` | void | `ProjectRepository`, `TaskRepository`, `WorkflowStateRepository` |
| `ProjectService.listProjects` | — | `List<ProjectSummaryResponse>` | `ProjectRepository`, `TaskRepository` |
| `TaskService.createTask` | `projectId`, `TaskRequest` | `CreatedResponse` | `ProjectRepository`, `TaskRepository`, `WorkflowStateRepository`, `UserRepository`, `CurrentUserProvider` |
| `TaskService.getTask` | `projectId`, `taskId` | `TaskResponse` | `TaskRepository`, `ProjectRepository`, `WorkflowStateRepository` |
| `TaskService.listTasks` | `projectId` | `List<TaskResponse>` | `TaskRepository`, `ProjectRepository`, `WorkflowStateRepository` |
| `TaskService.updateTask` | `projectId`, `taskId`, `TaskRequest` | `TaskResponse` | `TaskRepository`, `ProjectRepository`, `WorkflowStateRepository`, `UserRepository` |
| `TaskService.deleteTask` | `projectId`, `taskId` | void | `TaskRepository` |
| `TaskService.moveTask` | `projectId`, `taskId`, `MoveTaskRequest` | `TaskResponse` | `TaskRepository`, `ProjectRepository`, `WorkflowStateRepository` |
| `TaskService.reorderTask` | `projectId`, `taskId`, `ReorderTaskRequest` | `TaskResponse` | `TaskRepository`, `ProjectRepository`, `WorkflowStateRepository` |
| `TaskService.getBoard` | `projectId` | `BoardResponse` | `ProjectRepository`, `WorkflowStateRepository`, `TaskRepository` |
| `UserService.listUsers` | — | `List<UserSummaryResponse>` | `UserRepository` |

### Behaviors

- Services accept request DTOs and return response DTOs; entities never leave the service layer.
  `ProjectService` owns project transactions; its package-private `WorkflowStateReconciler` handles workflow-state
  create-name validation and update plan/apply within the caller's transaction.
- `createProject` validates and normalizes the prefix and name (including the `MAX_NAME_LENGTH` limit),
  rejects a duplicate prefix with `ProjectPrefixAlreadyUsedException`, resolves the owner from
  `CurrentUserProvider`, saves the project, then
  creates either the requested ordered workflow states or the seven defaults from `WorkflowStateDefaults.NAMES`
  (the same public constant seeds the create-project page form, so defaults cannot drift). The pre-check is a
  fast path: if
  a concurrent create still violates `uq_projects_project_prefix` on `saveAndFlush`, that violation is
  translated to `ProjectPrefixAlreadyUsedException` (409); unrelated integrity failures stay server errors.
  Create requests carry state names only; non-null state ids, duplicate names, blank names, null entries, or an
  empty list are `InvalidRequestException` (400).
- `updateProject` loads the project, validates the name (including the `MAX_NAME_LENGTH` limit), ignores any
  prefix (immutable), and applies `project.touch()`/save. If `workflowStates` is null, existing states are
  untouched. Otherwise a package-private `WorkflowStateReconciler` plans the whole ordered list first: entries
  with an id must exist in this project (rename/reorder), entries without an id add states, omitted existing
  states are removed only when task-free. Removing an in-use state throws `WorkflowStateInUseException` (409).
  Positions are normalized to `0..n-1`; renames use temporary names before flushing so swaps/reuse cannot trip
  the case-insensitive unique index mid-flush. `ProjectService` stays the orchestrator and transaction owner;
  the reconciler holds the state validation/plan/apply logic and is unit-tested on its own.
- `deleteProject` verifies project existence, deletes the project's tasks, then its workflow states, then the
  project, all in one `@Transactional` method. The project list exposes the task count; the UI confirms with
  it, and API clients use it as they see fit.
- `listProjects` loads projects ordered by name and joins task counts from `countByProject()`.
- `createTask` locks the project row (`findByIdForUpdate`, pessimistic write), resolves the first workflow
  state by position, validates title/story points/user references, applies defaults (`MEDIUM`, `TASK`), resolves
  the reporter from `CurrentUserProvider`, computes `nextPosition(projectId, initialState.id)`, increments the
  project ticket counter (`nextTicketNumber()`), and saves the task. The same project row lock also serializes
  move and reorder position reads (ADR-0023). Missing project → 404; no states for the project is an
  `IllegalStateException` (data invariant violation).
- `getTask`/`updateTask`/`deleteTask`/`moveTask` all load through `findByProjectIdAndId(projectId, taskId)`;
  cross-project or missing ids throw `TaskNotFoundException` (404). `updateTask` changes title, description,
  priority (when non-null), type (when non-null), story points (including clearing), assignee and tester
  (including clearing), and returns the current state name. The update API requires a priority and treats null
  type as unchanged. It never changes state, position, or reporter.
- `moveTask` locks the project row (`findByIdForUpdate`, pessimistic write) so concurrent moves read distinct
  next positions, resolves the target `stateId` project-scoped, and appends to that column. A missing/foreign
  state throws `WorkflowStateNotFoundException` (404). Same-state moves no-op and do not touch `updatedAt`.
  Otherwise it reads `nextPosition(projectId, targetStateId)` before mutating the task's
  state/position/timestamp, because a JPQL read auto-flushes pending changes. Cross-column moves always append
  to the end of the target column.
- `reorderTask` locks the project row (`findByIdForUpdate`, pessimistic write) so concurrent reorders cannot
  overwrite one another, loads the task and its current state project-scoped, reads the column through
  `findAllForProjectState(projectId, stateId)` ordered by `position ASC, id ASC`, validates `position` against
  the column bounds (`InvalidRequestException` → 400), returns the current representation without touching
  timestamps when the index is unchanged, and otherwise removes/reinserts the task at the requested final
  index and normalizes positions to `0..n-1`. Only the moved task and tasks whose position changed are touched
  and saved. Missing or cross-project task/state ids are `404`.
- `getBoard` loads the project, ordered workflow states, and project tasks ordered by position, then groups
  tasks into ordered `BoardColumnResponse` entries with state id/name/position and task responses. Missing
  project → 404.
- `listTasks` loads the project (404 if missing), resolves state names, and returns the project's tasks ordered
  by position.
- `listUsers` returns `UserSummaryResponse(id, username)` ordered by `LOWER(username), username`; no mutation
  methods exist.

## 4. Database schema (V1–V7)

Flyway owns the schema; Hibernate runs with `ddl-auto: validate`. Never edit an applied migration; add the next
numbered file. The current schema is summarized in `docs/architecture/ERD.md`.

| Migration | Summary |
|---|---|
| `V1__create_projects_and_tasks.sql` | Creates `projects` and `tasks` with initial FK/checks, task position index, and the legacy global `state` column |
| `V2__create_users.sql` | Creates `users` (`id`, unique `username`, `password_hash`, `role` check `USER/ADMIN`, `enabled`, timestamps) as security groundwork (ADR-0014) |
| `V3__add_project_owner.sql` | Adds `projects.owner_id UUID NOT NULL` FK to `users(id)` `ON DELETE RESTRICT` and `idx_projects_owner_id` (ADR-0015) |
| `V4__add_project_prefix_and_ticket_numbers.sql` | Adds `projects.project_prefix`, `projects.ticket_counter`, and `tasks.ticket_number`; back-fills prefixes/numbers; adds unique checks/constraints (ADR-0020) |
| `V5__add_workflow_states_and_task_state_id.sql` | Creates `workflow_states`, back-fills seven default states and `tasks.state_id`, adds FK/index and case-insensitive name unique index (ADR-0019) |
| `V6__drop_legacy_task_state.sql` | Drops the legacy `tasks.state` column and its check constraint; keeps `state_id` as the only state reference (ADR-0019) |
| `V7__add_ticket_metadata.sql` | Adds `tasks.type`, `story_points`, `assignee_id`, `reporter_id`, `tester_id`; back-fills reporter from project owner; adds type/story-points checks, user FKs/indexes (ADR-0021) |

Current schema highlights:

```sql
-- projects
id UUID PRIMARY KEY,
owner_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
project_prefix VARCHAR(10) NOT NULL UNIQUE CHECK (project_prefix ~ '^[A-Z][A-Z0-9]{1,9}$'),
ticket_counter BIGINT NOT NULL DEFAULT 0,
name VARCHAR(120) NOT NULL CHECK (btrim(name) <> ''),
description TEXT,
created_at TIMESTAMPTZ NOT NULL,
updated_at TIMESTAMPTZ NOT NULL

-- workflow_states
id UUID PRIMARY KEY,
project_id UUID NOT NULL REFERENCES projects(id) ON DELETE RESTRICT,
name VARCHAR(80) NOT NULL CHECK (btrim(name) <> ''),
position INTEGER NOT NULL CHECK (position >= 0),
created_at TIMESTAMPTZ NOT NULL,
updated_at TIMESTAMPTZ NOT NULL,
-- plus unique index on (project_id, lower(name)), index on (project_id, position)

-- tasks (post-V6/V7)
id UUID PRIMARY KEY,
project_id UUID NOT NULL REFERENCES projects(id) ON DELETE RESTRICT,
ticket_number BIGINT NOT NULL CHECK (ticket_number > 0),
title VARCHAR(150) NOT NULL CHECK (btrim(title) <> ''),
description TEXT,
type VARCHAR(20) NOT NULL DEFAULT 'TASK'
    CHECK (type IN ('EPIC', 'STORY', 'TASK', 'BUG', 'ENHANCEMENT', 'SUB_TASK')),
story_points INTEGER CHECK (story_points IS NULL OR story_points >= 0),
state_id UUID NOT NULL REFERENCES workflow_states(id) ON DELETE RESTRICT,
priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM'
    CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
position INTEGER NOT NULL DEFAULT 0 CHECK (position >= 0),
assignee_id UUID REFERENCES users(id) ON DELETE RESTRICT,
reporter_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
tester_id UUID REFERENCES users(id) ON DELETE RESTRICT,
created_at TIMESTAMPTZ NOT NULL,
updated_at TIMESTAMPTZ NOT NULL,
CONSTRAINT uq_tasks_project_ticket_number UNIQUE (project_id, ticket_number)
```

Notes:

- `ON DELETE RESTRICT` is deliberate for users, projects, workflow states, and task user references. Deletion is
  explicit in the service: project deletion deletes tasks, workflow states, then the project in one transaction.
- `tasks.project_id`, `tasks.state_id`, and the user reference ids are UUID columns, not JPA associations.
  State lookup is project-scoped in the service, so a state id from another project behaves like a missing
  state (404).
- No `UNIQUE (project_id, state_id, position)`: append-to-end plus within-column reordering allows gaps and the
  service normalizes positions inside one transaction. No unique `(project_id, position)` on `workflow_states`:
  swaps are normalized inside one transaction.
- `priority` and `type` are stored as enum names (`@Enumerated(EnumType.STRING)`); ordinals are forbidden.
  `WorkflowState` names are per-project row data, not an enum.
- `users` is mapped read-only; `password_hash` stores encoded values only, has no accessor, and never leaves
  persistence. No Spring Security dependency or login flow exists yet.
- `LocalUserBootstrap` seeds the configured local user outside the test profile before the first project is
  created (ADR-0016); there is no production seed migration and the test profile disables the bootstrap while
  fixtures insert the user.

## 5. Web UI (Thymeleaf)

Server-rendered HTML in `controller` (`@Controller` classes). Mutations use POST-redirect-GET because HTML
forms cannot send `PUT` or `DELETE`; the JSON API keeps the full verb set.

### Pages and templates

```
templates/
├── projects.html                  # all projects + create/edit project modals
├── board.html                     # one project board with ordered workflow columns
├── fragments/
│   ├── header.html                # head/nav/scripts; vendor Bootstrap + app.js
│   ├── project-card.html          # prefix, name, description, count, updated, actions
│   ├── project-modal.html         # scrollable create/edit project modals + workflow state builder
│   ├── workflow-state-builder.html # shared datalist and state-row template
│   ├── task-card.html             # ticket key, type, priority, title, assignee, story points, DnD/move/reorder/edit/delete
│   └── task-modal.html            # create/edit task with type, story points, assignee, tester
└── error/
    ├── 400.html
    └── 404.html
```

- `projects.html` iterates `ProjectSummaryResponse` items and shows an empty state when none exist. Cards show
  the project prefix badge, name, description, task count, updated time, and Open board/Edit/Delete actions;
  delete confirmation includes the task count.
- `board.html` renders the project prefix and name, an **Edit workflow** action opening the shared project edit
  modal in place, a viewport-pinned horizontal board region whose columns come from `BoardResponse.columns`
  (workflow state order) with internal vertical scrolling, per-column counts and empty states, and cards in
  `position` order. The horizontal scrollbar stays at the bottom of the viewport.
- `task-card.html` shows ticket key, human-readable type badge, priority badge, title, short description,
  assignee username or "Unassigned", story points or "No estimate", updated time, edit/delete controls, a move
  form selecting from the project's workflow state ids, Move up/down reorder forms, and drag attributes/hidden
  reorder form used by the JS enhancement.
- `task-modal.html` is shared by create and edit; fields are title, description, type, priority, story points,
  assignee, and tester. It is opened by a model flag after validation failure; `app.js` prefills the edit modal
  from card data attributes.
- Project create/edit modals are viewport-height flex dialogs with a sticky header/footer and a scrollable body
  so all workflow states remain reachable; they include a prefix field (read-only on edit) and a workflow state
  builder: create is seeded from `WorkflowStateDefaults.NAMES` with the seven preset names, rows can be
  added/reordered/removed, and edit rows carry existing state ids alongside names. `GET /projects?edit={id}` loads the project and its current states for
  editing; the board renders the edit modal from `ProjectService.getProject` and posts to its board-scoped edit
  route. Validation errors keep the modal open with entered values.
- Do not sort in templates. Column order comes from `BoardResponse.columns` (workflow state position); card
  order comes from task `position`.
- No business rules in templates. Escape user content with `th:text`; `th:utext` is forbidden.

### Page routes

| Method | Path | Service method | Result |
| --- | --- | --- | --- |
| GET | `/` | — | redirect to `/projects` |
| GET | `/projects` (optional `?edit={projectId}`) | `listProjects`, plus `getProject` when editing | `projects` view with edit modal data |
| POST | `/projects` | `createProject` | redirect to `/projects` |
| POST | `/projects/{projectId}` | `updateProject` | redirect to `/projects` |
| POST | `/projects/{projectId}/delete` | `deleteProject` | redirect to `/projects` |
| GET | `/projects/{projectId}/board` | `getBoard` + `getProject` + `listUsers` for pickers/edit modal | `board` view |
| POST | `/projects/{projectId}/board/edit` | `updateProject` | redirect to the board |
| POST | `/projects/{projectId}/tasks` | `createTask` | redirect to the board |
| POST | `/projects/{projectId}/tasks/{taskId}` | `updateTask` | redirect to the board |
| POST | `/projects/{projectId}/tasks/{taskId}/state` | `moveTask` | redirect to the board |
| POST | `/projects/{projectId}/tasks/{taskId}/position` | `reorderTask` | redirect to the board |
| POST | `/projects/{projectId}/tasks/{taskId}/delete` | `deleteTask` | redirect to the board |

Every task route includes the project id. Never build a task-only URL.

### Form DTOs (`dto`)

```java
public record ProjectForm(@NotBlank @Size(max = 120) String name, String description,
                          @NotBlank @Size(min = 2, max = 10)
                          @Pattern(regexp = "[A-Za-z][A-Za-z0-9]{1,9}") String projectPrefix,
                          @NotEmpty List<@NotBlank @Size(max = 80) String> workflowStateNames) {}

public record ProjectEditForm(@NotBlank @Size(max = 120) String name, String description,
                              String projectPrefix,
                              @Valid @NotEmpty List<WorkflowStateRow> states) {
    public record WorkflowStateRow(String id, @NotBlank @Size(max = 80) String name) {}
}

public record TaskForm(@NotBlank @Size(max = 150) String title, String description,
                       @NotNull Priority priority, TaskType type,
                       @Min(0) Integer storyPoints, UUID assigneeId, UUID testerId) {}

public record MoveTaskForm(@NotNull UUID stateId) {}

public record ReorderTaskForm(@NotNull @Min(0) Integer position) {}
```

- `@Valid @ModelAttribute` plus `BindingResult`; on failure re-render the page with the modal open and the
  entered values preserved (`th:field`).
- `description` is optional. `storyPoints` is optional and non-negative; assignee/tester are optional selects
  populated from `users`.
- Project create maps `ProjectPrefixAlreadyUsedException` to a `projectPrefix` field error and
  `InvalidRequestException` to the field it names (`name`, `projectPrefix`, or `workflowStateNames`). Project
  edit maps `InvalidRequestException` the same way and `WorkflowStateInUseException` to a shared in-use
  message through `ProjectEditRequests.updateProject`, used by both page controllers so the projects page and
  the board modal cannot drift. Both keep the modal open with entered values. The edit form binds one `states`
  list of row objects (indexed as `states[i].id` and `states[i].name`), so each id stays paired with its name
  and a blank id adds a new state instead of shifting other rows; a malformed id becomes a `states[i].id`
  field error (`ProjectEditRequests`) instead of throwing from the DTO layer. Workflow-state errors from the
  service map to the create form's `workflowStateNames` list or the edit form's `states` list.
- Unknown enum values in create/edit task modals bind as field errors and re-render with the modal open. The
  move and reorder forms have no `BindingResult`; malformed input/cross-project/missing state ids or
  out-of-range positions result in the scoped error page (404 for missing project/task/state, 400 for
  malformed input and invalid positions).
- The controller maps forms to service calls; services return DTOs for the page model. The controller never sees
  or maps JPA entities.

### Page model contract

- `projects` view: `List<ProjectSummaryResponse>`, create/edit forms, and edit modal state
  (`openProjectModal`, `editingProjectId`).
- `board` view: `BoardResponse`, create/edit task forms, the project edit modal form/action and modal state
  (`editProjectForm`, `editProjectAction`, `openProjectModal`, `editingProjectId`), `users`
  (`List<UserSummaryResponse>`), `userNames` (`Map<UUID, String>`), `priorities`, `types`, and task modal state
  (`openTaskModal`, `editingTaskId`).
- No JPA entities, no Spring types, no Thymeleaf types in page model attributes.

### Page error handling

`PageExceptionHandler` is a `@ControllerAdvice` scoped to the page controllers with `assignableTypes`:

- `ProjectNotFoundException` / `TaskNotFoundException` / `WorkflowStateNotFoundException` → `404` with the
  `error/404` view.
- `BindException`, `MethodArgumentTypeMismatchException`, `InvalidRequestException` → `400` with the
  `error/400` view. A bare `IllegalArgumentException` is not mapped and surfaces as a server error.
- Field validation is handled by `BindingResult`, not by the advice.

Scoping matters: `spring.mvc.problemdetails.enabled` is on, so an unscoped `@RestControllerAdvice` would answer
a browser request with JSON. Because page and REST controllers share the `controller` package, `basePackages`
cannot distinguish them: scope each advice with `assignableTypes` instead.

- Page advice: `assignableTypes = {ProjectPageController.class, BoardPageController.class}`, ordered first
  (`@Order(Ordered.HIGHEST_PRECEDENCE)`).
- REST advice: `assignableTypes = {ProjectController.class, TaskController.class, BoardController.class,
  UserController.class}`, also ordered first.

### Static assets

- Vendor Bootstrap 5.3.9 under `src/main/resources/static/vendor/bootstrap/`; no CDN. Bootstrap supplies modal
  behaviour only; the project-owned `kb-*` CSS in `static/css/app.css` owns the visual system (warm neutral
  canvas, ink text, teal primary, terracotta accent), scrollable modals, viewport-pinned board scrolling, column
  scrolling, badges, state builder, and drag-and-drop states.
- `static/js/app.js` handles modal auto-open/focus, task edit-modal prefilling, delete confirmation, the project
  workflow state builder, and HTML5 drag-and-drop form submission. Mutations stay as form POSTs; no business
  rules live in JavaScript.
- Drag-and-drop is a progressive enhancement: cross-column drag submits the card's move form (append-to-end),
  same-column drag submits the hidden position form with the computed final index, and select + Move and Move
  up/down controls remain the accessible fallbacks (ADR-0023).

### Accessibility and UX

- Every input has a `<label for>`; icon-only buttons have `aria-label`.
- Columns are labelled headings; cards are keyboard reachable.
- Task updated date uses `<time datetime=...>`.
- Empty states for no projects, empty columns, and no tasks.
- Delete actions use POST + confirmation, never a GET link, and the project dialog states the task count.
- Priority and type are conveyed by visible text, not colour alone.
- Drag-and-drop is optional: keyboard and touch users can change state with select + Move and reorder with the
  per-card Move up/Move down buttons; drag handles and disabled edge buttons expose text labels.

## 6. REST API

Base path `/api/v1`. Resources are plural nouns; state changes use a sub-resource, never a verb in the path.
The API is pre-release and evolves `/api/v1` in place until the first release (ADR-0022); from then on, the
strict ADR-0018 rule applies (additive changes in `v1`, breaking changes in `/api/v2`).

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
| PUT | `/api/v1/projects/{projectId}/tasks/{taskId}/position` | `reorderTask` | 200 | `TaskResponse` |
| DELETE | `/api/v1/projects/{projectId}/tasks/{taskId}` | `deleteTask` | 204 | — |
| GET | `/api/v1/users` | `listUsers` | 200 | `UserSummaryResponse[]` |

Conventions:

- JSON only. Requests and responses use `application/json`; errors use `application/problem+json`.
- `POST` returns `201 Created` with a `Location` header pointing at the new resource and a
  `{ "id": "<uuid>" }` body.
- `PUT` is idempotent and returns the updated representation with `200`.
- `DELETE` returns `204 No Content`; the resource is gone after the call.
- `GET` collections return `200` with an array; single resources return `200` with an object.
- Validation failures, malformed bodies, illegal service input (for example negative story points, a missing
  user id, or an out-of-range reorder position), and unknown enum values return `400`; unknown project/task/state
  and cross-project task/state access return `404`; duplicate project prefix and removing a workflow state that
  still contains tasks return `409 Conflict`; an unsupported media type returns `415`.
- Enums are serialized by name (`MEDIUM`, `URGENT`, `TASK`, `SUB_TASK`). Workflow states are exposed by their
  stable `stateId` and current `stateName`/column name, not an enum. Timestamps are ISO-8601 UTC `Instant`
  values.
- Lists are ordered: projects by `LOWER(name), name` (with prefix in the summary); tasks by `position`; users
  by `LOWER(username), username`; workflow states by `position`; board columns by workflow state position and
  cards by task position within each column.
- Actions/updates never accept `ownerId` or `reporterId` from the request body. The service resolves owner and
  reporter via `CurrentUserProvider`; the summary-only user directory exposes only `id` and `username`.
- No pagination in the MVP.
- CORS is not configured until a browser client exists.

### Request DTOs (`dto`)

```java
public record CreateProjectRequest(@NotBlank @Size(max = 120) String name, String description,
                                   @NotBlank @Size(min = 2, max = 10)
                                   @Pattern(regexp = "[A-Za-z][A-Za-z0-9]{1,9}") String projectPrefix,
                                   @Size(min = 1) List<@NotBlank @Size(max = 80) String> workflowStates) {}

public record UpdateProjectRequest(@NotBlank @Size(max = 120) String name, String description,
                                   @Valid @Size(min = 1) List<WorkflowStateInput> workflowStates) {}

public record WorkflowStateInput(UUID id, @NotBlank @Size(max = 80) String name) {}

public record CreateTaskRequest(@NotBlank @Size(max = 150) String title, String description,
                                Priority priority, TaskType type, @Min(0) Integer storyPoints,
                                UUID assigneeId, UUID testerId) {}        // null priority -> MEDIUM, null type -> TASK

public record UpdateTaskRequest(@NotBlank @Size(max = 150) String title, String description,
                                @NotNull Priority priority, TaskType type, @Min(0) Integer storyPoints,
                                UUID assigneeId, UUID testerId) {}        // null type keeps current; null optional fields clear

public record MoveTaskRequest(@NotNull UUID stateId) {}

public record ReorderTaskRequest(@NotNull @Min(0) Integer position) {}
```

`CreateProjectRequest.workflowStates` is optional (omitted uses the seven defaults); when present it must be
non-empty. On update, omitted `workflowStates` leaves states unchanged; entries with an id rename/reorder an
existing state, entries without an id add a state, and omitted existing states are removed when task-free.
`UpdateProjectRequest` has no prefix field because prefixes are immutable. On task update, `priority` is
required; `type` is optional (null keeps current); null `storyPoints`/`assigneeId`/`testerId` clear those
optional fields. `reporterId` never appears in a request DTO. `ReorderTaskRequest.position` is the zero-based
final index within the task's current column; an index outside `0..size-1` is `InvalidRequestException` →
`400`, and a missing/cross-project task is `404` (ADR-0023).

### Response DTOs (`dto`)

```java
public record CreatedResponse(UUID id) {}

public record ProjectSummaryResponse(UUID id, String projectPrefix, String name, String description,
                                     long taskCount, Instant updatedAt) {}

public record ProjectResponse(UUID id, String projectPrefix, String name, String description,
                              Instant createdAt, Instant updatedAt,
                              List<WorkflowStateResponse> workflowStates) {}

public record WorkflowStateResponse(UUID id, String name, int position) {}

public record TaskResponse(UUID id, UUID projectId, long ticketNumber, String ticketKey, String title,
                           String description, TaskType type, Integer storyPoints, UUID stateId,
                           String stateName, Priority priority, int position, UUID assigneeId,
                           UUID reporterId, UUID testerId, Instant updatedAt) {}

public record BoardResponse(UUID projectId, String projectPrefix, String projectName,
                            List<BoardColumnResponse> columns) {}

public record BoardColumnResponse(UUID stateId, String stateName, int position,
                                  List<TaskResponse> tasks) {}

public record UserSummaryResponse(UUID id, String username) {}
```

Services map entities to these DTOs; controllers never import JPA entities, and services never import Jackson.
`UserSummaryResponse` is the only user shape crossing HTTP; it never includes `password_hash`, role, or enabled
status.

### Error format (RFC 9457)

`RestExceptionHandler`, a `@RestControllerAdvice(assignableTypes = {ProjectController.class, TaskController.class,
BoardController.class, UserController.class})`, returns `ProblemDetail`:

```json
{
  "type": "https://kanban.example/errors/not-found",
  "title": "Not Found",
  "status": 404,
  "detail": "Task 6f1c... was not found in project 2b9e...",
  "instance": "/api/v1/projects/2b9e.../tasks/6f1c..."
}
```

Mappings:

- `ProjectNotFoundException`, `TaskNotFoundException`, `WorkflowStateNotFoundException` → `404`
  (`https://kanban.example/errors/not-found`). A state id from another project is a missing state.
- `ProjectPrefixAlreadyUsedException`, `WorkflowStateInUseException` → `409 Conflict`
  (`https://kanban.example/errors/conflict`).
- `MethodArgumentNotValidException` → `400` (`.../validation`) with an `errors` array of
  `{ "field": "...", "message": "..." }`.
- `InvalidRequestException` (service validation such as bad story points, missing assignee/tester user id,
  out-of-range reorder position, or workflow state validation) → `400` (`.../validation`). A bare
  `IllegalArgumentException` from the JDK, Spring, or Hibernate is not mapped and surfaces as a server error.
- `HttpMessageNotReadableException` → `400` (`.../malformed-request`).
- Framework failures such as unsupported media type (415), non-UUID path segment, or unmapped path fall
  through to Boot's own `ProblemDetail` handling and still use `application/problem+json`.

Exception messages never include stack traces or SQL.

## 7. JPQL query inventory

All JPQL lives in `repository` Spring Data interfaces. Derived queries are fine for equality lookups;
explicit JPQL is used for ordering, aggregation, max position, locking, and bulk deletes.

```java
// ProjectRepository
@Query("SELECT p FROM Project p ORDER BY LOWER(p.name), p.name")
List<Project> findAllOrderedByName();

boolean existsByProjectPrefix(String projectPrefix);

@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT p FROM Project p WHERE p.id = :projectId")
Optional<Project> findByIdForUpdate(@Param("projectId") UUID projectId);

// TaskRepository
Optional<Task> findByProjectIdAndId(UUID projectId, UUID id);
boolean existsByProjectIdAndStateId(UUID projectId, UUID stateId);

@Query("""
       SELECT t FROM Task t
       WHERE t.projectId = :projectId
       ORDER BY t.position ASC
       """)
List<Task> findAllForProject(@Param("projectId") UUID projectId);

@Query("""
       SELECT t FROM Task t
       WHERE t.projectId = :projectId AND t.stateId = :stateId
       ORDER BY t.position ASC, t.id ASC
       """)
List<Task> findAllForProjectState(@Param("projectId") UUID projectId,
                                  @Param("stateId") UUID stateId);

@Query("""
       SELECT COALESCE(MAX(t.position), -1) + 1
       FROM Task t
       WHERE t.projectId = :projectId AND t.stateId = :stateId
       """)
int nextPosition(@Param("projectId") UUID projectId, @Param("stateId") UUID stateId);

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

// WorkflowStateRepository
List<WorkflowState> findByProjectIdOrderByPositionAsc(UUID projectId);
Optional<WorkflowState> findByProjectIdAndId(UUID projectId, UUID id);
Optional<WorkflowState> findByProjectIdAndNameIgnoreCase(UUID projectId, String name);
boolean existsByProjectIdAndNameIgnoreCase(UUID projectId, String name);

@Modifying
@Transactional
@Query("DELETE FROM WorkflowState s WHERE s.projectId = :projectId")
void deleteByProjectId(@Param("projectId") UUID projectId);

// UserRepository (read-only: extends Spring Data Repository, not JpaRepository)
Optional<User> findById(UUID id);
boolean existsById(UUID id);

@Query("SELECT u FROM User u ORDER BY LOWER(u.username), u.username")
List<User> findAllOrderedByUsername();
```

`ProjectTaskCount` is a repository-local interface projection:

```java
interface ProjectTaskCount {
    UUID getProjectId();
    long getTotal();
}
```

Rules: JPQL only, native SQL only for PostgreSQL-specific behavior with a written reason; no queries in
service/controller; no `SELECT *`; no entity leakage outside `repository`/`model`; no unscoped task or
workflow-state lookup exposed to services.

## 8. Roadmap and gates

One phase per change set. A phase is done only when the deliverable and gate pass.

Delivery order: phase 4 (REST API) shipped before phase 3 (Web UI). The numbers stay and each phase remains its
own change set; neither gate depends on the other because both call the same service layer.

| Phase | Deliverable | Gate |
| --- | --- | --- |
| 1 — Foundation & architecture | Build, layered packages, ADR-0012–0016, ERD, V1–V3 schema, architecture guard, aligned docs/skills | `./scripts/verify-architecture.sh` + `./gradlew check` |
| 2 — Backend | `Project`/`WorkflowState`/`Task`/`User` model, repositories + JPQL, `ProjectService`/`TaskService`/`UserService`, DTOs, exceptions, local user | Model + repository + service tests; schema validation |
| 3 — Web UI | Page controllers, form DTOs, templates, fragments, workflow state builder, scoped `@ControllerAdvice` | MockMvc render/redirect/validation/404-page tests |
| 4 — REST API | `@RestController` classes, request/response DTOs, scoped `@RestControllerAdvice` | MockMvc tests for status codes, JSON, `Location`, `ProblemDetail`, 409 |
| 5 — API contract | `docs/api/openapi.yaml` (documents post-issue-#5 `v1` plus `PUT .../tasks/{taskId}/position`), example payloads, error catalog | Spec validates and matches the implemented `/api/v1` routes |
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
| IDs | Hibernate-generated UUIDs via `@GeneratedValue(strategy = GenerationType.UUID)`; services never generate ids (ADR-0017); ticket keys are a second human identifier (ADR-0020) |
| Timestamps | Entity-owned: constructors use `Instant.now()`, `touch()` refreshes `updatedAt`; `Clock` only for non-entity time such as the bootstrap (ADR-0017) |
| Board ordering | Workflow state `position` for columns; task `position` for cards |
| Boundary enforcement | `scripts/verify-architecture.sh` |
| Task reordering | Append-to-end on create and cross-column move; within-column reorder normalizes `0..n-1` (ADR-0023) |

### Multi-project, workflow, tickets, users, and REST refinement

| Topic | Decision |
| --- | --- |
| Projects per app | Many; each has exactly one implicit board |
| Board storage | No board table; projection over project workflow states and tasks |
| Workflow states | Per-project `workflow_states` entity/table ordered by position; at least one state; seven defaults on create; names unique per project case-insensitively (≤80); create/rename/reorder/add/remove via project resource; state with tasks cannot be removed (409) (ADR-0019) |
| Task state reference | `tasks.state_id` UUID referencing `workflow_states(id)`; project-scoped lookups; state id from another project is 404; stable across state renames (ADR-0019) |
| Project prefix | Required on create, uppercase 2–10 letters/digits starting with a letter, unique across projects, immutable after creation (ADR-0020) |
| Ticket numbering | `projects.ticket_counter` incremented under `PESSIMISTIC_WRITE` project lock; `tasks.ticket_number` unique per project, starts at 1, immutable; key derived as `prefix-number`; UUID remains route id (ADR-0020) |
| Task project/state reference | Immutable `projectId` and `stateId` stored as UUID columns; no `@ManyToOne` associations |
| Task metadata | `type` enum `EPIC/STORY/TASK/BUG/ENHANCEMENT/SUB_TASK` default `TASK`; optional `storyPoints >= 0`; optional assignee/tester user ids; reporter resolved from current user and immutable; null optional fields clear on update (ADR-0021) |
| User references | `User` read-only mapping of `users`; `UserRepository` looks up only; `UserSummaryResponse(id, username)` only user shape outside persistence; missing user id is 400; users are global, not project-scoped; no user CRUD or credentials exposure (ADR-0021) |
| User directory | `GET /api/v1/users` ordered by `LOWER(username), username`; page assignee/tester selects use `UserService.listUsers()` (ADR-0021) |
| Scoping | All task and workflow-state service methods and routes are project-scoped; cross-project access is 404 |
| Positions | Tasks per `(projectId, stateId)`; append-to-end on create/move with gaps allowed; within-column reorder takes the final index and normalizes `0..n-1`; workflow states normalized `0..n-1` by position; create/move/reorder lock the project row so position changes serialize per project (ADR-0023) |
| Priority | `LOW/MEDIUM/HIGH/URGENT`, default `MEDIUM`, string + check constraint, no ordering/filtering |
| Task type | `EPIC/STORY/TASK/BUG/ENHANCEMENT/SUB_TASK`, default `TASK`, string + check constraint, display/classification only |
| Story points | Optional integer `>= 0`; API/form allow null; update with null clears |
| Project fields | Prefix, name, optional description, timestamps; duplicate names allowed |
| Project ordering | `LOWER(name), name` |
| Project deletion | Explicit cascade: delete tasks, then workflow states, then project in one `@Transactional` method; FKs `RESTRICT`; list exposes count; UI confirms with it (ADR-0009) |
| Project list counts | One grouped JPQL count query, not N+1 |
| Controllers | Two styles in `controller`: `@Controller` (Thymeleaf pages) and `@RestController` (`/api/v1` JSON); both call services |
| DTO boundary | Services accept request DTOs and return response DTOs; entities never leave the service layer |
| Web routing | POST-redirect-GET; page mutations are POST because HTML forms cannot send `PUT`/`DELETE` |
| Board UX | Custom `kb-*` visual system; viewport-pinned board horizontal scrolling and column scrolling; scrollable project modals; in-place workflow editing on the board; HTML5 drag-and-drop over existing forms with select + Move and Move up/down fallbacks (ADR-0023) |
| API style | Resource-oriented `/api/v1` paths, standard verbs, `Location` on create, RFC 9457 errors |
| API versioning | `/api/v1` is the current contract; pre-release breaking changes evolve it in place (ADR-0022), and ADR-0018's strict additive/v2 rule returns from the first release; pages stay unversioned |
| Error handling | Two `assignableTypes`-scoped advices ordered first: page views for page controllers; `ProblemDetail` for REST controllers, including 409 conflicts and 400/404/415 as documented |
| Users table | `users` exists in V2; mapped read-only by `User` in V7; no security dependency, login, or user CRUD yet (ADR-0014, ADR-0021) |
| Project ownership | `projects.owner_id` references `users`; one owner per project, zero-to-many projects per user; tasks inherit ownership and have no `owner_id`; owner-scoped queries and cross-owner 404 are security-phase work (ADR-0015) |
| Local user | Fixed configured UUID behind `CurrentUserProvider`; dev bootstrap seeds it outside tests; supplies project owner and task reporter; no production seed migration (ADR-0016, ADR-0021) |

### Deltas from `kanban-plan.pdf`

- Multiple boards: future extension in the PDF, now MVP (one board per project).
- Task priority: future extension in the PDF, now MVP.
- Interface: the server-rendered UI is kept, and a JSON REST API is added beside it under `/api/v1`.
- Routes: the single `/board` becomes page routes plus `/api/v1/projects`, `/api/v1/users`, and
  `/api/v1/projects/{id}/board`.
- Schema: `tasks` alone becomes users, projects, workflow_states, and tasks; workflow states are per-project
  rows and tickets gain metadata/user references.
- Service methods: eight task service methods, five project service methods, and one read-only user directory
  method; 14 total.
- Architecture: Clean Architecture/Ports & Adapters replaced by Spring Boot Layered Architecture (ADR-0012),
  with constructor injection only (ADR-0013).
- DTO boundary: services return DTOs; controllers never see JPA entities.
- Tests: add project isolation, cascade-deletion, workflow state management, ticket keys/concurrency, user
  directory/references, page rendering, and REST status/error coverage.

## 10. Testing summary

1. **Model** — entity field mapping, enum string persistence, constraint validation, task builder/timestamps,
   ticket key metadata, workflow state and user mapping.
2. **Service** — every service method with mocked repositories; cross-project lookups return not found;
   cascade order (tasks → workflow states → project); count aggregation; prefix normalization/duplicates and
   translation of a concurrent `uq_projects_project_prefix` violation; shared entity max-length checks for
   project name, task title, and workflow state name; workflow state create/update/reorder/remove/in-use/last-state
   validation; standalone `WorkflowStateReconciler` plan/apply tests (temporary rename swap, add/remove, no-op);
   ticket allocation under lock; project-row locking in create/move/reorder, including
   `TaskPositionLockingTest` proving move and reorder block on the lock; same-state no-op; metadata
   defaults/clearing/missing-user validation; reporter immutability; updated responses returned by update/move;
   reorder up/down/end, gap normalization, same-index no-op, invalid index, and cross-project/missing tasks;
   user directory ordering.
3. **Persistence** — all four tables, foreign keys, checks, unique constraints, ownership, enum/type strings,
   per-project task positions, project-and-state-scoped column ordering, workflow state unique names/positions,
   ticket-number uniqueness, locks, JPQL ordering/counts, and user reference restrictions.
4. **Web** — view names, model attributes, redirects, rendered project/board fragments, workflow state builder
   fields and modal flags, in-place board workflow edit and validation re-render, metadata modals/cards,
   move/reorder controls and drag-and-drop attributes, viewport/scrollable-modal structure, 404/400 pages,
   `th:text` escaping, and locally served assets.
5. **REST** — status codes (`200`/`201`/`204`/`400`/`404`/`409`/`415`), `Location`, JSON bodies, ticket keys,
   state ids/names, ordered board columns, position reorder and invalid/cross-project cases, user directory,
   metadata defaults/clears, validation 400 with `errors`, missing/cross-project 404, `ProblemDetail` media
   types/types, and full-path wiring.

Full conventions: `.opencode/skills/testing/SKILL.md`.

## 11. Definition of done (MVP)

- App starts on Java 25 and connects to PostgreSQL.
- Flyway creates `users`, `projects` (with owner/prefix/counter), `workflow_states`, and `tasks` (with ticket
  metadata/user references), and Hibernate `validate` passes. Verify: `flyway_schema_history` has V1–V7.
- Every project has exactly one owner and at least one workflow state; a user may own zero or many projects,
  and tasks inherit ownership through their project.
- Project creation resolves its owner from `CurrentUserProvider`, never from a request body. In the MVP that is
  the configured local user seeded by `LocalUserBootstrap` (ADR-0016).
- Projects can be created with a unique immutable prefix and either the seven default workflow states or a
  custom ordered non-empty list; duplicate prefixes are rejected (409 API, field error UI).
- Projects can be edited (name/description and workflow states) and deleted from both surfaces, including
  in-place workflow editing on the board; workflow states can be added, renamed, reordered, and removed when
  task-free; removing an in-use state is rejected (409 API, field error UI); at least one state always remains.
  Project create/edit modals scroll internally so all state rows remain reachable; the prefix stays read-only
  and immutable.
- `GET /projects` renders every project with prefix, task count, and last update; `GET /api/v1/projects` returns
  the same list as JSON.
- `GET /projects/{id}/board` renders that project's ordered workflow columns and tasks within a
  viewport-pinned board whose horizontal scrollbar stays at the bottom of the screen; every project's board
  is independent. The board offers **Edit workflow** in place.
- Deleting a project removes its tasks, workflow states, and the project in one transaction on both surfaces;
  FKs remain `RESTRICT`.
- Tickets receive project-local sequential numbers allocated under a pessimistic project lock and expose derived
  keys `PREFIX-N`; numbering is unique per project and stable across project renames.
- Tasks can be created, read, listed, updated, deleted, and moved between the project's workflow states from
  both surfaces.
- New tasks start in the project's first workflow state and append to the end of the column. Moving and
  reordering lock the project row so concurrent position changes serialize; moving reads the destination
  position before changing state, appends to the destination column, and no-ops on same state.
- Tasks can be reordered within their current column through drag-and-drop, Move up/down buttons, or
  `PUT`/`POST .../tasks/{taskId}/position`; cross-column drag appends via the existing move form. The reorder
  index is the zero-based final index after removing the task, invalid indexes return `400`, cross-project or
  missing tasks return `404`, the column is normalized to `0..n-1`, and same-index reorders do not touch
  `updatedAt`. The select + Move and Move up/down controls remain accessible fallbacks (ADR-0023).
- Task metadata is supported end-to-end: required `type` defaulting to `TASK`, required `priority` defaulting to
  `MEDIUM`, optional non-negative `storyPoints`, optional existing assignee/tester, and immutable reporter
  resolved from `CurrentUserProvider`; null optional fields clear on update.
- Positions are isolated per `(project, state)` and never negative; priority never affects ordering/filtering.
- Cross-project task access and cross-project workflow state ids return 404 on both surfaces.
- The read-only user directory is available: `GET /api/v1/users` returns only `id`/`username` ordered by
  username; page pickers use it; missing assignee/tester user ids are rejected with 400; `password_hash` never
  appears outside model/repository; no user CRUD/login/Spring Security exists yet.
- The REST API supports all 14 service methods with `201` + `Location`, `204`, and RFC 9457 `ProblemDetail`
  including `409 Conflict`; `/api/v1` evolves in place pre-release (ADR-0022).
- Service tests run with mocked repositories (no Spring context needed for pure logic).
- Services return DTOs; controllers never import or return JPA entities.
- No `@Autowired` in `src/main`; constructor injection is used everywhere.
- Persistence, web, and REST integration tests pass.
- `docs/architecture/README.md`, `docs/architecture/ERD.md`, and the ADRs match the code.
- `./gradlew check` and `./scripts/verify-architecture.sh` are green.

Detailed checklist: `docs/definition-of-done.md`.

## 12. Out of scope

Authentication/authorization enforcement, user management, and owner-scoped queries/cross-owner 404 behavior
(the `users` table, `projects.owner_id`, and read-only user references are groundwork), multiple boards per
project, cross-column insertion at an arbitrary index (cross-column moves append to the end),
priority ordering/filtering, changing/aliasing a project prefix, per-state categories/WIP limits,
state-removal reassignment workflows, due dates, labels, comments, activity history, notifications, pagination,
CORS, project name uniqueness, archiving, soft delete, and multi-select drag.
API versioning is not out of scope: the JSON API lives under `/api/v1` and evolves in place until first release
(ADR-0018, ADR-0022). Design so the remaining items can be added.

## 13. Working agreement

1. Read this plan; pick one phase; read the layer skill.
2. Write tests with the code, never later.
3. Run the gate; do not start the next phase in the same change set.
4. Update the status table only after the gate passes.
5. If code and plan disagree, stop and record the decision in an ADR.
6. Keep this file, `AGENTS.md`, and the skills consistent; stale instructions are bugs.
7. Keep commits focused and small: the smallest commits that each build on their own, no mixed concerns, no
   oversized single commit. A pull request may hold several commits.
