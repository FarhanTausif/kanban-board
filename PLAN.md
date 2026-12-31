# Kanban Board — Plan

Single source of truth for scope, design, and progress. This document supersedes `kanban-plan.pdf` wherever
they conflict. Binding rules live in `AGENTS.md`; architecture detail in `docs/architecture/README.md`.

Last refined: 2026-12-23.

## Status

| Phase | State | Notes |
| --- | --- | --- |
| 0 — Environment | ✅ done | Java 25.0.5.1, Gradle 9.9.2, Boot 4.0.10, PostgreSQL 18.6, Flyway history created |
| 1 — Foundation & architecture | ✅ done | PR #1: build, datasource, layered packages, ADR-0012/0013/0014/0015/0016, ERD, V1–V3 schema, architecture guard, docs and skills aligned |
| 2 — Backend | ✅ done | `Project`/`Task` model, repositories + JPQL, `ProjectService`/`TaskService`, DTOs, exceptions, `CurrentUserProvider`, model/repository/service tests; extended by ADR-0019/0020/0021 for workflow states, ticket keys, and ticket metadata, by issue #6 (`AccountService`, owner-scoped repositories, ADR-0024/0025/0026), and by issue #7 (`ProjectMemberService`, role/membership access policy, ADR-0027) |
| 3 — Web UI | ✅ done | Thymeleaf page controllers, form DTOs, templates + fragments, project workflow state builder, dynamic board columns, metadata task modals, vendored Bootstrap 5.3.9, scoped page advice, MockMvc page tests; extended by the UX follow-up (custom `kb-*` CSS, scrollable modals, viewport-pinned board scroll, in-place workflow editing, drag-and-drop/reordering, ADR-0023) and issue #6 auth/account/admin pages |
| 4 — REST API | ✅ done | `/api/v1` JSON controllers including `GET /api/v1/users` and `PUT .../tasks/{taskId}/position`, request/response DTOs, scoped `RestExceptionHandler` with 409 conflicts, MockMvc slice tests + full-path tests; shipped before phase 3; session-authenticated and CSRF-protected by issue #6 |
| 5 — API contract | ⬜ not started | OpenAPI spec (`docs/api/openapi.yaml`), example payloads, error catalog for the post-issue-#6 `v1` contract |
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
post-issue-#6 `v1` shapes, including workflow states, ticket keys, ticket metadata, the user directory, the
`409 Conflict` catalog entry, the additive `PUT .../tasks/{taskId}/position` endpoint, session authentication,
and the CSRF cookie/header requirements on mutating `/api/v1` requests.

### Enhancement branch — issue #7 (complete)

Branch `enhancement/7-role-based-access-control` (based on `enhancement/10-account-management`) adds
role-based access control and project membership:

- [x] Three account roles (`USER`, `PROJECT_MANAGER`, `ADMIN`) via `V9`; `CurrentUserProvider.currentUserRole()`;
      admins can assign all three roles and the last-active-admin guardrail still counts only `ADMIN`.
- [x] `project_members` table/entity/repository (`V9`) granting non-owner access; project access is owner +
      explicit members + global `ADMIN`; `ProjectAccessPolicy` centralizes role, access, lock, ticket-mutation,
      and membership-management rules across services.
- [x] Only `ADMIN` and `PROJECT_MANAGER` create/update/delete projects; a `PROJECT_MANAGER` must own or be a
      member to manage a project; accessible `USER` project updates/deletes return `403`, inaccessible ids
      `404`. `ADMIN` lists all projects; others list owned/member projects via one grouped count query.
- [x] Ticket ownership: any accessible account creates/reads tickets; `USER` may update/delete/move/reorder
      only tickets they reported (`403` otherwise); `ADMIN`/`PROJECT_MANAGER` may modify any accessible ticket.
- [x] Assignment access: `assigneeId`/`testerId` must be existing active accounts; regular members may target
      only accounts with existing project access (outsider → `400` field error), while `ADMIN`/`PROJECT_MANAGER`
      may target an active outsider and auto-add one explicit `project_members` row. Unassignment clears ticket
      references only and never removes membership; owner/global `ADMIN` targets never create duplicate rows.
- [x] `ProjectMemberService` + nested member routes (`GET/POST /api/v1/projects/{p}/members`,
      `DELETE .../members/{userId}`; page `POST /projects/{p}/members` and `.../{userId}/delete`) with
      addable-user filtering (active accounts excluding owner/members), assignment eligibility helpers,
      referenced-ticket counts, `400` validation, and `404` missing rows; member removal stays allowed even when
      project tickets reference the member; project deletion removes member rows before the project.
- [x] Role-gated UI: project create/edit/delete controls and board **Edit workflow** render only for
      `ADMIN`/`PROJECT_MANAGER`; non-modifiable ticket cards are read-only (no drag/move/reorder/edit/delete,
      `draggable="false"`, with notice); board Members modal appears on accessible boards with add/remove
      controls only for member managers and a referenced-ticket warning for members still referenced by project
      tickets; drag JS ignores non-modifiable cards.
- [x] Role-aware assignee/tester pickers: the board uses `ProjectMemberService.listAssignableUsers` so regular
      members see only project-accessible active accounts while `ADMIN`/`PROJECT_MANAGER` see all active accounts
      and the auto-membership hint.
- [x] Tests: `ProjectMemberServiceTest`, `ProjectServiceTest`/`TaskServiceTest` RBAC/assignment cases,
      `ProjectControllerTest`/`BoardPageControllerTest`/`ProjectPageControllerTest` member/role/UI cases,
      `RestApiIntegrationTest`/`SecurityIntegrationTest` end-to-end 403/404/membership/ticket ownership/assignment
      cases, repository tests for `project_members`/role check/accessible queries; ADR-0027 and docs/skills
      updated.
- [x] Gate: `./scripts/verify-architecture.sh` and `./gradlew check` green.

### Enhancement branch — issue #6 (complete)

Branch `enhancement/6-spring-security-authentication` (based on `enhancement/5-project-task-enhancement`)
integrates Spring Security and strict owner isolation:

- [x] Spring Security 7 session form login with username **or** email (case-insensitive), BCrypt-only password
      hashing, logout via `POST /logout`, session fixation protection (`changeSessionId`), session timeout and
      cookie configuration, and `SessionRegistry`-backed session revocation (ADR-0024).
- [x] Self-registration (`/register`), self-service account page (`/account`) with email change and password
      change (current password required, all sessions revoked), and page-only admin account management
      (`/admin/users`) with enable/disable and role changes plus self/last-admin guardrails; no hard delete and
      no admin-set passwords (ADR-0024).
- [x] Initial admin provisioned at startup from `KANBAN_ADMIN_*` environment values only when no `ADMIN`
      exists; missing/invalid values fail startup; existing admin makes the bootstrap a no-op; legacy
      local-user projects are transferred to the first admin; test profile disables the bootstrap (ADR-0025).
- [x] CSRF protection: hidden `_csrf` on all HTML forms; `XSRF-TOKEN` cookie echoed in `X-XSRF-TOKEN` for
      mutating `/api/v1` requests (`csrf.spa()` + `CsrfCookieFilter`); missing/invalid tokens return `403`
      (`ProblemDetail` for API) (ADR-0024).
- [x] Strict owner isolation: all project/board/task/workflow-state reads, writes, counts, locks, updates, and
      deletes resolve the owner-scoped project first; cross-owner and cross-project ids return `404`; `ADMIN`
      manages accounts only (ADR-0026).
- [x] `V8__add_user_accounts_and_email.sql`: required case-insensitively unique `email`, disabled legacy
      `'!'` local-user rows, and case-insensitive unique indexes on `username`/`email`.
- [x] Shared navbar shows the signed-in profile, Account link, admin Users link, and a POST logout form; page
      and API authentication failures are routed separately (pages redirect to `/login`, `/api/**` returns
      `401`/`403` `ProblemDetail`).
- [x] Tests: model/repository/service security and account tests, `InitialAdminBootstrapTest`,
      `AuthPageControllerTest`, `AccountPageControllerTest`, `AdminPageControllerTest`, and full-context
      `SecurityIntegrationTest` covering login/logout, CSRF, account management, and owner isolation.
- [x] Documentation aligned: ADR-0024/0025/0026, ADR annotations, architecture overview, ERD, development/DoD
      guides, `AGENTS.md`, `README.md`, and skills.
- [x] Gate: `./scripts/verify-architecture.sh` and `./gradlew check` green.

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
`V1`–`V9`. `contextLoads` runs under `@ActiveProfiles("test")`, so tests never touch `kanban_db`.

### Phase 2 — Backend

Absorbs the former Phase 3 (model), Phase 4 (repository), and Phase 5 (service) into one backend phase. It
contains no page templates or REST controllers; those are Phases 3 and 4. Issue #5 adds the workflow-state,
ticket-key, and user-reference/ticket-metadata evolution described above; issue #6 adds account management,
credentials projection, and strictly owner-scoped repositories (broadened to owner/member/`ADMIN` access in issue #7); issue #7 adds `PROJECT_MANAGER`, `project_members`,
role/membership access policy, and role-gated UI.

- [x] `model.Project`, `model.Task`, `model.User`, and `model.WorkflowState` JPA entities with explicit column
      mappings; enums `Priority`, `TaskType`, `UserRole`.
- [x] `AppConfig` with the `Clock` bean; `CurrentUserProvider` port with `SecurityCurrentUserProvider` backed by
      the authenticated `KanbanUserDetails` principal (ADR-0024, ADR-0026).
- [x] Repositories: accessible-scoped `ProjectRepository` (owner/member/`ADMIN`), project-scoped
      `TaskRepository`/`WorkflowStateRepository`/`ProjectMemberRepository`, `UserRepository` with account writes
      and the narrow `UserCredentials` projection, ordered JPQL, `nextPosition`, grouped project counts,
      `deleteByProjectId`, and pessimistic accessible project locking.
- [x] `ProjectService`, `TaskService`, `ProjectMemberService`, `UserService`, `AccountService`,
      `ProjectAccessPolicy`, request/response DTOs, exceptions, and owner/reporter resolution through
      `CurrentUserProvider`; RBAC/membership rules, account rules, and initial-admin provisioning
      (ADR-0024, ADR-0025); `InitialAdminBootstrap` and `AdminBootstrapProperties` in `config`.
- [x] Model unit tests, persistence tests against `kanban_test` with `AccountFixture`-seeded BCrypt accounts,
      Mockito service tests, account/bootstrap tests, and ticket-number concurrency coverage.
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
- [x] `projects.html`, `board.html`, `login.html`, `register.html`, `account.html`, `admin-users.html` with the
      `header`, `project-card`, `project-modal`, `workflow-state-builder`, `task-card`, and `task-modal`
      fragments, plus `error/400`, `error/403`, `error/404`, and `error/409`.
- [x] Project workflow state builder (add/reorder/remove state rows with preset datalist) and dynamic board
      columns from `BoardResponse.columns`; task cards show ticket key, type, priority, title, description
      preview, assignee, story points, and updated date; task modals capture type, story points, assignee, tester
      and prefill edit fields through `app.js`.
- [x] Vendored Bootstrap 5.3.9 under `static/vendor/bootstrap/` with a `VERSION`/checksum manifest and its MIT
      licence; `static/css/app.css` owns the custom visual system, scrollable modals, board viewport, badges,
      state builder, and drag-and-drop states; `static/js/app.js` handles modal auto-open, edit-modal prefilling,
      delete confirmation, the project state builder, and drag-and-drop form submission. No CDN.
- [x] Authentication and account pages: `/login` (username or email, CSRF-protected form login), `/register`
      (self-registration), `/account` (update email, change password with current-password verification), and
      `/admin/users` (list accounts, enable/disable, change role, guardrails); shared navbar shows the signed-in
      profile, Account/Admin links, and a POST logout form.
- [x] `PageExceptionHandler` scoped with `assignableTypes` and ordered first, so page failures render HTML
      while the REST advice keeps `ProblemDetail`; it also maps account/forbidden/duplicate exceptions.
- [x] MockMvc page tests: renders, redirects, validation re-render with modal flags, state-builder fields,
      metadata fields, auth/account/admin flows, 400/403/404/409 pages, HTML escaping, and locally served
      Bootstrap assets.
- [x] Architecture guard rejects CDN references in templates, credential access in controllers/DTOs, and
      `SecurityContextHolder` reads outside `config`.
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
- [x] Security integration over `/api/**`: every endpoint requires an authenticated session, unauthenticated
      requests return `401` `ProblemDetail`, denied/CSRF-invalid mutations return `403` `ProblemDetail`, and
      mutating requests must echo the `XSRF-TOKEN` cookie in `X-XSRF-TOKEN` (ADR-0024).
- [x] `201` with `Location` and `{ "id": … }` on create, `204` on delete, `200` on reads and updates.
- [x] MockMvc slice tests with mocked services/mock authentication plus full-path tests over the real service
      layer, repositories, Flyway schema, and `AccountFixture`-seeded BCrypt accounts.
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

- Spring Security 7 session authentication is enabled. Users register (`/register`), sign in at `/login` with
  username **or** email (case-insensitive), and are stored with BCrypt-only password hashes; HTML forms and
  `/api/v1` mutations are CSRF-protected. The signed-in profile, Account link, admin Users link (for `ADMIN`),
  and a POST logout form appear in the shared navbar.
- Every project belongs to its owner (`projects.owner_id`, resolved from the authenticated principal). Access
  is granted to the owner, explicit `project_members`, and global `ADMIN`: inaccessible ids behave as missing
  (`404`), while accessible-but-forbidden actions return `403` (ADR-0027). `ADMIN` and `PROJECT_MANAGER`
  create/update/delete projects (a project manager must own or belong to the project); regular `USER` accounts
  can work with accessible projects but cannot modify them, and may modify only tickets they reported.
  Assignment targets must be existing active accounts with project access; only `ADMIN`/`PROJECT_MANAGER` may
  target an active outsider, which auto-adds that account as a project member. Unassignment never removes
  membership.
- Self-service `/account` lets a user update email and change password (verifying the current password and
  revoking all sessions). Page-only `/admin/users` lets an `ADMIN` enable/disable accounts and change roles
  between `USER`, `PROJECT_MANAGER`, and `ADMIN` with self/last-admin guardrails; there is no hard delete and
  admins never set passwords. Project owners/admins/accessible project managers manage members through the
  board Members modal or the `/api/v1/projects/{p}/members` routes; member removal remains allowed when project
  tickets still reference the account, with a referenced-ticket warning in the modal. The first `ADMIN` is
  provisioned at startup from `KANBAN_ADMIN_*` configuration only when no admin exists.
- One project owns exactly one board. A board is a projection of that project's tasks grouped by its ordered
  `workflow_states` rows; there is no board table or entity.
- Every project has at least one workflow state. New projects start with the seven predefined states
  (`Backlog`, `To Do`, `In Progress`, `Review`, `Verification`, `Blocked`, `Done`) unless the create request
  supplies its own ordered list; states can be added, renamed, reordered, and removed when empty on project
  update.
- Tasks have a human-readable ticket key derived from the project prefix and a project-local sequential number,
  a required type and priority, optional story points, and optional assignee/tester references; the reporter is
  resolved from the authenticated user.
- New tasks append to the end of the project's first workflow column and move between columns through an
  explicit state sub-resource carrying a state id; moving across columns appends to the destination. Tasks can
  also be reordered within their column via drag-and-drop, Move up/down buttons, or the position sub-resource.
- The board exposes **Edit workflow** in place, reusing the project edit modal and update validation, without
  leaving the board; project prefixes remain immutable.
- The MVP ships a server-rendered Thymeleaf UI **and** a JSON REST API. Both call the same services. The UI
  uses a project-owned `kb-*` visual system; the board is viewport-pinned with horizontal scrolling and the
  project modals scroll internally.
- Priority filtering, OAuth2/LDAP, password reset/email verification, REST account/admin endpoints, and
  changing a project prefix after creation are post-MVP.

## 2. Domain model (JPA entities)

### Project

| Attribute | Type | Rules |
|---|---|---|
| `id` | `UUID` | Assigned by Hibernate (`@GeneratedValue(strategy = GenerationType.UUID)`) |
| `ownerId` | `UUID` | Immutable; the user who owns the project; set from `CurrentUserProvider` on creation |
| `projectPrefix` | `String` | Required on create; normalized uppercase; 2–10 letters/digits matching `^[A-Z][A-Z0-9]{1,9}$`; unique across projects; immutable after creation |
| `ticketCounter` | `long` | Last allocated project-local ticket number; starts at 0 and increments under the project row lock |
| `name` | `String` | Trimmed, non-empty, at most 120 chars; duplicates allowed |
| `description` | `String` | Optional; at most 2000 chars (`Project.MAX_DESCRIPTION_LENGTH`) |
| `createdAt` | `Instant` | Set on creation |
| `updatedAt` | `Instant` | Set on creation and on update |

### WorkflowState

`WorkflowState` is a per-project JPA entity, not a Java enum. Each row is one ordered board column. A project
has at most `WorkflowState.MAX_STATES_PER_PROJECT` (20) states.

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
| `description` | `String` | Optional; at most 2000 chars (`Task.MAX_DESCRIPTION_LENGTH`) |
| `type` | `TaskType` | Required, default `TASK` on create; null on update leaves it unchanged |
| `storyPoints` | `Integer` | Optional; zero or more when present; null on update clears it |
| `stateId` | `UUID` | Required; references a `workflow_states` row belonging to the task's project |
| `priority` | `Priority` | Required, default `MEDIUM` on create; null on update leaves it unchanged |
| `position` | `int` | `>= 0`, ordering within a project + state column; append-to-end on create/move; reorder normalizes the column to `0..n-1` |
| `assigneeId` | `UUID` | Optional; must reference an existing active `users` row and satisfy the project assignment policy; null on update clears it without changing membership |
| `reporterId` | `UUID` | Required; immutable; resolved from `CurrentUserProvider` on create |
| `testerId` | `UUID` | Optional; must reference an existing active `users` row and satisfy the project assignment policy; null on update clears it without changing membership |
| `createdAt` | `Instant` | Set on creation |
| `updatedAt` | `Instant` | Set on every mutation |

### User (account)

`User` maps the `users` table for authentication, account management, the read-only ticket directory, and
ticket references (ADR-0021, ADR-0024). Accounts are created by self-registration, the initial-admin bootstrap,
or admin status/role changes; `User` has no password-hash accessor, and `UserRepository.UserCredentials` is the
narrow projection used only for authentication and current-password verification.

| Attribute | Type | Rules |
|---|---|---|
| `id` | `UUID` | Hibernate-generated UUID |
| `username` | `String` | Trimmed 3–30 chars `[A-Za-z0-9._-]+`; unique case-insensitively; login identifier and directory display name |
| `email` | `String` | Trimmed lower-case valid address, at most 254 chars; unique case-insensitively; alternate login |
| `passwordHash` | `String` | BCrypt-encoded hash only, mapped for validation with no accessor; never leaves persistence/auth code |
| `role` | `UserRole` | `USER`, `PROJECT_MANAGER`, or `ADMIN`; established users register as `USER`; `ADMIN` has global project/ticket/member access and manages accounts; `PROJECT_MANAGER` manages accessible projects (ADR-0027) |
| `enabled` | `boolean` | Disabled accounts cannot sign in; status/role/password changes revoke all sessions |
| `createdAt` / `updatedAt` | `Instant` | Entity-owned timestamps |

### Enums

```java
public enum Priority { LOW, MEDIUM, HIGH, URGENT }

public enum TaskType { EPIC, STORY, TASK, BUG, ENHANCEMENT, SUB_TASK }

public enum UserRole { USER, PROJECT_MANAGER, ADMIN }
```

`WorkflowState` is an entity/table, not an enum. `Priority`, `TaskType`, and `UserRole` (`USER`,
`PROJECT_MANAGER`, `ADMIN`) are stored by enum name
(`EnumType.STRING` / DB check), never ordinals. `Priority` never participates in ordering or filtering.

Invariants:

1. A project name is non-null, trimmed, non-empty, at most `Project.MAX_NAME_LENGTH` (120) characters; duplicate
   project names are allowed. Project descriptions are optional and at most `Project.MAX_DESCRIPTION_LENGTH`
   (2000) characters.
2. A project prefix is required on create, normalized uppercase, matches `^[A-Z][A-Z0-9]{1,9}$`, is unique
   across projects, and cannot be changed by update.
3. A project always has at least one workflow state and at most `WorkflowState.MAX_STATES_PER_PROJECT` (20).
   Default create states are `Backlog`, `To Do`, `In Progress`, `Review`, `Verification`, `Blocked`, `Done` in
   order. State names are trimmed, non-empty, at most `WorkflowState.MAX_NAME_LENGTH` (80) chars, and unique per
   project case-insensitively. Positions are normalized to `0..n-1`.
4. An existing workflow state omitted from a project update is removed only when no task references it; an
   in-use state produces a conflict (409 on the API, a field error on the page).
5. A task title is non-null, trimmed, non-empty, at most `Task.MAX_TITLE_LENGTH` (150) chars. Task descriptions
   are optional and at most `Task.MAX_DESCRIPTION_LENGTH` (2000) chars.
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
10. `storyPoints` is optional and `>= 0`. `assigneeId` and `testerId` are optional existing active user ids;
    null clears them on update without changing membership. A missing or disabled user id is a validation
    failure (400). Accounts with existing project access (owner, global `ADMIN`, explicit member) are always
    eligible targets; regular members targeting an outsider get a 400 field error, while `ADMIN`/`PROJECT_MANAGER`
    targeting an active outsider auto-add one explicit `project_members` row.
11. `reporterId` is required, resolved from `CurrentUserProvider` at creation, and never accepted from a
    request DTO or changed afterwards.
12. `createdAt` and `updatedAt` are set by the entity: constructors use `Instant.now()` and `touch()` refreshes
    `updatedAt` on mutation (ADR-0017). `Project.nextTicketNumber()` increments the counter.
13. A project has exactly one owner; a user may own zero or many projects. Tasks inherit project access
    through their project and have no `owner_id`; project access is the owner + explicit `project_members` +
    global `ADMIN`. Only `ADMIN`/`PROJECT_MANAGER` create/update/delete projects; `USER` accounts modify only
    tickets they reported. Member removal stays allowed when project tickets reference the member (with a
    referenced-ticket warning in the Members modal); ticket references remain intact (ADR-0027).
14. Accounts have a unique case-insensitive username (3–30 chars `[A-Za-z0-9._-]+`) and email (trimmed
    lower-case, ≤254); passwords are at least 15 characters, at most 72 UTF-8 bytes, and rejected when they
    match `src/main/resources/common-passwords.txt`; they are stored only as BCrypt hashes. Registration creates
    enabled `USER` accounts; disabled accounts cannot sign in.
15. Session status, role, and password changes revoke all sessions for the target account. Self-service email
    and password changes require an authenticated session; password changes verify the current password.
    Admins cannot disable/demote themselves or the last active `ADMIN`, cannot set passwords, and cannot
    hard-delete accounts.
16. Registration is public and creates `USER` accounts only. The initial `ADMIN` is provisioned from
    `KANBAN_ADMIN_*` configuration only when no `ADMIN` exists; missing/invalid configuration fails startup,
    and existing admins make the bootstrap a no-op (ADR-0025).
17. Project, board, task, workflow-state, and membership access uses the owner/member/`ADMIN` policy:
    inaccessible ids behave as missing (`404`) on both surfaces; accessible-but-forbidden actions return `403`;
    `PROJECT_MANAGER` access stays scoped to owned/member projects. Owner and reporter are resolved from
    `CurrentUserProvider`; request bodies never carry `ownerId`, `reporterId`, or roles (ADR-0026, ADR-0027).

The `users`, `projects`, `workflow_states`, `tasks`, and `project_members` schema through `V9`, Spring Security
session authentication, accessible-scoped repositories/services, RBAC/membership rules, and page-only account
management are implemented
(ADR-0024, ADR-0025, ADR-0026). Never accept `owner_id` or `reporterId` from a request DTO; resolve them through
`CurrentUserProvider`. Never expose `password_hash` outside model/repository authentication and
password-verification code (ADR-0021, ADR-0024).

## 3. Services

Fourteen project/task/user methods across three services plus eight account-management methods and five
membership methods:

| Service method | Input | Result | Depends on |
|---|---|---|---|
| `ProjectService.createProject` | `ProjectRequest` | `CreatedResponse` | `ProjectRepository`, `WorkflowStateRepository`, `CurrentUserProvider` |
| `ProjectService.getProject` | `projectId` | `ProjectResponse` | `ProjectRepository`, `WorkflowStateRepository`, `CurrentUserProvider` |
| `ProjectService.updateProject` | `projectId`, `ProjectRequest` | `ProjectResponse` | `ProjectRepository`, `TaskRepository`, `WorkflowStateRepository`, `CurrentUserProvider` |
| `ProjectService.deleteProject` | `projectId` | void | `ProjectRepository`, `TaskRepository`, `WorkflowStateRepository`, `ProjectMemberRepository`, `CurrentUserProvider` |
| `ProjectService.listProjects` | — | `List<ProjectSummaryResponse>` | `ProjectRepository`, `TaskRepository`, `CurrentUserProvider` |
| `TaskService.createTask` | `projectId`, `TaskRequest` | `CreatedResponse` | `ProjectRepository`, `TaskRepository`, `WorkflowStateRepository`, `UserRepository`, `CurrentUserProvider` |
| `TaskService.getTask` | `projectId`, `taskId` | `TaskResponse` | `TaskRepository`, `ProjectRepository`, `WorkflowStateRepository`, `CurrentUserProvider` |
| `TaskService.listTasks` | `projectId` | `List<TaskResponse>` | `TaskRepository`, `ProjectRepository`, `WorkflowStateRepository`, `CurrentUserProvider` |
| `TaskService.updateTask` | `projectId`, `taskId`, `TaskRequest` | `TaskResponse` | `TaskRepository`, `ProjectRepository`, `WorkflowStateRepository`, `UserRepository`, `CurrentUserProvider` |
| `TaskService.deleteTask` | `projectId`, `taskId` | void | `TaskRepository`, `ProjectRepository`, `CurrentUserProvider` |
| `TaskService.moveTask` | `projectId`, `taskId`, `MoveTaskRequest` | `TaskResponse` | `TaskRepository`, `ProjectRepository`, `WorkflowStateRepository`, `CurrentUserProvider` |
| `TaskService.reorderTask` | `projectId`, `taskId`, `ReorderTaskRequest` | `TaskResponse` | `TaskRepository`, `ProjectRepository`, `WorkflowStateRepository`, `CurrentUserProvider` |
| `TaskService.getBoard` | `projectId` | `BoardResponse` | `ProjectRepository`, `WorkflowStateRepository`, `TaskRepository`, `CurrentUserProvider` |
| `UserService.listUsers` | — | `List<UserSummaryResponse>` | `UserRepository` |
| `ProjectMemberService.listMembers` | `projectId` | `List<ProjectMemberResponse>` | `ProjectAccessPolicy`, `ProjectMemberRepository`, `UserRepository` |
| `ProjectMemberService.canManageMembers` | `projectId` | `boolean` | `ProjectAccessPolicy` |
| `ProjectMemberService.listAddableUsers` | `projectId` | `List<UserSummaryResponse>` | `ProjectAccessPolicy`, `ProjectMemberRepository`, `UserRepository` |
| `ProjectMemberService.listAssignableUsers` | `projectId` | `List<UserSummaryResponse>` | `ProjectAccessPolicy`, `ProjectMemberRepository`, `UserRepository` |
| `ProjectMemberService.canAssignOutsideProjectMembers` | `projectId` | `boolean` | `ProjectAccessPolicy` |
| `ProjectMemberService.countMemberTicketReferences` | `projectId` | `Map<UUID, Long>` | `ProjectAccessPolicy`, `ProjectMemberRepository`, `TaskRepository` |
| `ProjectMemberService.addMember` | `projectId`, `AddProjectMemberRequest` | `ProjectMemberResponse` | `ProjectAccessPolicy`, `ProjectMemberRepository`, `UserRepository` |
| `ProjectMemberService.removeMember` | `projectId`, `userId` | void | `ProjectAccessPolicy`, `ProjectMemberRepository` |
| `AccountService.register` | `RegisterRequest` | `AccountResponse` | `UserRepository`, `PasswordEncoder` |
| `AccountService.currentAccount` | — | `AccountResponse` | `UserRepository`, `CurrentUserProvider` |
| `AccountService.updateEmail` | `UpdateEmailRequest` | `AccountResponse` | `UserRepository`, `CurrentUserProvider` |
| `AccountService.changePassword` | `ChangePasswordRequest` | void | `UserRepository`, `CurrentUserProvider`, `PasswordEncoder`, `SessionRevocation` |
| `AccountService.listAccounts` | — | `List<AccountResponse>` | `UserRepository`, `CurrentUserProvider` |
| `AccountService.changeEnabled` | `accountId`, `enabled` | `AccountResponse` | `UserRepository`, `CurrentUserProvider`, `SessionRevocation` |
| `AccountService.changeRole` | `accountId`, `role` | `AccountResponse` | `UserRepository`, `CurrentUserProvider`, `SessionRevocation` |
| `AccountService.provisionInitialAdmin` | `InitialAdminRequest` | boolean | `UserRepository`, `ProjectRepository`, `PasswordEncoder` |

### Behaviors

- Services accept request DTOs and return response DTOs; entities never leave the service layer.
  `ProjectService` owns project transactions; its package-private `WorkflowStateReconciler` handles workflow-state
  create-name validation and update plan/apply within the caller's transaction.
- `createProject` validates and normalizes the prefix and name (including the `MAX_NAME_LENGTH` limit),
  validates the optional description (`MAX_DESCRIPTION_LENGTH`), rejects a duplicate prefix with
  `ProjectPrefixAlreadyUsedException`, resolves the owner from `CurrentUserProvider`, saves the project, then
  creates either the requested ordered workflow states or the seven defaults from `WorkflowStateDefaults.NAMES`
  (the same public constant seeds the create-project page form, so defaults cannot drift). The pre-check is a
  fast path: if a concurrent create still violates `uq_projects_project_prefix` on `saveAndFlush`, that
  violation is translated to `ProjectPrefixAlreadyUsedException` (409); unrelated integrity failures stay server
  errors. Create requests carry state names only; non-null state ids, duplicate names, blank names, null entries,
  an empty list, or more than `WorkflowState.MAX_STATES_PER_PROJECT` states are `InvalidRequestException` (400).
  Only `ADMIN` and `PROJECT_MANAGER` accounts may create projects.
- `getProject`, `updateProject`, `deleteProject`, and `listProjects` resolve the caller through
  `ProjectAccessPolicy`: inaccessible project ids behave as missing (`ProjectNotFoundException` → 404);
  accessible `USER` update/delete attempts return `ForbiddenOperationException` (403); `ADMIN` lists all
  projects and others list owned/member projects via `findAccessibleOrderedByUser`; counts use
  `TaskRepository.countByProjectIds`. Membership management is implemented by `ProjectMemberService`:
  `listMembers` (accessible project), `canManageMembers`, `listAddableUsers` (active accounts excluding owner
  and existing members; manager-only), `listAssignableUsers` (active accounts with project access for regular
  members; all active accounts for `ADMIN`/`PROJECT_MANAGER`), `canAssignOutsideProjectMembers` (true only for
  `ADMIN`/`PROJECT_MANAGER`), `countMemberTicketReferences` (distinct project tickets referencing each explicit
  member as reporter, assignee, or tester), `addMember` (validates required/non-owner/existing/non-duplicate
  user id → 400), and `removeMember` (missing membership → 404; referenced tickets remain intact).
  `updateProject` validates the name (including the `MAX_NAME_LENGTH`
  limit) and description (`MAX_DESCRIPTION_LENGTH`), ignores any prefix (immutable), and applies
  `project.touch()`/save. If `workflowStates` is null,
  existing states are untouched. Otherwise a package-private `WorkflowStateReconciler` plans the whole ordered
  list first: it must contain at least one and at most `WorkflowState.MAX_STATES_PER_PROJECT` states; entries
  with an id must exist in this owner's project (rename/reorder), entries without an id add states, omitted
  existing states are removed only when task-free. Removing an in-use state throws
  `WorkflowStateInUseException` (409). Positions are normalized to `0..n-1`; renames use temporary names before
  flushing so swaps/reuse cannot trip the case-insensitive unique index mid-flush. `ProjectService` stays the
  orchestrator and transaction owner; the reconciler holds the state validation/plan/apply logic and is
  unit-tested on its own.
- `deleteProject` resolves the accessible project, checks project-management permission, deletes the
  project's tasks, workflow states, project members, then the project, all in one `@Transactional` method. The
  project list exposes the task count; the UI confirms with it, and API clients use it as they see fit.
- `listProjects` loads all projects for `ADMIN` or accessible projects for others ordered by name and joins
  task counts from `countByProjectIds(projectIds)`.
- `createTask` resolves and locks the accessible project row (`ProjectAccessPolicy.lockAccessibleProject`,
  pessimistic write), resolves the first workflow state by position, validates title/story points and both
  assignment targets through `reconcileAssignment` (existing active accounts; regular members restricted to
  project-accessible accounts; manager/admin outsider targets auto-added as one membership row), applies
  defaults (`MEDIUM`, `TASK`), resolves the reporter from `CurrentUserProvider`, computes
  `nextPosition(projectId, initialState.id)`, increments the project ticket counter (`nextTicketNumber()`), and
  saves the task. The same project row lock also serializes move and reorder position reads (ADR-0023).
  Missing/inaccessible project → 404; no states for the project is an `IllegalStateException` (data invariant
  violation).
- All task reads/updates/deletes/moves/reorders/board reads resolve the accessible project first, then use
  project-scoped task/state lookups; inaccessible, cross-project, or missing ids throw the corresponding
  not-found exception (404). Ticket mutations call `ProjectAccessPolicy.requireCanModifyTicket`: `ADMIN` and
  `PROJECT_MANAGER` may modify any accessible ticket, while `USER` accounts must be the ticket reporter (403). `updateTask` changes title, description, priority (when non-null), type (when
  non-null), story points (including clearing), assignee and tester (including clearing; cleared references
  never remove membership), and returns the current state name. Both create and update validate assignment
  targets through `reconcileAssignment`, which auto-adds outsider memberships only for `ADMIN`/`PROJECT_MANAGER`.
  The update API requires a priority and treats null type as unchanged. It never changes state, position, or
  reporter.
- `moveTask` locks the accessible project row (`ProjectAccessPolicy.lockAccessibleProject`, pessimistic write)
  before loading the task so concurrent moves read distinct next positions, resolves the target `stateId` project-scoped, and
  appends to that column. A missing/foreign state throws `WorkflowStateNotFoundException` (404). Same-state moves
  no-op and do not touch `updatedAt`. Otherwise it reads `nextPosition(projectId, targetStateId)` before
  mutating the task's state/position/timestamp, because a JPQL read auto-flushes pending changes. Cross-column
  moves always append to the end of the target column.
- `reorderTask` locks the accessible project row (`ProjectAccessPolicy.lockAccessibleProject`, pessimistic
  write) before loading the task so concurrent reorders cannot overwrite one another, loads the task and its current state
  project-scoped, reads the column through
  `findAllForProjectState(projectId, stateId)` ordered by `position ASC, id ASC`, validates `position` against
  the column bounds (`InvalidRequestException` → 400), returns the current representation without touching
  timestamps when the index is unchanged, and otherwise removes/reinserts the task at the requested final
  index and normalizes positions to `0..n-1`. Only the moved task and tasks whose position changed are touched
  and saved. Missing/cross-project task/state ids are `404`.
- `getBoard` loads the accessible project, ordered workflow states, and project tasks ordered by position,
  then groups tasks into ordered `BoardColumnResponse` entries with state id/name/position and task responses.
  Missing/inaccessible project → 404. `listTasks` loads the accessible project (404 if missing), resolves state
  names, and returns the project's tasks ordered by position.
- `listUsers` returns `UserSummaryResponse(id, username)` ordered by `LOWER(username), username`; no mutation
  methods exist. Only `{id, username}` ever crosses the HTTP boundary for users.
- `AccountService.register` validates username/email/password, rejects duplicate username or email with
  `DuplicateAccountException` (409), BCrypt-encodes the password, and saves an enabled `USER` account.
  `currentAccount` returns the signed-in account's `AccountResponse` (never credentials). `updateEmail`
  normalizes/lower-cases the new email and rejects duplicates. `changePassword` verifies the current password
  through `UserRepository.UserCredentials`, validates the new password, encodes and saves it, then revokes all
  sessions via `SessionRevocation`.
- `AccountService.listAccounts`, `changeEnabled`, and `changeRole` are admin-only: the service checks
  `CurrentUserProvider` plus `ADMIN`, rejects self-disable/self-role-change and disabling/demoting the last
  active `ADMIN` with `ForbiddenOperationException` (403), saves the change, and revokes the target's sessions.
  There is no hard delete and no admin-set password.
- `AccountService.provisionInitialAdmin` is called by `InitialAdminBootstrap`: when an `ADMIN` already exists it
  returns false without validating the request; otherwise it validates the configured username/email/password,
  saves an enabled BCrypt `ADMIN`, and adopts legacy `'!'`-hash local-user projects onto that admin. Missing or
  invalid configuration fails startup (ADR-0025).

## 4. Database schema (V1–V9)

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
| `V8__add_user_accounts_and_email.sql` | Adds required `users.email` (back-filled `user-<uuid>@legacy.invalid`), disables legacy `'!'` password rows, adds non-blank email check and case-insensitive unique indexes on `lower(username)` and `lower(email)` (ADR-0024, ADR-0025) |

Current schema highlights:

```sql
-- users (post-V8)
id UUID PRIMARY KEY,
username VARCHAR(120) NOT NULL UNIQUE CHECK (btrim(username) <> ''),
email VARCHAR(254) NOT NULL CHECK (btrim(email) <> ''),
password_hash VARCHAR(255) NOT NULL CHECK (btrim(password_hash) <> ''),
role VARCHAR(30) NOT NULL DEFAULT 'USER'
    CHECK (role IN ('USER', 'PROJECT_MANAGER', 'ADMIN')),
enabled BOOLEAN NOT NULL DEFAULT TRUE,
created_at TIMESTAMPTZ NOT NULL,
updated_at TIMESTAMPTZ NOT NULL,
-- plus unique indexes on (lower(username)) and (lower(email))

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

-- project_members (V9)
id UUID PRIMARY KEY,
project_id UUID NOT NULL REFERENCES projects(id) ON DELETE RESTRICT,
user_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
created_at TIMESTAMPTZ NOT NULL,
CONSTRAINT uq_project_members_project_user UNIQUE (project_id, user_id)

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
- `users` stores BCrypt-encoded hashes only; the `password_hash` column has no entity accessor, is read only
  through `UserRepository.UserCredentials` for authentication and current-password verification, and never
  leaves persistence/auth code. `email` and `username` are unique case-insensitively through lower-case
  indexes; legacy `'!'` local-user rows are disabled by `V8` and their projects can be adopted by the first
  provisioned admin (ADR-0024, ADR-0025).
- There is no production seed migration for accounts. `InitialAdminBootstrap` provisions the first `ADMIN`
  from `KANBAN_ADMIN_*` configuration only when no `ADMIN` exists; the test profile disables the bootstrap
  while `AccountFixture` seeds BCrypt-hashed test accounts (ADR-0025).

## 5. Web UI (Thymeleaf)

Server-rendered HTML in `controller` (`@Controller` classes). Mutations use POST-redirect-GET because HTML
forms cannot send `PUT` or `DELETE`; the JSON API keeps the full verb set.

### Pages and templates

```
templates/
├── login.html                     # public sign-in form (username or email)
├── register.html                  # public self-registration form
├── account.html                   # self-service email + password forms
├── admin-users.html               # admin account list, status and role forms
├── projects.html                  # all projects + create/edit project modals
├── board.html                     # one project board with ordered workflow columns
├── fragments/
│   ├── header.html                # head/nav/scripts; profile, Account/Admin links, POST logout, Bootstrap + app.js
│   ├── project-card.html          # prefix, name, description, count, updated, actions
│   ├── project-modal.html         # scrollable create/edit project modals + workflow state builder
│   ├── workflow-state-builder.html # shared datalist and state-row template
│   ├── task-card.html             # ticket key, type, priority, title, assignee, story points, DnD/move/reorder/edit/delete
│   └── task-modal.html            # create/edit task with type, story points, assignee, tester
└── error/
    ├── 400.html
    ├── 403.html
    ├── 404.html
    └── 409.html
```

- `/login` is public and posts to Spring Security's `POST /login` (session login) with a hidden `_csrf`
  token; `/register` is public and posts to `AuthPageController`. `/account`, `/admin/users`, and every
  project/board route require an authenticated session; `/admin/**` requires `ROLE_ADMIN`.
- `header.html` shows the signed-in username, Account link, admin Users link for `ADMIN`, and a POST logout
  form carrying `_csrf`; it never renders credentials.
- `account.html` offers the self-service email form and password-change form (current password, new password);
  `admin-users.html` lists accounts and offers enable/disable and role forms with guardrail errors shown.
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
| GET | `/login` | — (public) | `login` view; authenticated users redirect to `/projects` |
| POST | `/login` | Spring Security filter chain | session login by username or email, redirect to `/projects` or `/login?error` |
| POST | `/logout` | Spring Security filter chain | invalidate session/delete cookies, redirect to `/login?logout` (never GET) |
| GET | `/register` | — (public) | `register` view |
| POST | `/register` | `AccountService.register` | redirect to `/login?registered` or re-render with errors |
| GET | `/account` | `AccountService.currentAccount` | `account` view |
| POST | `/account/email` | `AccountService.updateEmail` | redirect to `/account?updated` or re-render with errors |
| POST | `/account/password` | `AccountService.changePassword` | redirect to `/login?passwordChanged` (all sessions revoked) or re-render with errors |
| GET | `/admin/users` | `AccountService.listAccounts` | `admin-users` view (requires `ROLE_ADMIN`) |
| POST | `/admin/users/{accountId}/status` | `AccountService.changeEnabled` | redirect to `/admin/users` |
| POST | `/admin/users/{accountId}/role` | `AccountService.changeRole` | redirect to `/admin/users` |
| GET | `/` | — | redirect to `/projects` |
| GET | `/projects` (optional `?edit={projectId}`) | `listProjects`, plus `getProject` when editing | `projects` view with edit modal data |
| POST | `/projects` | `createProject` | redirect to `/projects` |
| POST | `/projects/{projectId}` | `updateProject` | redirect to `/projects` |
| POST | `/projects/{projectId}/delete` | `deleteProject` | redirect to `/projects` |
| GET | `/projects/{projectId}/board` | `getBoard` + `getProject` + `listUsers` for display names + `ProjectMemberService` for pickers/members/edit modal | `board` view |
| POST | `/projects/{projectId}/board/edit` | `updateProject` | redirect to the board |
| POST | `/projects/{projectId}/tasks` | `createTask` | redirect to the board |
| POST | `/projects/{projectId}/tasks/{taskId}` | `updateTask` | redirect to the board |
| POST | `/projects/{projectId}/tasks/{taskId}/state` | `moveTask` | redirect to the board |
| POST | `/projects/{projectId}/tasks/{taskId}/position` | `reorderTask` | redirect to the board |
| POST | `/projects/{projectId}/tasks/{taskId}/delete` | `deleteTask` | redirect to the board |

Every task route includes the project id and resolves the accessible project first. Never build a task-only
URL. Every HTML mutation form (including logout, account, admin, and register forms) carries the hidden `_csrf`
token. Unauthenticated page requests redirect to `/login`; non-admin `/admin/**` access renders `error/403`.

### Form DTOs (`dto`)

```java
public record RegisterForm(@NotBlank @Size(min = 3, max = 30)
                           @Pattern(regexp = "[A-Za-z0-9._-]+") String username,
                           @NotBlank @Email @Size(max = 254) String email,
                           @NotBlank @Size(min = 15, max = 72) String password,
                           @NotBlank String confirmPassword) {}

public record EmailForm(@NotBlank @Email @Size(max = 254) String email) {}

public record ChangePasswordForm(@NotBlank String currentPassword,
                                 @NotBlank @Size(min = 15, max = 72) String newPassword,
                                 @NotBlank String confirmPassword) {}

public record AccountStatusForm(@NotNull Boolean enabled) {}

public record AccountRoleForm(@NotNull UserRole role) {}

public record ProjectForm(@NotBlank @Size(max = 120) String name,
                          @Size(max = 2000) String description,
                          @NotBlank @Size(min = 2, max = 10)
                          @Pattern(regexp = "[A-Za-z][A-Za-z0-9]{1,9}") String projectPrefix,
                          @NotEmpty @Size(max = 20) List<@NotBlank @Size(max = 80) String> workflowStateNames) {}

public record ProjectEditForm(@NotBlank @Size(max = 120) String name,
                              @Size(max = 2000) String description,
                              String projectPrefix,
                              @Valid @NotEmpty @Size(max = 20) List<WorkflowStateRow> states) {
    public record WorkflowStateRow(String id, @NotBlank @Size(max = 80) String name) {}
}

public record TaskForm(@NotBlank @Size(max = 150) String title,
                       @Size(max = 2000) String description,
                       @NotNull Priority priority, TaskType type,
                       @Min(0) Integer storyPoints, UUID assigneeId, UUID testerId) {}

public record MoveTaskForm(@NotNull UUID stateId) {}

public record ReorderTaskForm(@NotNull @Min(0) Integer position) {}
```

- `@Valid @ModelAttribute` plus `BindingResult`; on failure re-render the page with the modal open and the
  entered values preserved (`th:field`).
- `description` is optional and at most 2000 characters. `storyPoints` is optional and non-negative;
  assignee/tester are optional selects populated from `assignableUsers` (regular members see project-accessible
  active accounts; `ADMIN`/`PROJECT_MANAGER` see all active accounts and the auto-membership hint), while
  `userNames` resolves display names. Project and task forms render description
  validation errors and use a `maxlength="2000"` hint; page forms reject more than 20 workflow states.
- Registration validates confirmation equality in the controller and maps duplicate accounts to field/global
  errors; account email/password forms verify current password and map forbidden/duplicate errors. Admin
  status/role forms map self/last-admin guardrail failures to admin errors and invalid values are rejected.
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
  (`List<UserSummaryResponse>`), `userNames` (`Map<UUID, String>`), `assignableUsers`
  (`List<UserSummaryResponse>`), `canAssignOutsideProjectMembers`, `priorities`, `types`, task modal state
  (`openTaskModal`, `editingTaskId`), and member modal data (`members`, `canManageMembers`, `addableMembers`,
  `memberTicketReferences`).
- `account` view: `AccountResponse`, `EmailForm`, `ChangePasswordForm`; `admin-users` view:
  `List<AccountResponse>`, admin status/role forms and guardrail error state; `login`/`register` views:
  respective forms/query flags. `CurrentUserAdvice` adds `currentUser` (`AccountResponse`) to page models for
  the shared navbar.
- No JPA entities, no Spring types, no Thymeleaf types in page model attributes; `password_hash` never appears
  in page models, templates, or DTOs.

### Page error handling

`PageExceptionHandler` is a `@ControllerAdvice` scoped to the page controllers with `assignableTypes`:

- `ProjectNotFoundException` / `TaskNotFoundException` / `WorkflowStateNotFoundException` /
  `AccountNotFoundException` → `404` with the `error/404` view.
- `ForbiddenOperationException` → `403` with the `error/403` view.
- `DuplicateAccountException` → `409` with the `error/409` view.
- `BindException`, `MethodArgumentTypeMismatchException`, `InvalidRequestException` → `400` with the
  `error/400` view. A bare `IllegalArgumentException` is not mapped and surfaces as a server error.
- Field validation is handled by `BindingResult`, not by the advice; account/profile forms map duplicate and
  forbidden failures to field/global errors where the template can re-render.

Scoping matters: `spring.mvc.problemdetails.enabled` is on, so an unscoped `@RestControllerAdvice` would answer
a browser request with JSON. Because page and REST controllers share the `controller` package, `basePackages`
cannot distinguish them: scope each advice with `assignableTypes` instead.

- Page advice: `assignableTypes = {ProjectPageController.class, BoardPageController.class,
  AuthPageController.class, AccountPageController.class, AdminPageController.class}`, ordered first
  (`@Order(Ordered.HIGHEST_PRECEDENCE)`).
- REST advice: `assignableTypes = {ProjectController.class, TaskController.class, BoardController.class,
  UserController.class}`, also ordered first. Security `401`/`403` API responses are written by
  `ApiAuthenticationEntryPoint`/`ApiAccessDeniedHandler` in `config`, not by either advice.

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
| GET | `/api/v1/projects/{projectId}/members` | `listMembers` | 200 | `ProjectMemberResponse[]` |
| POST | `/api/v1/projects/{projectId}/members` | `addMember` | 201 + `Location` | `CreatedResponse` |
| DELETE | `/api/v1/projects/{projectId}/members/{userId}` | `removeMember` | 204 | — |

Conventions:

- JSON only. Requests and responses use `application/json`; errors use `application/problem+json`.
- Authentication is session-based: every `/api/**` request requires an authenticated session (form login at
  `/login`); unauthenticated `/api/**` requests receive `401 Unauthorized` `ProblemDetail`
  (`https://kanban.example/errors/unauthorized`), and denied/CSRF-invalid API requests receive `403 Forbidden`
  `ProblemDetail` (`https://kanban.example/errors/forbidden`). Security handlers write these responses.
- CSRF is always on. Mutating API calls (`POST`/`PUT`/`DELETE`) must echo the `XSRF-TOKEN` cookie value in the
  `X-XSRF-TOKEN` header; missing/invalid tokens return `403` `ProblemDetail`. `GET` requests need no token.
- No REST account/admin endpoints exist in `v1`; registration, login, profile, and admin account management
  are page-only. `GET /api/v1/users` is the read-only directory with `{id, username}` only. Project membership
  is managed under `/api/v1/projects/{p}/members` (`ProjectMemberResponse(id, projectId, userId, username,
  createdAt)`, add body `{ "userId": "<uuid>" }`, delete by `userId`).
- `POST` returns `201 Created` with a `Location` header pointing at the new resource and a
  `{ "id": "<uuid>" }` body.
- `PUT` is idempotent and returns the updated representation with `200`.
- `DELETE` returns `204 No Content`; the resource is gone after the call.
- `GET` collections return `200` with an array; single resources return `200` with an object.
- Validation failures, malformed bodies, illegal service input (for example negative story points, a missing
  user id, or an out-of-range reorder position), and unknown enum values return `400`; unknown project/task/state
  and cross-project/inaccessible task/state access return `404`; duplicate project prefix and removing a workflow
  state that still contains tasks return `409 Conflict`; an unsupported media type returns `415`.
- Enums are serialized by name (`MEDIUM`, `URGENT`, `TASK`, `SUB_TASK`). Workflow states are exposed by their
  stable `stateId` and current `stateName`/column name, not an enum. Timestamps are ISO-8601 UTC `Instant`
  values.
- Lists are ordered: a user's projects by `LOWER(name), name` (with prefix in the summary); tasks by
  `position`; users by `LOWER(username), username`; workflow states by `position`; board columns by workflow
  state position and cards by task position within each column.
- Actions/updates never accept `ownerId`, `reporterId`, or roles from the request body. The service resolves
  owner and reporter via `CurrentUserProvider`; user/member shapes expose only `id`/`username` (plus project
  id and timestamps for members). `ADMIN` has global project/ticket/member access. `PROJECT_MANAGER` must own
  or belong to a project to manage it. Only `ADMIN` and `PROJECT_MANAGER` create/update/delete projects, and a
  `USER` may modify only tickets they reported (`403` otherwise). Assignment by a regular member to an account
  outside the project is a `400` field error; `ADMIN`/`PROJECT_MANAGER` may assign an active outsider, which
  auto-adds one explicit membership row. Unassignment clears ticket references only and never removes membership.
- No pagination in the MVP.
- CORS is not configured until a browser client exists.

### Request DTOs (`dto`)

```java
public record CreateProjectRequest(@NotBlank @Size(max = 120) String name,
                                   @Size(max = 2000) String description,
                                   @NotBlank @Size(min = 2, max = 10)
                                   @Pattern(regexp = "[A-Za-z][A-Za-z0-9]{1,9}") String projectPrefix,
                                   @Size(min = 1, max = 20)
                                   List<@NotBlank @Size(max = 80) String> workflowStates) {}

public record UpdateProjectRequest(@NotBlank @Size(max = 120) String name,
                                   @Size(max = 2000) String description,
                                   @Valid @Size(min = 1, max = 20) List<WorkflowStateInput> workflowStates) {}

public record WorkflowStateInput(UUID id, @NotBlank @Size(max = 80) String name) {}

public record CreateTaskRequest(@NotBlank @Size(max = 150) String title,
                                @Size(max = 2000) String description,
                                Priority priority, TaskType type, @Min(0) Integer storyPoints,
                                UUID assigneeId, UUID testerId) {}        // null priority -> MEDIUM, null type -> TASK

public record UpdateTaskRequest(@NotBlank @Size(max = 150) String title,
                                @Size(max = 2000) String description,
                                @NotNull Priority priority, TaskType type, @Min(0) Integer storyPoints,
                                UUID assigneeId, UUID testerId) {}        // null type keeps current; null optional fields clear

public record MoveTaskRequest(@NotNull UUID stateId) {}

public record ReorderTaskRequest(@NotNull @Min(0) Integer position) {}
```

`CreateProjectRequest.workflowStates` is optional (omitted uses the seven defaults); when present it must be
non-empty and contain at most 20 states. Descriptions are capped at 2000 characters. On update, omitted
`workflowStates` leaves states unchanged; entries with an id rename/reorder an existing state, entries without
an id add a state, and omitted existing states are removed when task-free; at most 20 states are allowed.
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

public record AddProjectMemberRequest(@NotNull UUID userId) {}

public record ProjectMemberResponse(UUID id, UUID projectId, UUID userId, String username,
                                    Instant createdAt) {}
```

Services map entities to these DTOs; controllers never import JPA entities, and services never import Jackson.
`UserSummaryResponse` is the only user shape crossing `/api/v1`; it never includes `password_hash`, email, role,
or enabled status. `AccountResponse` (id, username, email, role, enabled, createdAt) is page-model only and
never exposes credentials.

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

- `ProjectNotFoundException`, `TaskNotFoundException`, `WorkflowStateNotFoundException`,
  `ProjectMemberNotFoundException` → `404` (`https://kanban.example/errors/not-found`). Inaccessible projects
  and states from another project are missing resources; membership of another project is never revealed.
- `ForbiddenOperationException` (accessible project/ticket/member but insufficient role/reporter ownership) →
  `403 Forbidden` (`https://kanban.example/errors/forbidden`).
- `ProjectPrefixAlreadyUsedException`, `WorkflowStateInUseException` → `409 Conflict`
  (`https://kanban.example/errors/conflict`).
- `MethodArgumentNotValidException` → `400` (`.../validation`) with an `errors` array of
  `{ "field": "...", "message": "..." }`.
- `InvalidRequestException` (service validation such as bad story points, missing/disabled assignee/tester user
  id, regular-member outsider assignment, invalid member add, out-of-range reorder position, or workflow state
  validation) → `400` (`.../validation`). A bare `IllegalArgumentException` from the JDK, Spring, or Hibernate is
  not mapped and surfaces as a server error.
- `HttpMessageNotReadableException` → `400` (`.../malformed-request`).
- Security handlers (before `DispatcherServlet`, in `config`): unauthenticated `/api/**` → `401`
  (`https://kanban.example/errors/unauthorized`); denied or CSRF-invalid `/api/**` mutation → `403`
  (`https://kanban.example/errors/forbidden`), both `application/problem+json`. Page security failures redirect
  to `/login` or render `error/403` instead.
- Framework failures such as unsupported media type (415), non-UUID path segment, or unmapped path fall
  through to Boot's own `ProblemDetail` handling and still use `application/problem+json`.

Exception messages never include stack traces or SQL; credential material never appears in any error body.

## 7. JPQL query inventory

All JPQL lives in `repository` Spring Data interfaces. Derived queries are fine for equality lookups;
explicit JPQL is used for ordering, aggregation, max position, locking, bulk deletes, accessible-scoped counts, and
credential lookups.

```java
// ProjectRepository (accessible-scoped; prefix uniqueness stays global)
@Query("""
       SELECT p FROM Project p
       WHERE p.ownerId = :ownerId
       ORDER BY LOWER(p.name), p.name
       """)
List<Project> findOrderedByOwner(@Param("ownerId") UUID ownerId);

List<Project> findAccessibleOrderedByUser(UUID userId);   // owner OR project_members row
List<Project> findAllOrderedByName();                     // ADMIN project list
Optional<Project> findByOwnerIdAndId(UUID ownerId, UUID id);
boolean existsByOwnerIdAndId(UUID ownerId, UUID id);
Optional<Project> findAccessibleByUser(UUID projectId, UUID userId);
Optional<Project> findByIdForUpdate(UUID projectId);      // ADMIN lock
Optional<Project> findAccessibleByUserForUpdate(UUID projectId, UUID userId);
boolean existsByProjectPrefix(String projectPrefix);

@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT p FROM Project p WHERE p.id = :projectId AND p.ownerId = :ownerId")
Optional<Project> findByIdAndOwnerIdForUpdate(@Param("projectId") UUID projectId,
                                              @Param("ownerId") UUID ownerId);

@Modifying
@Transactional
@Query("UPDATE Project p SET p.ownerId = :newOwnerId WHERE p.ownerId IN :legacyOwnerIds")
int reassignOwner(@Param("legacyOwnerIds") Collection<UUID> legacyOwnerIds,
                  @Param("newOwnerId") UUID newOwnerId);

// TaskRepository (project-scoped; no global lookup by id)
List<ProjectTaskCount> countByProjectIds(Collection<UUID> projectIds);  // accessible/admin project list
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
List<Task> findAllForProjectState(@Param("projectId") UUID projectId, @Param("stateId") UUID stateId);

@Query("""
       SELECT COALESCE(MAX(t.position), -1) + 1
       FROM Task t
       WHERE t.projectId = :projectId AND t.stateId = :stateId
       """)
int nextPosition(@Param("projectId") UUID projectId, @Param("stateId") UUID stateId);

@Query("""
       SELECT t.projectId AS projectId, COUNT(t) AS total
       FROM Task t
       WHERE t.projectId IN (SELECT p.id FROM Project p WHERE p.ownerId = :ownerId)
       GROUP BY t.projectId
       """)
List<ProjectTaskCount> countByProjectForOwner(@Param("ownerId") UUID ownerId);

@Modifying
@Transactional
@Query("DELETE FROM Task t WHERE t.projectId = :projectId")
void deleteByProjectId(@Param("projectId") UUID projectId);

// WorkflowStateRepository (project-scoped; no global lookup)
List<WorkflowState> findByProjectIdOrderByPositionAsc(UUID projectId);
Optional<WorkflowState> findByProjectIdAndId(UUID projectId, UUID id);
Optional<WorkflowState> findByProjectIdAndNameIgnoreCase(UUID projectId, String name);
boolean existsByProjectIdAndNameIgnoreCase(UUID projectId, String name);

@Modifying
@Transactional
@Query("DELETE FROM WorkflowState s WHERE s.projectId = :projectId")
void deleteByProjectId(@Param("projectId") UUID projectId);

// ProjectMemberRepository (project-scoped membership)
boolean existsByProjectIdAndUserId(UUID projectId, UUID userId);
Optional<ProjectMember> findByProjectIdAndUserId(UUID projectId, UUID userId);
List<ProjectMember> findByProjectIdOrderByCreatedAtAscIdAsc(UUID projectId);
void deleteByProjectId(UUID projectId);

// UserRepository (account writes + credential projection confined to persistence/auth code)
Optional<User> findById(UUID id);
boolean existsById(UUID id);
Optional<User> findByUsernameIgnoreCase(String username);
boolean existsByUsernameIgnoreCase(String username);
boolean existsByEmailIgnoreCase(String email);
boolean existsByRole(UserRole role);
long countByRoleAndEnabledTrue(UserRole role);

@Query("SELECT u FROM User u ORDER BY LOWER(u.username), u.username")
List<User> findAllOrderedByUsername();

@Query("""
       SELECT u.id AS id, u.username AS username, u.email AS email,
              u.passwordHash AS passwordHash, u.role AS role, u.enabled AS enabled
       FROM User u
       WHERE LOWER(u.username) = LOWER(:login) OR LOWER(u.email) = LOWER(:login)
       """)
Optional<UserCredentials> findCredentialsByLogin(@Param("login") String login);

@Query("""
       SELECT u.id AS id, u.username AS username, u.email AS email,
              u.passwordHash AS passwordHash, u.role AS role, u.enabled AS enabled
       FROM User u
       WHERE u.id = :id
       """)
Optional<UserCredentials> findCredentialsById(@Param("id") UUID id);

@Query("SELECT u.id FROM User u WHERE u.passwordHash = '!'")
List<UUID> findLegacyLocalAccountIds();
```

Projections:

```java
interface ProjectTaskCount {
    UUID getProjectId();
    long getTotal();
}

interface UserCredentials {
    UUID getId();
    String getUsername();
    String getEmail();
    String getPasswordHash();
    UserRole getRole();
    boolean isEnabled();
}
```

Rules: JPQL only, native SQL only for PostgreSQL-specific behavior with a written reason; no queries in
service/controller; no `SELECT *`; no entity leakage outside `repository`/`model`; no unscoped task or
workflow-state lookup exposed to services; every project/task/state query is owner- or project-scoped through
the service; `UserCredentials` is the only path to `password_hash` and stays out of DTOs, templates, and
controllers (ADR-0024, ADR-0026).

## 8. Roadmap and gates

One phase per change set. A phase is done only when the deliverable and gate pass.

Delivery order: phase 4 (REST API) shipped before phase 3 (Web UI). The numbers stay and each phase remains its
own change set; neither gate depends on the other because both call the same service layer.

| Phase | Deliverable | Gate |
| --- | --- | --- |
| 1 — Foundation & architecture | Build, layered packages, ADR-0012–0016, ERD, V1–V3 schema, architecture guard, aligned docs/skills | `./scripts/verify-architecture.sh` + `./gradlew check` |
| 2 — Backend | `Project`/`WorkflowState`/`Task`/`User`/`ProjectMember` model, accessible/project-scoped repositories + JPQL, `ProjectService`/`TaskService`/`ProjectMemberService`/`UserService`/`AccountService`/`ProjectAccessPolicy`, DTOs, exceptions, Spring Security bootstrap/config | Model + repository + service + account/membership/RBAC/bootstrap tests; schema validation |
| 3 — Web UI | Page controllers (projects, board, auth, account, admin), form DTOs, templates, fragments, workflow state builder, scoped `@ControllerAdvice`, navbar profile/logout | MockMvc render/redirect/validation/auth/account/404/403-page tests |
| 4 — REST API | `@RestController` classes, request/response DTOs, scoped `@RestControllerAdvice`, session auth + CSRF handlers | MockMvc tests for 401/403, status codes, JSON, `Location`, `ProblemDetail`, 409, CSRF |
| 5 — API contract | `docs/api/openapi.yaml` (documents post-issue-#6 `v1` including session auth, CSRF, users, and `PUT .../tasks/{taskId}/position`), example payloads, error catalog | Spec validates and matches the implemented `/api/v1` routes |
| 6 — Quality | Complete test pyramid (including security/owner-isolation), ADRs, docs | `./gradlew check`, arch guard, DoD |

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
| Task metadata | `type` enum `EPIC/STORY/TASK/BUG/ENHANCEMENT/SUB_TASK` default `TASK`; optional `storyPoints >= 0`; optional active assignee/tester user ids subject to the assignment access policy; reporter resolved from current user and immutable; null optional fields clear on update without changing membership (ADR-0021, ADR-0027) |
| User references | `User` maps `users` for accounts and ticket references; `UserSummaryResponse(id, username)` is the only user shape on `/api/v1`; missing/disabled user id is 400; users are global, not project-scoped; `password_hash` never leaves persistence/auth code (ADR-0021, ADR-0024) |
| User directory | `GET /api/v1/users` ordered by `LOWER(username), username`; display names use `UserService.listUsers()`, while assignee/tester selects use `ProjectMemberService.listAssignableUsers()` (ADR-0021, ADR-0027) |
| Assignment and member removal | Regular members may assign only active project-accessible accounts; `ADMIN`/`PROJECT_MANAGER` may assign active outsiders and auto-add one `project_members` row; unassignment never removes membership; member removal remains allowed with a referenced-ticket warning (ADR-0027) |
| Scoping | All project/board/task/workflow-state/member service methods use `ProjectAccessPolicy` accessible-project resolution (owner/member/`ADMIN`), then project-scoped lookups; inaccessible and cross-project access is 404; accessible-but-forbidden actions are 403 (ADR-0026, ADR-0027) |
| Positions | Tasks per `(projectId, stateId)`; append-to-end on create/move with gaps allowed; within-column reorder takes the final index and normalizes `0..n-1`; workflow states normalized `0..n-1` by position; create/move/reorder lock the accessible project row so position changes serialize per project (ADR-0023, ADR-0026, ADR-0027) |
| Priority | `LOW/MEDIUM/HIGH/URGENT`, default `MEDIUM`, string + check constraint, no ordering/filtering |
| Task type | `EPIC/STORY/TASK/BUG/ENHANCEMENT/SUB_TASK`, default `TASK`, string + check constraint, display/classification only |
| Story points | Optional integer `>= 0`; API/form allow null; update with null clears |
| Project fields | Prefix, name, optional description, timestamps; duplicate names allowed |
| Project ordering | Accessible projects ordered by `LOWER(name), name` (`ADMIN` sees all); prefix uniqueness global |
| Project deletion | Explicit cascade: delete tasks, then workflow states, then project members, then project in one `@Transactional` method; FKs `RESTRICT`; list exposes count; UI confirms with it (ADR-0009, ADR-0027) |
| Project list counts | One grouped JPQL count query, not N+1 |
| Controllers | Two styles in `controller`: `@Controller` (Thymeleaf pages) and `@RestController` (`/api/v1` JSON); both call services |
| DTO boundary | Services accept request DTOs and return response DTOs; entities never leave the service layer |
| Web routing | POST-redirect-GET; page mutations are POST because HTML forms cannot send `PUT`/`DELETE` |
| Board UX | Custom `kb-*` visual system; viewport-pinned board horizontal scrolling and column scrolling; scrollable project modals; in-place workflow editing on the board; HTML5 drag-and-drop over existing forms with select + Move and Move up/down fallbacks (ADR-0023) |
| API style | Resource-oriented `/api/v1` paths, standard verbs, `Location` on create, RFC 9457 errors |
| API versioning | `/api/v1` is the current contract; pre-release breaking changes evolve it in place (ADR-0022), and ADR-0018's strict additive/v2 rule returns from the first release; pages stay unversioned |
| Error handling | Two `assignableTypes`-scoped advices ordered first: page views for page controllers; `ProblemDetail` for REST controllers, including 409 conflicts and 400/404/415 as documented; security handlers return 401/403 `ProblemDetail` for `/api/**` (ADR-0024) |
| Authentication | Spring Security 7 session form login accepting username or email case-insensitively; BCrypt-only password storage; `changeSessionId` fixation protection; `SessionRegistry` revocation; session timeout/cookie configuration (ADR-0024) |
| Accounts | Public self-registration creates enabled `USER` accounts; `/account` updates own email/password (current password verified; all sessions revoked); `/admin/users` is page-only with enable/disable and role changes, self/last-admin guardrails, no hard delete, no admin-set passwords; no REST account/admin endpoints (ADR-0024) |
| Initial admin | `InitialAdminBootstrap` provisions first `ADMIN` from `KANBAN_ADMIN_*` only when no `ADMIN` exists; missing/invalid values fail startup; existing admin is a no-op; legacy local-user projects are adopted; test profile disables bootstrap (ADR-0025) |
| CSRF | Always on: hidden `_csrf` on HTML forms; `/api/v1` mutations echo `XSRF-TOKEN` cookie in `X-XSRF-TOKEN` header (`csrf.spa()` + `CsrfCookieFilter`); failures return 403 (ProblemDetail for API) (ADR-0024) |
| Users table | `users` exists since V2; V8 adds required unique-case-insensitive `email`, disables legacy `'!'` rows, and adds lower-case unique indexes; V9 widens the role check to `USER`/`PROJECT_MANAGER`/`ADMIN`; mapped by writable `User` for accounts and read-only directory, with `password_hash` only via `UserRepository.UserCredentials` (ADR-0014, ADR-0024, ADR-0027) |
| Project access and ownership | `projects.owner_id` references `users`; one owner per project, zero-to-many projects per user; `project_members` grants explicit non-owner access; tasks inherit access and have no `owner_id`; project access is owner + members + `ADMIN`; `ADMIN`/`PROJECT_MANAGER` manage accessible projects/members and may auto-add outsiders via assignment; regular members assign only accessible accounts; unassignment keeps membership; member removal stays allowed with a ticket-reference warning; `USER` modifies only own tickets; inaccessible ids 404, forbidden actions 403 (ADR-0015, ADR-0026, ADR-0027) |
| Local user / current user | `CurrentUserProvider` is implemented by `config.SecurityCurrentUserProvider` from the authenticated `KanbanUserDetails` principal; supplies project owner, task reporter, and `currentUserRole()`; `SecurityContextHolder` is read only in `config` (ADR-0024, ADR-0026, ADR-0027) |

### Deltas from `kanban-plan.pdf`

- Multiple boards: future extension in the PDF, now MVP (one board per project).
- Task priority: future extension in the PDF, now MVP.
- Interface: the server-rendered UI is kept, and a JSON REST API is added beside it under `/api/v1`.
- Routes: the single `/board` becomes page routes plus `/api/v1/projects`, `/api/v1/users`,
  `/api/v1/projects/{id}/board`, and nested `/api/v1/projects/{id}/members`.
- Schema: `tasks` alone becomes users, projects, workflow_states, tasks, and project_members; workflow states
  are per-project rows and tickets gain metadata/user references.
- Service methods: eight task service methods, five project service methods, one read-only user directory
  method, eight account-management methods, and five membership methods; 27 total.
- Security and accounts: Spring Security session authentication, BCrypt-only password storage, registration,
  self-service profile changes, page-only admin user management, initial-admin bootstrap, CSRF protection, and
  strict owner isolation (amended by RBAC/membership in ADR-0027); `V8` adds email and case-insensitive unique
  indexes; `V9` adds `PROJECT_MANAGER` and `project_members` (ADR-0024, ADR-0025, ADR-0026, ADR-0027).
- Architecture: Clean Architecture/Ports & Adapters replaced by Spring Boot Layered Architecture (ADR-0012),
  with constructor injection only (ADR-0013).
- DTO boundary: services return DTOs; controllers never see JPA entities.
- Tests: add project isolation, cascade-deletion, workflow state management, ticket keys/concurrency, user
  directory/references, page rendering, and REST status/error coverage.

## 10. Testing summary

1. **Model** — entity field mapping, enum string persistence, constraint validation, task builder/timestamps,
   ticket key metadata, workflow state and user mapping.
2. **Service** — every service method with mocked repositories/encoder/revocation; role gates, accessible and
   inaccessible project resolution, membership management, assignment eligibility/auto-membership/unassignment
   semantics, referenced-ticket counts, and ticket reporter ownership; cascade order (tasks
   → workflow states → project members → project); count aggregation;
   prefix normalization/duplicates; workflow state create/update/reorder/remove/in-use/last-state validation;
   ticket allocation under lock; same-state no-op; metadata defaults/clearing/missing-user validation; reporter
   immutability; updated responses returned by update/move; reorder up/down/end, gap normalization, same-index
   no-op, invalid index, and cross-project/missing tasks; user directory ordering; account registration/profile
   validation, duplicate accounts, password change/verification/session revocation, admin guardrails, and
   initial-admin provisioning/adoption.
3. **Persistence** — all five tables, V1–V9 schema validation, foreign keys, checks, unique constraints,
   project-member constraints/role check, accessible-scoped project queries, enum/type strings, per-project
   task positions, project-and-state-scoped column
   ordering, workflow state unique names/positions, ticket-number uniqueness, locks, JPQL ordering/counts,
   user reference restrictions, and credential projection leakage checks.
4. **Web** — view names, model attributes, redirects, rendered project/board fragments, workflow state builder
   fields and modal flags, in-place board workflow edit and validation re-render, metadata modals/cards,
   move/reorder controls and drag-and-drop attributes, viewport/scrollable-modal structure, login/register,
   account email/password forms, admin account list/status/role, navbar profile/logout, 400/403/404/409 pages,
   `th:text` escaping, and locally served assets.
5. **REST** — session authentication/401 on `/api/**`, CSRF 403 on invalid/missing tokens, status codes
   (`200`/`201`/`204`/`400`/`401`/`403`/`404`/`409`/`415`), `Location`, JSON bodies, ticket keys,
   state ids/names, ordered board columns, position reorder and invalid/cross-project cases, user directory,
   metadata defaults/clears, validation 400 with `errors`, member routes, RBAC 403 on accessible resources,
   missing/cross-project/inaccessible 404,
   `ProblemDetail` media types/types, and full-path wiring.
6. **Security/access control** — full-context login by username or email, session fixation/logout, CSRF token
   flow, registration/profile/admin flows, bootstrap behavior, role/membership rules, and access isolation
   where inaccessible project/board/task/state/member ids behave as missing on both pages and API.

Full conventions: `.opencode/skills/testing/SKILL.md`.

## 11. Definition of done (MVP)

- App starts on Java 25 and connects to PostgreSQL.
- Flyway creates/extends `users` (including V8 email/unique indexes and V9 role check), `projects`
  (owner/prefix/counter), `workflow_states`, `project_members` (`V9`), and `tasks` (ticket metadata/user
  references), and Hibernate `validate` passes. Verify:
  `flyway_schema_history` has V1–V9.
- Spring Security session authentication is active: public requests are limited to `/login`, `/register`, and
  static assets; unauthenticated page requests redirect to `/login`; unauthenticated `/api/**` requests return
  `401` `ProblemDetail`; denied/CSRF-invalid API requests return `403` `ProblemDetail`. Passwords are stored
  only as BCrypt hashes; plaintext never persists, logs, or appears in DTOs/templates.
- Accounts support self-registration (`/register`), login by username **or** email case-insensitively
  (`/login`), self-service email update and password change (current password verified, all sessions revoked),
  and page-only admin management (`/admin/users`: enable/disable, change role, self/last-admin guardrails, no
  hard delete, no admin-set passwords). No account/admin REST endpoints exist in `v1`.
- The first `ADMIN` is provisioned at startup from `KANBAN_ADMIN_*` only when no `ADMIN` exists; missing or
  invalid configuration fails startup, existing admins make the bootstrap a no-op, legacy local-user projects
  are adopted, and the test profile disables the bootstrap while `AccountFixture` seeds test accounts.
- CSRF protection is on for every mutation: HTML forms (including logout) carry hidden `_csrf`; API clients
  echo the `XSRF-TOKEN` cookie in `X-XSRF-TOKEN`; `POST /logout` invalidates the session and clears cookies.
  The shared navbar shows the signed-in username, Account/Admin links, and POST logout.
- Every project has exactly one owner (`projects.owner_id`) and at least one workflow state; a user may own
  zero or many projects, and tasks inherit ownership through their project. Project creation resolves its
  owner from `CurrentUserProvider`, never from a request body.
- Project access is owner + explicit `project_members` + global `ADMIN`; inaccessible project/board/task/state/
  member ids behave as missing (`404`) on both surfaces. Accessible-but-forbidden actions return `403`: regular
  `USER` accounts cannot create/update/delete projects or modify tickets they did not report; `PROJECT_MANAGER`
  accounts manage only projects they own or belong to. `ADMIN` has global project/ticket/member access while
  account management remains on page-only `/admin/users`. Assignment targets must be existing active accounts:
  regular members may choose only accounts with project access, while `ADMIN`/`PROJECT_MANAGER` may choose an
  active outsider and auto-add one explicit membership row. Unassignment never removes membership, and member
  removal stays allowed with a referenced-ticket warning and intact ticket references.
- Projects can be created with a unique immutable prefix and either the seven default workflow states or a
  custom ordered non-empty list; duplicate prefixes are rejected (409 API, field error UI).
- Projects can be edited (name/description and workflow states) and deleted from both surfaces, including
  in-place workflow editing on the board; workflow states can be added, renamed, reordered, and removed when
  task-free; removing an in-use state is rejected (409 API, field error UI); at least one state always remains.
  Project create/edit modals scroll internally so all state rows remain reachable; the prefix stays read-only
  and immutable.
- `GET /projects` renders the signed-in user's accessible projects (all projects for `ADMIN`; owned/member
  projects otherwise) with prefix, task count, and last update; `GET /api/v1/projects` returns the same list
  as JSON.
- `GET /projects/{id}/board` renders that project's ordered workflow columns and tasks within a
  viewport-pinned board whose horizontal scrollbar stays at the bottom of the screen; every project's board
  is independent. The board offers **Edit workflow** in place.
- Deleting a project removes its tasks, workflow states, project members, and the project in one transaction on
  both surfaces; FKs remain `RESTRICT`.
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
  `MEDIUM`, optional non-negative `storyPoints`, optional existing active assignee/tester subject to the
  assignment access policy, and immutable reporter resolved from `CurrentUserProvider`; null optional fields
  clear on update without changing membership.
- Positions are isolated per `(project, state)` and never negative; priority never affects ordering/filtering.
- Cross-project task access and cross-project/inaccessible workflow state ids return 404 on both surfaces.
- The read-only user directory is available: `GET /api/v1/users` returns only `id`/`username` ordered by
  username; display names use it, while board assignee/tester pickers use `ProjectMemberService.listAssignableUsers`
  (regular members: project-accessible active accounts; `ADMIN`/`PROJECT_MANAGER`: all active accounts plus the
  auto-membership hint). Missing or disabled assignee/tester user ids are rejected with 400; `password_hash`
  never appears outside model/repository credential verification code and never in DTOs, pages, or logs.
- The REST API supports all project/task/user methods with `201` + `Location`, `204`, and RFC 9457
  `ProblemDetail` including `401`/`403` security errors and `409 Conflict`; `/api/v1` evolves in place
  pre-release (ADR-0022).
- Service tests run with mocked repositories (no Spring context needed for pure logic).
- Services return DTOs; controllers never import or return JPA entities.
- No `@Autowired` in `src/main`; constructor injection is used everywhere; `SecurityContextHolder` is read only
  in `config.SecurityCurrentUserProvider`.
- Persistence, web, REST, and security/access-control integration tests pass.
- `docs/architecture/README.md`, `docs/architecture/ERD.md`, and the ADRs (0001–0027) match the code.
- `./gradlew check` and `./scripts/verify-architecture.sh` are green.

Detailed checklist: `docs/definition-of-done.md`.

## 12. Out of scope

OAuth2/LDAP or multi-factor authentication, password reset/email verification, REST account/admin endpoints,
hard-deleting accounts, changing usernames, multi-instance shared session registry, multiple boards per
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
