# Definition of Done — MVP

A phase is done when its gate passes; the MVP is done when every item below is true. Nothing here is
optional, deferred, or "will do later".

## Projects

- [ ] Application starts on Java 25 and connects to PostgreSQL.
      Verify: `./gradlew bootRun`, startup logs show Hikari + Flyway.
- [ ] Flyway creates `users`, `projects` (with `owner_id`, `project_prefix`, `ticket_counter`),
      `workflow_states`, and `tasks` (with state and ticket metadata/user references), applies V1–V9, and
      `ddl-auto: validate` passes with all five entities (including `project_members`).
      Verify: `./gradlew test`; `flyway_schema_history` has V1–V9.
- [ ] Every project has exactly one owner (`projects.owner_id`) and at least one workflow state; a user may own
      zero or many projects, and tasks inherit ownership through their project.
      Verify: persistence constraints + service tests; no `owner_id` on tasks.
- [ ] Three roles exist (`USER`, `PROJECT_MANAGER`, `ADMIN`). Only `ADMIN` and `PROJECT_MANAGER` may create,
      update, or delete projects; a `PROJECT_MANAGER` must own or be a member of the project to manage it.
      Regular `USER` accounts can view/work with accessible projects but get `403` when updating/deleting them,
      and `403` when creating projects.
      Verify: service + API + page tests covering all three roles.
- [ ] Project access is granted to the owner, explicit `project_members` rows, and global `ADMIN`.
      Inaccessible project, board, task, state, and member ids return `404`; accessible-but-forbidden actions
      return `403` on the API (`ProblemDetail` `.../forbidden`) and `error/403` on pages.
      Verify: `ProjectAccessPolicy` service tests + full-context REST/page tests.
- [ ] Project membership is manageable by the owner, `ADMIN`, and accessible `PROJECT_MANAGER` accounts through
      `GET/POST/DELETE /api/v1/projects/{p}/members` and the board Members modal; the owner cannot be added as a
      member, duplicate/unknown/owner adds are `400`, and missing removals are `404`. Member JSON exposes only
      `id`, `projectId`, `userId`, `username`, `createdAt`.
      Verify: `ProjectMemberServiceTest`, repository tests for `V9`, REST/page/integration tests.
- [ ] Assignment targets (`assigneeId`, `testerId`) must be existing active accounts. Regular members may choose
      only accounts with existing project access; targeting an outsider is a `400` field validation error.
      `ADMIN` and `PROJECT_MANAGER` may target an active outsider, which auto-adds one explicit membership row
      unless the account already has access (owner, global `ADMIN`, or existing member). Unassignment clears
      ticket references only and never removes membership.
      Verify: `TaskServiceTest` assignment cases, `ProjectMemberServiceTest`, REST/security integration tests.
- [ ] Member removal remains allowed even when project tickets reference the account as reporter, assignee, or
      tester; ticket references remain intact. The Members modal warns with the referenced-ticket count while
      still offering Remove to member managers.
      Verify: `ProjectMemberServiceTest` count cases, `BoardPageControllerTest` modal assertions, integration tests.
- [ ] Users can create tickets in accessible projects and update/delete/move/reorder their own tickets; a
      `USER` cannot update, delete, move, or reorder tickets reported by others (`403`), while `ADMIN` and
      `PROJECT_MANAGER` may modify any accessible ticket. Reporter remains resolved from `CurrentUserProvider`
      and immutable.
      Verify: `TaskServiceTest` + REST/page/full-context tests for reporter ownership and module roles.
- [ ] UI role gating: project create/edit/delete controls and board **Edit workflow** render only for
      `ADMIN`/`PROJECT_MANAGER`; non-modifiable task cards render read-only (no drag/move/reorder/edit/delete);
      the Members modal appears on accessible boards with add/remove controls only for member managers and warns
      when a member is referenced by project tickets. Task modals source assignee/tester options from
      `listAssignableUsers` (regular members: project-accessible active accounts; `ADMIN`/`PROJECT_MANAGER`: all
      active accounts plus the auto-membership hint). Service-layer enforcement remains authoritative.
      Verify: page MockMvc tests for manager/member/owner views, pickers, read-only tickets, and member warnings.
- [ ] Project creation resolves its owner from `CurrentUserProvider`, never from a request body.
      Verify: service tests with mocked provider; request DTOs have no owner field.
- [ ] `GET /projects` renders the signed-in user's projects with prefix, name, description, task count, and
      last update; `GET /api/v1/projects` returns the same accessible-scoped list as JSON.
      Verify: MockMvc page/API tests with two projects for one owner; another owner's projects are absent.
- [ ] Projects can be created, read, updated, and deleted on both surfaces.
      Verify: page + API route tests; validation errors return a re-rendered form or `400 ProblemDetail`.
- [ ] `POST /api/v1/projects` returns `201 Created`, a `Location` header, and `{ "id": ... }`.
      Verify: MockMvc `header().exists("Location")`, `status().isCreated()`, and `jsonPath("$.id")`.
- [ ] `POST /projects` redirects back to `/projects` and the new card is visible.
      Verify: MockMvc `status().is3xxRedirection()` and `redirectedUrl("/projects")`.
- [ ] `PUT /api/v1/projects/{id}` returns `200` with the updated project, including ordered workflow states.
      Verify: MockMvc JSON assertions on the response body.
- [ ] `POST /projects/{id}` updates the project and redirects; the edit form is loaded from
      `GET /projects?edit={id}` with the prefix read-only.
      Verify: MockMvc redirect/view assertions + manual walkthrough.
- [ ] The board exposes **Edit workflow** in place through the shared project edit modal, posting to
      `/projects/{id}/board/edit` and redirecting back to the board on success; validation errors re-render the
      board with the modal open and entered values preserved while the prefix stays read-only.
      Verify: board edit success/error MockMvc tests + template review.
- [ ] Project create/edit modals scroll internally with fixed headers and footers so every workflow state remains
      reachable.
      Verify: CSS/template review + manual walkthrough.
- [ ] Project prefixes are unique, normalized uppercase, and immutable after creation; duplicates return `409`
      on the API and a `projectPrefix` field error on the page.
      Verify: service/API/page tests + constraint test.
- [ ] Every project has at least one workflow state. New projects use the seven defaults (`Backlog`, `To Do`,
      `In Progress`, `Review`, `Verification`, `Blocked`, `Done`) unless the create request supplies an ordered
      non-empty list; names are non-blank, ≤80 chars, and case-insensitively unique per project.
      Verify: service tests, validation tests, persistence constraint tests.
- [ ] Project updates can rename/reorder existing states, add states, and remove task-free states. Removing a
      state that still contains tasks returns `409` on the API and a field error on the page; at least one state
      always remains.
      Verify: service, API, page, and persistence tests.
- [ ] Deleting a project removes its tasks, then its workflow states, then its project members, then the
      project in one transaction on both surfaces. The FKs remain `ON DELETE RESTRICT`.
      Verify: service test for call order; persistence tests for cascade/FK behavior.
- [ ] `DELETE /api/v1/projects/{id}` returns `204`; a follow-up `GET` returns `404`.
      Verify: MockMvc status assertions.
- [ ] Every project opens its own board through `GET /projects/{id}/board` and
      `GET /api/v1/projects/{id}/board`, with columns ordered by workflow state position. The board page is
      viewport-pinned with horizontal scrolling at the bottom of the screen, per-column vertical scrolling,
      and an in-place **Edit workflow** action.
      Verify: page + JSON board tests with tasks in multiple states; viewport/modal markup assertions.
- [ ] Two projects can hold tasks with the same state position/task position without interfering; a state id
      from another project behaves as missing (`404`).
      Verify: persistence test with identical positions in both projects; cross-project state service/API tests.
- [ ] Cross-project task access returns `404` and never mutates the other project's task.
      Verify: page + API + service tests for update/move/delete/get.
- [ ] Another user's inaccessible project, board, task, workflow-state, and membership ids return `404` on both
      surfaces; `ADMIN` has global project/ticket/member access while `PROJECT_MANAGER` access stays scoped to
      owned/member projects.
      Verify: `SecurityIntegrationTest` and `RestApiIntegrationTest` access cases + service tests + page/API tests.

## Tasks

- [ ] Tasks can be created, read, listed, updated, deleted, and moved between the project's workflow states.
      Verify: service tests + page and API route tests + manual walkthrough.
- [ ] `POST /api/v1/projects/{p}/tasks` returns `201 Created`, a task `Location`, and `{ "id": ... }`.
      Verify: MockMvc status, header, and `jsonPath("$.id")` assertions.
- [ ] `POST /projects/{p}/tasks` creates the task and redirects to the board.
      Verify: MockMvc redirect assertion + manual walkthrough.
- [ ] New tasks start in the project's first workflow state and append to the end of the column. Create,
      move, and reorder lock the project row so concurrent position changes serialize.
      Verify: `TaskService.createTask` test, `TaskPositionLockingTest`, and `nextPosition`/workflow-state tests.
- [ ] Moving a task sends the target `stateId` through `PUT /api/v1/projects/{p}/tasks/{t}/state` (JSON) and
      `POST .../state` (page form), locks the project row, appends to the destination column, and is a no-op
      with unchanged `updatedAt` when moving to the current state.
      Verify: `TaskService.moveTask` tests; `TaskPositionLockingTest`; MockMvc tests for `200`/redirect and
      invalid/foreign state ids; `updatedAt` unchanged on no-op.
- [ ] Tickets receive project-local sequential numbers starting at 1, unique within the project, allocated under
      a pessimistic project lock, and expose derived keys `PREFIX-N`. Ticket numbers and keys are stable after
      creation.
      Verify: model/service/persistence tests, `TicketNumberConcurrencyTest`, API JSON assertions.
- [ ] Tasks have a required type (`EPIC`/`STORY`/`TASK`/`BUG`/`ENHANCEMENT`/`SUB_TASK`, default `TASK`) and a
      required priority (`LOW`/`MEDIUM`/`HIGH`/`URGENT`, default `MEDIUM`), editable and visible on both
      surfaces.
      Verify: model/constraint tests, create/update JSON and page tests, badge markup.
- [ ] Optional non-negative `storyPoints`, optional existing active `assigneeId`/`testerId` subject to the
      assignment access policy, and immutable `reporterId` resolved from `CurrentUserProvider` are supported
      end-to-end. Missing/disabled user ids and regular-member outsider assignments are rejected with `400`;
      null optional fields clear on update without removing membership; `reporterId` never appears in request
      DTOs.
      Verify: service validation tests, page/API tests, V7 constraint/FK tests, request DTO review.
- [ ] Positions are per `(project, stateId)` and never negative.
      Verify: `nextPosition` tests; check-constraint rejection.
- [ ] Within-column reordering is available through drag-and-drop, Move up/down buttons, and
      `PUT /api/v1/projects/{p}/tasks/{t}/position` / page `POST .../position`. The position is the zero-based
      final index after removing the task; invalid indexes return `400`, missing/cross-project tasks return
      `404`, the column normalizes to `0..n-1`, same-index requests leave `updatedAt` unchanged, and only
      moved/changed tasks are touched. Cross-column drag appends through the existing move form; select + Move
      and Move up/down remain accessible fallbacks.
      Verify: `TaskService.reorderTask`, `TaskPositionLockingTest`, repository, REST, page, and full-path tests
      + manual walkthrough.
- [ ] Board columns come from workflow-state position order and cards from task position order within each
      column.
      Verify: page + board JSON tests with mixed state positions and task positions.

## Security and accounts

- [ ] Spring Security session authentication is active for all pages and `/api/**`; public requests are limited
      to `/login`, `/register`, and static assets. Unauthenticated page requests redirect to `/login`;
      unauthenticated `/api/**` requests return `401` `application/problem+json` (`ProblemDetail`); non-admin
      `/admin/**` returns `403`; denied/CSRF-invalid API requests return `403` `ProblemDetail`.
      Verify: `SecurityIntegrationTest` + page/API security tests.
- [ ] Login accepts username **or** email case-insensitively (`GET/POST /login`) with form login; `POST /logout`
      invalidates the session, clears authentication, deletes `JSESSIONID`/`XSRF-TOKEN`, and redirects to
      `/login?logout`; GET logout is not accepted. Session fixation protection (`changeSessionId`) and session
      timeout/cookie configuration are in place.
      Verify: `SecurityIntegrationTest` login by both identifiers, logout invalidation, and session tests.
- [ ] Passwords are stored only as BCrypt hashes; `User` has no password-hash accessor; `UserRepository` exposes
      `UserCredentials` only to authentication/password-verification code; plaintext passwords are never stored,
      logged, or returned; `password_hash` never appears in DTOs, page models, templates, JSON, or errors.
      Verify: `UserTest`, repository tests, architecture guard, template/DTO review, `SecurityIntegrationTest`.
- [ ] Registration (`GET/POST /register`) validates username (3–30 `[A-Za-z0-9._-]+`), email (trimmed
      lower-case, valid, ≤254, case-insensitively unique), password (≥15 chars, ≤72 UTF-8 bytes, not a common
      password) and confirmation; duplicate username/email is rejected; new accounts are enabled `USER` users;
      roles are `USER`, `PROJECT_MANAGER`, and `ADMIN`.
      Verify: `AccountServiceTest`, `AuthPageControllerTest`, validation and duplicate tests.
- [ ] Self-service `/account` supports own email update (normalized lower-case, case-insensitively unique) and
      password change (current password verified, new password validated and BCrypt-encoded, all sessions
      revoked, redirect `?passwordChanged`). Validation errors re-render with field errors and preserved
      values.
      Verify: `AccountServiceTest`, `AccountPageControllerTest`, `SecurityIntegrationTest`.
- [ ] Admin `/admin/users` is page-only: lists accounts, enables/disables, and changes role between `USER`,
      `PROJECT_MANAGER`, and `ADMIN`. Admins cannot disable/change their own account or disable/demote the last active `ADMIN`; there
      is no hard delete and no admin-set password. Status/role changes revoke all target sessions.
      Verify: `AccountServiceTest`, `AdminPageControllerTest`, `SecurityIntegrationTest` guardrail cases.
- [ ] No REST account/admin endpoints exist in `v1`; `GET /api/v1/users` remains the read-only directory
      exposing only `{id, username}` ordered by username.
      Verify: controller/route review + `UserControllerTest`.
- [ ] CSRF protection is always on. Every HTML mutation form (including logout, register, account, admin, and
      project/task forms) carries hidden `_csrf`; mutating `/api/**` requests must echo the `XSRF-TOKEN` cookie
      in `X-XSRF-TOKEN`; missing/invalid tokens return `403` (ProblemDetail for API).
      Verify: `TestCsrf`-based full-context tests + template review.
- [ ] The shared navbar shows the signed-in username, Account link, Users link for `ADMIN`, and a POST logout
      form.
      Verify: page rendering tests + template review.
- [ ] Initial-admin bootstrap: `InitialAdminBootstrap` provisions the first enabled `ADMIN` from
      `KANBAN_ADMIN_USERNAME`/`KANBAN_ADMIN_EMAIL`/`KANBAN_ADMIN_PASSWORD` only when no `ADMIN` exists;
      missing/invalid values fail startup; an existing `ADMIN` makes it a no-op without validating env values;
      legacy `'!'` local-user projects are adopted by the first admin; the test profile disables the bootstrap
      and `AccountFixture` seeds BCrypt-hashed accounts.
      Verify: `InitialAdminBootstrapTest`, `AccountServiceTest`, `application-test.yaml`, test fixtures.

## Web UI

- [ ] Page controllers are `@Controller`; they return view names and redirects, never JSON.
      Verify: review; page controllers in `controller` have no `@RestController` and no `@ResponseBody`.
- [ ] All page routes in `PLAN.md` exist with the documented methods, including `/login`, `/logout`,
      `/register`, `/account`, `/account/email`, `/account/password`, `/admin/users`, status/role routes,
      project/board routes, and project/task mutation routes.
      Verify: MockMvc view-name and redirect tests per route.
- [ ] `login.html` (username or email), `register.html`, `account.html` (email and password forms), and
      `admin-users.html` (account list, status/role forms, guardrail errors) render correctly and include CSRF
      tokens; field errors preserve entered values.
      Verify: `AuthPageControllerTest`, `AccountPageControllerTest`, `AdminPageControllerTest`.
- [ ] `projects.html` shows cards (prefix, name, count, update, actions) or an explicit empty state; its
      project modals scroll internally with fixed headers/footers, include a prefix field (read-only on edit),
      and include a workflow state builder that can add, reorder, and remove rows while preserving state ids on
      edit; edit rows bind as one `states` list of `{ id, name }` objects (`states[i].id`/`states[i].name`).
      Verify: rendering tests with zero/several projects, workflow state builder assertions, row-pairing and
      malformed-id tests, and modal markup review.
- [ ] `board.html` renders dynamic columns from `BoardResponse.columns` with per-column empty states and a
      viewport-pinned layout whose horizontal scrollbar stays at the bottom; cards show ticket key, type,
      priority, title, description preview, assignee (or "Unassigned"), story points (or "No estimate"), updated
      time, move/edit/delete controls using workflow state ids, and Move up/down reorder controls. The header
      exposes **Edit workflow** opening the shared project modal.
      Verify: rendering tests for cards, columns, metadata, move/reorder controls, board edit modal, and
      viewport markup.
- [ ] Task create/edit modals capture title, description, type, priority, story points, assignee, and tester;
      edit prefill works from card data and validation failures re-render with field messages and entered values
      preserved.
      Verify: MockMvc invalid-submit tests asserting modal flags, field errors, and model attrs; template/JS
      review.
- [ ] Missing project/task/workflow state/account renders `error/404` with status `404`; malformed input/illegal
      argument renders `error/400`; `ForbiddenOperationException` renders `error/403`; duplicate account renders
      `error/409`.
      Verify: MockMvc status + view-name tests.
- [ ] User content is escaped: `th:text` only, no `th:utext`; password hashes never appear in templates or model
      attributes.
      Verify: grep + a rendering test with `<script>` in a title; arch guard.
- [ ] Static assets are served locally; no CDN links. Custom `kb-*` CSS owns the visual system, scrollable
      modals, viewport-pinned board scrolling, and drag-and-drop states; vendored Bootstrap supplies modal
      behaviour only; `app.js` handles modal behavior, the state builder, and drag-and-drop form submission.
      Verify: grep for `http://`/`https://` in `templates/` and `static/`; template/CSS/JS review.
- [ ] Project deletion is a POST with confirmation, and the dialog states the task count; logout is a POST form,
      never a GET link.
      Verify: template review; no delete/logout link uses `GET`.
- [ ] Priority and type are conveyed by text as well as colour, and workflow column names are legible headings.
      Verify: manual walkthrough; markup review.
- [ ] Drag-and-drop is a progressive enhancement: select + Move changes state and Move up/down reorders within a
      column; drag handles/disabled edge buttons expose labels, and cards remain keyboard reachable.
      Verify: page rendering assertions + markup/a11y review + manual walkthrough.

## REST contract

- [ ] Every API controller is a `@RestController` under `/api/v1`, including the read-only `GET /api/v1/users`
      directory; no view names or templates.
      Verify: review + grep for `ModelAndView`, `.html`, `redirect:` in REST controller methods.
- [ ] `/api/**` requires authentication. Unauthenticated requests return `401` `ProblemDetail`; denied or
      CSRF-invalid requests return `403` `ProblemDetail`; both are `application/problem+json` written by
      `ApiAuthenticationEntryPoint`/`ApiAccessDeniedHandler` in `config`.
      Verify: `SecurityIntegrationTest` + `RestApiIntegrationTest`.
- [ ] Responses are `application/json`; errors are `application/problem+json`.
      Verify: MockMvc `content().contentTypeCompatibleWith(...)`.
- [ ] Validation failures return `400` with field errors; malformed JSON, illegal service input (for example
      negative story points, missing/disabled assignee/tester user ids, a regular-member outsider assignment,
      invalid member add, or an out-of-range reorder position), and unknown enum values return `400`.
      Verify: MockMvc invalid-body tests + reorder out-of-range test.
- [ ] Unknown project/task/workflow state, cross-project task access, cross-project workflow state ids, and
      another owner's ids return `404 ProblemDetail`.
      Verify: MockMvc tests; no stack traces in the body.
- [ ] Duplicate project prefixes and removing a workflow state that still contains tasks return `409 Conflict`
      `ProblemDetail`.
      Verify: MockMvc conflict tests + service tests.
- [ ] Unsupported media types return `415`.
      Verify: MockMvc test without `Content-Type: application/json`.
- [ ] Enums are serialized by name (`type`, `priority`); workflow states are exposed by `stateId`/`stateName`;
      ticket keys are `prefix-number`; timestamps are ISO-8601 UTC.
      Verify: JSON assertions on `type`, `priority`, `stateId`, `stateName`, `ticketKey`, `updatedAt`.
- [ ] User directory responses expose only `id` and `username`, ordered by username; credentials, email, roles,
      enabled status, and password hashes never cross `/api/v1`.
      Verify: MockMvc JSON assertions + DTO/arch guard review.
- [ ] `PUT .../state` uses `{ "stateId": "<uuid>" }`; `PUT .../position` uses `{ "position": <index> }` where
      the index is the zero-based final index after removing the task, same-index requests are no-ops, and
      invalid/out-of-range indexes return `400`. Request DTOs never accept `ownerId`, `reporterId`, or project
      `prefix` on update; no account/admin REST endpoints exist.
      Verify: DTO review + API tests + full-path reorder test.
- [ ] The REST advice never handles page controllers; a browser never receives `ProblemDetail`.
      Verify: `@RestControllerAdvice(assignableTypes = ...)` + a page 404 rendering test.
- [ ] Project creation resolves its owner from `CurrentUserProvider`, task creation resolves its reporter from
      `CurrentUserProvider`; `SecurityContextHolder` is read only in `config.SecurityCurrentUserProvider`.
      Verify: service tests with mocked provider; request DTOs have no owner/reporter field; arch guard.
- [ ] Mutations require CSRF: HTML forms carry `_csrf`; API clients echo `XSRF-TOKEN` in `X-XSRF-TOKEN`;
      password changes, status changes, and role changes revoke the target's sessions.
      Verify: `TestCsrf`/`SecurityIntegrationTest` CSRF and session-revocation cases.
- [ ] No pagination or CORS in the MVP; these are documented as out of scope.
      Verify: review.

## Architecture

- [ ] Model and service tests run without a Spring context.
      Verify: those test classes import no Spring test annotations; plain JUnit/Mockito.
- [ ] No forbidden framework dependency leaks into `model`, `repository`, `service`, `dto`, or `exception`.
      `AccountService` uses only Spring Security's `PasswordEncoder` interface; services never read
      `SecurityContextHolder`.
      Verify: `./scripts/verify-architecture.sh`.
- [ ] Every task and workflow-state repository method and route is accessible-project/project-scoped; no unscoped lookup
      exists.
      Verify: review + arch guard + service tests.
- [ ] Persistence, web, REST, and security integration tests pass.
      Verify: `./gradlew test`; `./gradlew integrationTest` where Docker exists.
- [ ] Both controller styles call services only; no repository/JPA access in either.
      Verify: review + arch guard.
- [ ] Page and REST controllers live in `controller`, do not import each other, and each advice is scoped
      with `assignableTypes` (page advice scoped to all page controllers; REST advice includes `UserController`).
      Verify: `./scripts/verify-architecture.sh` + review.
- [ ] All database access goes through `ProjectRepository`, `TaskRepository`, `WorkflowStateRepository`, or
      `UserRepository`; only `UserRepository.UserCredentials` reads `password_hash` and it never leaves
      persistence/auth/password-verification code.
      Verify: grep for Spring Data usage outside `repository`; arch guard credential checks.
- [ ] Services map entities to DTOs; controllers never see entities; `model` imports neither Thymeleaf nor
      Jackson.
      Verify: arch guard + review.
- [ ] The schema has `users` (V2, V8 email/unique indexes, V9 `PROJECT_MANAGER` role), project ownership (V3),
      `project_members` (V9), project prefix/counter and
      ticket numbers (V4), per-project `workflow_states` plus task `state_id` (V5–V6), and ticket
      metadata/user references (V7). Every project has one owner and at least one workflow state; tasks have no
      owner column.
      Verify: `flyway_schema_history` has V1–V9; review `build.gradle` and the migrations.
- [ ] Spring Security 7 wiring lives in `config` (`SecurityConfig`, `SecurityCurrentUserProvider`,
      `SecuritySessionRevocation`, `ApiAuthenticationEntryPoint`, `ApiAccessDeniedHandler`,
      `SecurityProblemResponse`, `CsrfCookieFilter`, `AdminBootstrapProperties`, `InitialAdminBootstrap`);
      no `@Autowired` in `src/main`; constructor injection only.
      Verify: `./scripts/verify-architecture.sh` + review.

## Quality and documentation

- [ ] `./gradlew check` is green.
- [ ] `./scripts/verify-architecture.sh` is green.
- [ ] Each accepted decision has an ADR; no undocumented deviation from `PLAN.md` (ADR-0024–0026 cover
      Spring Security/accounts, initial-admin bootstrap, owner isolation, and RBAC/membership (ADR-0027);
      ADR-0016 marked superseded).
- [ ] `docs/architecture/README.md` matches the actual package map and both route sets.
- [ ] `docs/architecture/ERD.md` matches the V1–V9 schema and the `model` package.
- [ ] `docs/api/openapi.yaml` matches the implemented `/api/v1` routes and post-issue-#6 schemas (Phase 5).
- [ ] `docs/development.md` reproduces a working environment from scratch, including security/session env vars,
      the page walkthrough, and curl examples with session + CSRF flow.
- [ ] `PLAN.md` status reflects reality.
- [ ] No secrets, `.env`, or local credentials are committed.

## Known constraints (documented, not defects)

| Constraint | Record |
| --- | --- |
| Integration tests use local `kanban_test` by default | ADR-0006 |
| JPA entities are the model; no separate domain model | ADR-0012 |
| Optimistic locking deferred | ADR-0012 consequences |
| Constructor injection only; no `@Autowired` in `src/main` | ADR-0013 |
| One implicit board per project, no board table | ADR-0007 |
| Priority does not order or filter | ADR-0008 |
| No archive/undo for project deletion | ADR-0009 |
| Two delivery surfaces; only `/api/v1` is a REST contract | ADR-0011 |
| Page mutations use POST-redirect-GET; HTML forms include hidden `_csrf`; API mutations echo the `XSRF-TOKEN` cookie in `X-XSRF-TOKEN` | ADR-0011, ADR-0024 |
| Session form login accepts username or email case-insensitively; BCrypt-only password storage; no OAuth2/LDAP/MFA/password reset | ADR-0024 |
| Account management is page-only in `v1`; no REST account/admin endpoints; no hard delete; admins never set passwords | ADR-0024 |
| Initial admin is provisioned from `KANBAN_ADMIN_*` only when no `ADMIN` exists; invalid/missing values fail startup; legacy local-user projects adopt into it | ADR-0025 |
| Projects belong to exactly one user; project access is owner + `project_members` + global `ADMIN`; `ADMIN`/`PROJECT_MANAGER` manage projects and may auto-add outsider assignees; regular members assign only accessible accounts; unassignment keeps membership; member removal stays allowed with a referenced-ticket warning; `USER` modifies only own tickets; inaccessible ids 404, forbidden actions 403 | ADR-0015, ADR-0026, ADR-0027 |
| Workflow states are per-project rows; at least one state; in-use removal returns 409 | ADR-0019 |
| Ticket prefixes are immutable and unique; numbers are project-local and allocated under a project lock | ADR-0020 |
| Only `UserSummaryResponse(id, username)` crosses `/api/v1`; `AccountResponse` is page-model only; `password_hash` never leaves persistence/auth code | ADR-0021, ADR-0024 |
| JSON API lives under `/api/v1` and evolves in place before first release; no pagination or CORS yet | ADR-0018, ADR-0022, ADR-0011 |
| Drag-and-drop is a progressive enhancement over POST forms; cross-column drag appends to the end and reorder is within-column only; position writes lock the project row | ADR-0023 |
| Board layout is viewport-pinned with inner column scrolling; project modals scroll internally | ADR-0023 |

## Verification commands

```bash
./gradlew check
./scripts/verify-architecture.sh
./gradlew integrationTest   # Docker only
./gradlew bootRun           # smoke: register/login, projects walkthrough + session/CSRF curl flow
```
