# Kanban Board — Agent Guide

Multi-project Kanban board with Spring Security authentication, account management, a server-rendered
Thymeleaf UI, and a JSON REST API. Every project owns one implicit board whose ordered columns are per-project
`workflow_states` rows; new projects start with seven default states (Backlog, To Do, In Progress, Review,
Verification, Blocked, Done) and can customize them. Tickets carry human-readable keys (`PREFIX-N`), type,
priority, optional story points, and user references for assignee, reporter, and tester. **Access is
role-based and membership-scoped** (ADR-0027): project access belongs to the owner, explicit
`project_members`, and global `ADMIN`; `ADMIN`/`PROJECT_MANAGER` manage projects; `USER` accounts modify only
tickets they reported. Assignment targets must be active accounts with project access unless an
`ADMIN`/`PROJECT_MANAGER` auto-adds an outsider as a member; unassignment never removes membership, and member
removal stays allowed with a ticket-reference warning. Inaccessible ids behave as missing (404);
accessible-but-forbidden actions return 403. Built as a Spring Boot Layered Architecture application.

**Stack:** Java 25 LTS · Spring Boot 4.0.10 · Spring Security 7 · Gradle 9.9.2 · PostgreSQL 18 · Spring Data
JPA / Hibernate 7 · JPQL · Flyway · Spring MVC (Thymeleaf + REST/JSON) · Bootstrap 5 · RFC 9457
`ProblemDetail` · JUnit 5 · Mockito · Testcontainers (optional, Docker required).

## Status

| Phase | State | Notes |
| --- | --- | --- |
| 0 — Environment | ✅ done | Java 25.0.5.1, Gradle 9.9.2, Boot 4.0.10, PostgreSQL 18.6, Flyway history created |
| 1 — Foundation & architecture | ✅ done | PR #1: build, datasource, layered packages, ADR-0012–0016, ERD, V1–V3 schema, architecture guard |
| 2 — Backend | ✅ done | `Project`/`WorkflowState`/`Task`/`User`/`ProjectMember` model, repositories + JPQL, services, DTOs, tests; extended by issue #5 workflow/ticket/metadata work, issue #6 accounts, and issue #7 RBAC/membership (`ProjectAccessPolicy`, `ProjectMemberService`) |
| 3 — Web UI | ✅ done | Thymeleaf page controllers, form DTOs, workflow state builder, dynamic board columns, ticket metadata modals, vendored Bootstrap 5.3.9, scoped page advice, MockMvc page tests; UX follow-up adds custom `kb-*` styling, scrollable modals, viewport-pinned board scrolling, in-place workflow editing on the board, and drag-and-drop / within-column task reordering (ADR-0023) |
| 4 — REST API | ✅ done | `/api/v1` JSON controllers including `GET /api/v1/users`, request/response DTOs, scoped `RestExceptionHandler` with conflicts, authenticated/CSRF-protected endpoints, slice + full-path tests; shipped before phase 3 |
| 5 — API contract | ⬜ not started | OpenAPI spec, example payloads, error catalog for the post-issue-#5 `v1` contract |
| 6 — Quality | ⬜ not started | Full test pyramid, ADRs, docs |

Issue #5 enhancements are implemented: per-project workflow states (ADR-0019), ticket keys and numbering
(ADR-0020), read-only ticket user references and metadata (ADR-0021), and pre-release `v1` evolution
(ADR-0022).

Issue #7 RBAC/membership is implemented on `enhancement/7-role-based-access-control`: three roles
(`USER`, `PROJECT_MANAGER`, `ADMIN`), `V9` role check and `project_members` table, service-layer
`ProjectAccessPolicy` for project/ticket/membership authorization, member API/page routes, role-aware
assignee/tester pickers, assignment auto-membership for managers/admins, member-removal ticket-reference
warnings, role-gated UI, and ticket reporter ownership (ADR-0027).

Issue #6 security is implemented on `enhancement/6-spring-security-authentication`: Spring Security session
authentication with username-or-email login, BCrypt-only password hashing, registration, self-service profile
(email/password), admin account management (`/admin/users`), CSRF protection, session revocation, initial-admin
startup bootstrap, and strict owner isolation (amended by issue #7 role-based access). Flyway migrations run
through `V9` (ADR-0024, ADR-0025, ADR-0026, ADR-0027). The branch is based on `enhancement/5-project-task-enhancement` and should be rebased/retargeted
onto `main` once issue #5 merges.

## Commands

| Task | Command |
| --- | --- |
| Run tests | `./gradlew test` |
| Full check | `./gradlew check` |
| Run the app | `./gradlew bootRun` |
| Create local DB/role | `./scripts/dev-db.sh` |
| Guard the dependency rule | `./scripts/verify-architecture.sh` |
| Testcontainers tests (Docker) | `./gradlew integrationTest` |

There is no Docker/Podman on this machine right now. Testcontainers tests are tagged `testcontainers` and are
excluded from `./gradlew test`.

Setup requires `KANBAN_DB_USERNAME` and `KANBAN_DB_PASSWORD` in the process that launches the app: run
`./scripts/dev-db.sh` and `./gradlew bootRun` from a shell that exports them, or set them in the IDE run
configuration's Environment variables (IDE run configs do not inherit `.bashrc`/exported variables). `dev-db.sh`
requires a superuser and prints the exports it expects. The app hardcodes `localhost:5432/kanban_db`; only
username/password (and `KANBAN_TEST_DB_NAME` for tests) come from env.

## Architecture law (Layered)

Spring Boot layered packages under `com.example.kanban`:

```
controller ──> service ──> repository ──> model ──> database
     │             │            │
     └──> dto <────┘            └──> model
config ──> security wiring, CurrentUserProvider, session revocation, admin bootstrap, Clock
exception <── thrown by services, mapped by controllers
```

`controller`, `service`, `repository`, `model`, `dto`, `exception`, and `config` are the only layers.
The board is a projection of a project's ordered workflow states and tasks; there is no `board` table or
entity. `WorkflowState` is a per-project entity, not a global enum.

Dependencies point inward. Forbidden cells are marked:

| From \ To | Model | Repository | Service | DTO | Exception | Controller | Config |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Model | — | forbidden | forbidden | forbidden | forbidden | forbidden | forbidden |
| Repository | allowed | — | forbidden | forbidden | forbidden | forbidden | forbidden |
| Service | allowed | allowed | — | allowed | allowed | forbidden | forbidden |
| DTO | allowed (enums) | forbidden | forbidden | — | forbidden | forbidden | forbidden |
| Exception | forbidden | forbidden | forbidden | forbidden | — | forbidden | forbidden |
| Controller | allowed (enums) | forbidden | allowed | allowed | allowed | — | forbidden |
| Config | allowed | allowed | allowed | allowed | allowed | allowed | — |

Rules:

1. Controllers never call repositories directly; they go through services.
2. Services never import Spring MVC, Jackson, Thymeleaf, or controller/config classes. `AccountService` uses
   only Spring Security's `PasswordEncoder` interface for hashing.
3. Model (JPA entities) never contain Spring MVC/Thymeleaf annotations; only JPA/Jakarta annotations.
4. DTOs never become entities. Services map entities ↔ DTOs; entities never leave the service layer.
5. Persistence mapping happens only in `repository` and `model`.
6. Every business operation is a service method; controllers delegate to services.
7. All database access goes through Spring Data repositories. `UserRepository` supports account writes
   (registration/profile/admin/bootstrap) and exposes the narrow `UserCredentials` projection for
   authentication/password-verification only; controllers/DTOs never see credentials.
8. Source dependencies must point inward; `scripts/verify-architecture.sh` enforces the mechanical part.
   `SecurityContextHolder` is read only in `config.SecurityCurrentUserProvider`.
9. Every project belongs to exactly one user (`projects.owner_id`); a user may own zero or many projects.
   Project access is granted to the owner, explicit `project_members` rows, and global `ADMIN` (ADR-0027).
   Tasks inherit project access through their project and have no `owner_id`. Inaccessible ids return the same
   404 as missing ids; accessible-but-forbidden actions return 403. Only `ADMIN` and `PROJECT_MANAGER` create,
   update, or delete projects; `USER` accounts may modify only tickets they reported. Project managers manage
   only projects they own or belong to. Assignment targets must be existing active accounts: regular members
   may choose only accounts that already have project access, while `ADMIN`/`PROJECT_MANAGER` may target an
   outsider and auto-add one explicit membership row; unassignment never removes membership.
10. Every project has at least one ordered workflow state. Every task belongs to exactly one project and one
    workflow state from that project; task and workflow-state access are project-scoped, never global.
11. A task or workflow state from another project, or any task/project/member in an inaccessible project, is
    reported as missing (404), never fetched or modified. Ticket mutation by an accessible `USER` on a ticket
    reported by another account returns 403. Assignment by an accessible `USER` to an outsider is a 400 field
    validation error; active outsider targets for `ADMIN`/`PROJECT_MANAGER` become project members
    automatically, and unassignment clears references only.
12. Task positions are scoped to `(project, stateId)`; workflow-state positions are ordered `0..n-1` per
    project. Priority never participates in ordering.
13. Page controllers and REST controllers live in the same `controller` package; they share services and DTOs
    but never import each other. Error advices are scoped with `assignableTypes`, not `basePackages`, because
    both controller styles share the package.

## Non-negotiables

- **Base package:** `com.example.kanban`.
- **Layered packages:** `config`, `controller`, `dto`, `exception`, `model`, `repository`, `service`.
  Each package keeps its `package-info.java`.
- **Model (JPA entities):** `@Entity`, `@Table`, `@Id`, `@Column`, `@Enumerated(EnumType.STRING)` are allowed
  only in `model`. Entities are data carriers with mapping and simple state helpers (timestamps, ticket-counter
  increment, email/password-hash/enabled/role changes); business rules live in services.
- **No Lombok anywhere;** use records for DTOs and explicit code for entity classes.
- **Services:** `@Service` with constructor injection. **Do not use `@Autowired` in `src/main`** on fields,
  setters, or constructors — rely on Spring's constructor-based dependency injection (a single constructor is
  autowired by default). Test classes may use `@Autowired` only for MockMvc/framework fixtures, or constructor
  injection with `@TestConstructor`.
- **Transactions:** `@Transactional` on service methods that mutate or perform more than one repository read;
  use `readOnly = true` for multi-read queries. A single repository read (`findById`, `findAll`, scoped
  lookups) needs no service annotation because Spring Data's repository method is already read-only
  transactional. No `TransactionTemplate` decorators, no transactions on controllers.
- **DTO boundary:** services accept request DTOs and return response DTOs. Controllers never import or return
  JPA entities; page model attributes and JSON bodies contain DTOs only. DTOs may use model enums only.
- **Schema:** Flyway only. Current schema is `V1`–`V9`; `ddl-auto: validate`; never `create`, `create-drop`, or
  `update`. Never edit an applied migration — add the next numbered one.
- **Users and credentials:** Spring Security is integrated (ADR-0024). Passwords are stored only as BCrypt
  hashes; plaintext passwords never persist, log, or leave form/request/service boundaries. `User` has no
  password-hash getter; `UserRepository.UserCredentials` is the only projection that reads `password_hash` and
  stays in authentication/password-change code. `password_hash` never appears in DTOs, page models, templates,
  or JSON. `UserSummaryResponse(id, username)` is the only public user shape crossing HTTP; `AccountResponse`
  is page-model only.
- **Accounts and roles:** Self-registration (`/register`) creates enabled `USER` accounts. Roles are `USER`,
  `PROJECT_MANAGER`, and `ADMIN`. Self-service `/account` updates own email and verifies current password before
  changing the password; password/status/role changes revoke all target sessions via `SessionRevocation`.
  Admin `/admin/users` lists accounts and changes status/role only; admins cannot disable/change their own
  role, disable/demote the last active `ADMIN` (guardrail counts only `ADMIN` accounts), set passwords, or
  hard-delete accounts. Account management is page-only in `v1`; no REST account/admin endpoints. Usernames are
  3–30 chars `[A-Za-z0-9._-]+` unique case-insensitively; emails are trimmed lower-case ≤254 unique
  case-insensitively; passwords are ≥15 chars, ≤72 UTF-8 bytes, and must not match
  `src/main/resources/common-passwords.txt`.
- **Authentication and sessions:** Form login accepts username or email case-insensitively via
  `UserRepository.findCredentialsByLogin` + `BCryptPasswordEncoder`. Unauthenticated page requests redirect to
  `/login`; `/admin/**` requires `ROLE_ADMIN`; unauthenticated `/api/**` returns `401` ProblemDetail; denied or
  CSRF-invalid `/api/**` returns `403` ProblemDetail. `changeSessionId` fixes sessions on login; session
  timeout is `${KANBAN_SESSION_TIMEOUT:30m}`; cookie is HttpOnly/SameSite=Lax and Secure by default
  (`${KANBAN_SESSION_COOKIE_SECURE:true}`, set `false` only for plain HTTP local development). `POST /logout`
  (never GET) invalidates the session and deletes
  `JSESSIONID`/`XSRF-TOKEN`.
- **CSRF:** CSRF protection is always on. HTML forms include Spring Security's hidden `_csrf` token; API
  clients echo the `XSRF-TOKEN` cookie in the `X-XSRF-TOKEN` header (`csrf.spa()` + `CsrfCookieFilter`).
  Missing/invalid tokens fail with `403` (ProblemDetail for API). Tests use `support.TestCsrf.csrf()` in
  full-context tests because `.with(csrf())` mutates the shared filter chain.
- **Initial admin:** `InitialAdminBootstrap` provisions the first `ADMIN` from `KANBAN_ADMIN_*` when none
  exists; missing/invalid values then fail startup on purpose. Existing `ADMIN` makes it a no-op without
  validating values. Legacy local-user projects are transferred to the first admin. Test profile disables the
  bootstrap and seeds accounts via `AccountFixture`; no production seed migration (ADR-0025).
- **Access control:** every project has exactly one owner via `projects.owner_id` (V3, ADR-0015, ADR-0027);
  explicit membership lives in `project_members` (`V9`). Access = owner + explicit members + global `ADMIN`.
  `ProjectAccessPolicy` is the single authorization authority: `ADMIN`/`PROJECT_MANAGER` create/update/delete
  projects (a manager must be owner/member); owner/`ADMIN`/accessible `PROJECT_MANAGER` manage members; `USER`
  accounts update/delete/move/reorder only their own reported tickets (`403` otherwise). Assignment targets must
  be existing active accounts; regular members may target only accounts with existing project access
  (`InvalidRequestException` → 400 field error for outsiders), while `ADMIN`/`PROJECT_MANAGER` may target an
  active outsider and auto-add one `project_members` row unless the account already has access (owner/global
  `ADMIN`/member); unassignment never deletes membership. Member removal is always allowed even with project
  ticket references; the Members modal warns with counts. `ADMIN` uses global project lookups; others use
  owner-or-member accessible lookups. Inaccessible ids are `404`. Never take `owner_id`, `reporterId`, or roles
  from a request DTO; resolve owner/reporter/role through `CurrentUserProvider` (including
  `currentUserRole()`), and never read `SecurityContextHolder` outside `config`. Tasks inherit access through
  their project and get no `owner_id`.
- **IDs and ticket keys:** UUIDs are assigned by Hibernate through
  `@GeneratedValue(strategy = GenerationType.UUID)` on the `@Id` field. Services never generate or accept ids
  (ADR-0017). Ticket keys are a second, human-readable identifier: `project_prefix` is required on create,
  normalized uppercase, unique across projects, and immutable; `ticket_number` starts at 1 per project, is
  unique per project, and immutable; creation locks the project row (`PESSIMISTIC_WRITE` via the accessible
  lock) and increments `ticket_counter`; the key is derived as `projectPrefix + "-" + ticketNumber`, never
  stored (ADR-0020).
- **Time:** entities own their timestamps. Constructors set `createdAt` and `updatedAt` from `Instant.now()`;
  `touch()` refreshes `updatedAt` on mutation. `java.time.Clock` is injected only where non-entity time is
  needed, such as `LocalUserBootstrap` historical use; `Clock` remains a config bean (ADR-0017).
- **Workflow states:** per-project `workflow_states` rows with `project_id`, trimmed non-empty name (≤80),
  case-insensitively unique per project, and `position`. Every project has at least one state; defaults are
  Backlog, To Do, In Progress, Review, Verification, Blocked, Done, defined once in
  `WorkflowStateDefaults.NAMES` and shared by project creation and the create-project page form. Project
  create accepts an ordered state list or uses the defaults; update can rename/reorder/add states and remove
  only task-free states (in-use removal is 409). Positions are normalized to `0..n-1`. Tasks reference
  `state_id`, so renaming a state never rewrites tasks (ADR-0019).
- **Task metadata:** `priority` enum `LOW/MEDIUM/HIGH/URGENT` defaults to `MEDIUM`; `type` enum
  `EPIC/STORY/TASK/BUG/ENHANCEMENT/SUB_TASK` defaults to `TASK`; both persist as enum names and have matching
  DB checks. `story_points` is optional and `>= 0`. `assignee_id` and `tester_id` are optional existing active
  user ids; null clears them on update without changing membership. Targets must have project access unless
  the caller is `ADMIN`/`PROJECT_MANAGER`, who auto-adds an outsider as a member; a regular member targeting an
  outsider gets a 400 field error. `reporter_id` is required, resolved from `CurrentUserProvider` on create,
  never accepted from a request DTO, and immutable afterwards. A missing or disabled user id is a validation
  failure (400). Null `priority`/`type` keeps the existing value on update; the update API requires a priority
  (ADR-0021).
- **Projects own boards.** One implicit board per project; there is no board table or board entity. Columns
  are ordered by workflow state `position`; cards by task `position` within each `(project, stateId)`.
- **Scoping:** every task and workflow-state operation takes a `projectId`, resolves the accessible project
  first (owner, explicit `project_members`, or global `ADMIN`), and then uses project-scoped repository methods
  only. Inaccessible, cross-project, or missing access is 404; accessible-but-forbidden actions are 403.
- **Priority:** required enum, default `MEDIUM`, persisted as a string. Never use it for ordering or filtering
  in the MVP.
- **Project deletion:** explicit application-level cascade (tasks, then workflow states, then project members,
  then project) in one `@Transactional` service method; FKs are `ON DELETE RESTRICT`; the UI confirms with the
  task count, and the API exposes it on the list.
- **Positions:** 0-based per `(project, stateId)`, append-to-end on create/move, gaps tolerated. Create starts
  in the project's first workflow state; create, move, and within-column reorder all lock the accessible
  project row (`ProjectAccessPolicy.lockAccessibleProject`, `PESSIMISTIC_WRITE`) so position allocation and
  reindexing serialize per project. A move reads
  `nextPosition` before changing the task's state because a JPQL read auto-flushes pending changes; same-state
  moves are no-ops and do not touch `updatedAt`. Within-column reordering uses `TaskService.reorderTask`
  (`PUT .../tasks/{taskId}/position` or page `POST .../position`): `position` is the zero-based final index
  after removing the task from its column, invalid indexes are `400`, and the column is normalized to `0..n-1`
  while touching only moved/changed tasks (ADR-0023).
- **Controllers:** two styles in `controller`. `@Controller` renders Thymeleaf pages (projects, board, auth,
  account, admin); `@RestController` serves JSON under `/api/v1`. Both call services only. The REST surface
  includes the read-only `GET /api/v1/users` directory and nested project member routes
  (`GET/POST /api/v1/projects/{p}/members`, `DELETE .../members/{userId}`); there is no REST user/account
  mutation endpoint. `CurrentUserAdvice` adds the signed-in profile DTO to page models for the navbar.
- **Web:** POST-redirect-GET for mutations, form DTOs validated with `BindingResult`, `th:text` only for user
  content, no business rules in templates. Role gating is presentation only (services enforce): create/edit/
  delete project controls and board **Edit workflow** render only for `ADMIN`/`PROJECT_MANAGER`; non-modifiable
  ticket cards render read-only (no drag/move/reorder/edit/delete, `draggable="false"`, with notice); task
  modals load assignee/tester options from `assignableUsers` (regular members see project-accessible active
  accounts; `ADMIN`/`PROJECT_MANAGER` see all active accounts plus the auto-membership hint) while `userNames`
  still resolves display names; the board Members modal (`fragments/project-members-modal.html`) lists members
  on accessible boards, shows add/remove controls only for member managers (`canManageMembers`,
  `addableMembers`), and warns with `memberTicketReferences` counts when a member is referenced by project
  tickets while keeping removal available. Drag JS ignores non-modifiable cards. Only `model.Priority`,
  `model.TaskType`, and `model.UserRole` enums may be imported by
  controllers/service DTOs; never JPA entities. Project create maps duplicate-prefix
  failures to a field error; project update binds one `states` list of `{ id, name }` rows
  (`states[i].id`/`states[i].name`), so ids stay paired with their names, and maps invalid state lists and
  in-use-state removal to field errors through the shared `ProjectEditRequests.updateProject` helper used by
  both the projects page and the board. The board exposes **Edit workflow** in place via the shared project
  edit modal posting to `/projects/{projectId}/board/edit`. Custom `kb-*` CSS owns the visual system;
  Bootstrap provides modal behavior only. Drag-and-drop and Move up/down submit the existing move/reorder
  forms; the last card/member actions are fallbacks, not JS business logic. All mutation forms (including
  logout, account, admin, and register) carry the hidden CSRF token.
- **API:** resource-oriented paths under `/api/v1`; no verbs in paths; task and member resources always nest
  under their project. State changes use `PUT .../state` with `{ "stateId": "<uuid>" }` (append-to-end).
  Reordering within the current state uses `PUT .../position` with `{ "position": <index> }` (ADR-0023).
  Project membership uses `GET/POST /api/v1/projects/{p}/members` (`{ "userId": "<uuid>" }`; add returns `201`
  + `Location` `/api/v1/projects/{p}/members/{userId}` and `{ "id": "<memberRowId>" }`) and
  `DELETE /api/v1/projects/{p}/members/{userId}` (`204`); member JSON is
  `ProjectMemberResponse(id, projectId, userId, username, createdAt)`. All API requests require authentication;
  mutations require CSRF. The API is pre-release and evolves `/api/v1` in place (ADR-0022); after the first
  release, additive changes stay in `v1` and breaking changes add `/api/v2` (ADR-0018).
- **Status codes:** `200` for reads/updates, `201` + `Location` for create, `204` for delete, `400` for
  validation/malformed input/`InvalidRequestException` (including owner/duplicate/unknown member adds, disabled
  or outsider assignment targets for regular members), `401`
  for unauthenticated `/api/**`, `403` for forbidden/CSRF-invalid `/api/**` (role or ticket-reporter denial on an
  accessible project), `404` for missing, cross-project, or inaccessible resources (including missing member
  rows), `409` for duplicate project prefix or removing an in-use workflow state, `415` for an unsupported
  media type.
- **Errors:** two advices in `controller`, each scoped with `assignableTypes` and ordered first
  (`@Order(Ordered.HIGHEST_PRECEDENCE)`): the page advice renders `error/400`/`error/403`/`error/404`/`error/409`
  for page controllers; the REST advice returns RFC 9457 `ProblemDetail` for `ProjectController`,
  `TaskController`, `BoardController`, and `UserController`. The page advice maps `ForbiddenOperationException`
  → `error/403` and `ProjectMemberNotFoundException` → `error/404`; the REST advice maps the same to `403`
  (`https://kanban.example/errors/forbidden`) and `404` (`.../not-found`) `ProblemDetail`. Ordering matters for
  both, because Boot's general `ProblemDetailsExceptionHandler` also maps binding and type-mismatch failures;
  framework failures neither advice declares fall through to Boot and still use `application/problem+json`. Neither advice leaks stack
  traces or SQL. Security handlers return `401`/`403` `ProblemDetail` for `/api/**`. Services signal
  business-rule validation failures with `InvalidRequestException`; a bare `IllegalArgumentException` is
  never mapped and surfaces as a server error.
- **Validation:** `@Valid` form and request DTOs, backed by service-level validation in `TextValidation` as the
  last boundary: project name (`Project.MAX_NAME_LENGTH`), project/task descriptions
  (`Project.MAX_DESCRIPTION_LENGTH` / `Task.MAX_DESCRIPTION_LENGTH`, 2000), task title
  (`Task.MAX_TITLE_LENGTH`), workflow state name (`WorkflowState.MAX_NAME_LENGTH`), and workflow state count
  (`WorkflowState.MAX_STATES_PER_PROJECT`, 20) share the entity constants, so a service call cannot exceed the
  limits. The service maps request DTOs to entities and entities to response DTOs; controllers map HTTP input to
  DTOs and DTOs to page models.

## Learning goals (Spring internals)

This project is also a Spring learning vehicle. Prefer explicit, idiomatic Spring over magic:

- **Constructor injection.** Dependencies are `private final`, set once in the constructor, and easy to pass
  as mocks in unit tests. With one constructor, Spring injects it without `@Autowired`.
- **Component scanning.** `@SpringBootApplication` enables it; `@Service`, `@Repository`, `@Controller`, and
  `@RestController` become beans. Plain classes do not.
- **Proxy-based transactions.** `@Transactional` works when the call enters the bean from outside. A
  self-invocation (`this.otherMethod()`) bypasses the proxy; keep public service methods as transaction entry
  points.
- **MVC handler mapping.** `DispatcherServlet` maps requests to controller methods. `@Controller` returns view
  names; `@RestController` writes JSON. Advice scoping decides which error representation wins.
- **Security filter chain.** Spring Security runs its filter chain before `DispatcherServlet`; form login,
  logout, session management, CSRF, and 401/403 handling are wired in `config.SecurityConfig`. Services never
  depend on `SecurityContextHolder`; `SecurityCurrentUserProvider` adapts the authenticated principal.
- **Singleton, stateless services.** Request state belongs in DTOs and form objects, never in service fields.

## Out of scope for the MVP

OAuth2/LDAP or multi-factor authentication, password reset / email verification, changing usernames,
REST account/admin endpoints, hard-deleting accounts, multi-instance shared session registry, multiple boards
per project, cross-column insertion at an arbitrary index (cross-column moves append to the end), priority
ordering/filtering, changing or aliasing a project's ticket prefix, per-state categories or WIP limits, a
state-removal workflow that reassigns tasks instead of blocking in-use removal, due dates, labels, comments,
activity history, notifications, pagination, CORS, project name uniqueness, archiving, soft delete. API
versioning is not out of scope: the JSON API lives under `/api/v1` and evolves in place until first release
(ADR-0018, ADR-0022). Design so the remaining items can be added, but do not build them.

## Harness

- Plan: `PLAN.md` at the repository root (roadmap, status, decisions, DoD).
- Architecture: `docs/architecture/README.md`; decisions in `docs/architecture/ADR-*.md`; ERD in
  `docs/architecture/ERD.md`.
- Skills: `.opencode/skills/<id>/SKILL.md` (layered-architecture, spring-boot, persistence, thymeleaf,
  rest-api, testing, project-board, adr).
- Commands: `/phase <n>`, `/verify`, `/adr`.
- Read-only subagents: `architect`, `reviewer`.
- Layout notes: `.opencode/README.md`.

## Working agreement

1. Read this plan; pick one phase; read the layer skill.
2. Write tests with the code, never later.
3. Run the gate; do not start the next phase in the same change set.
4. Update the status table only after the gate passes.
5. If code and plan disagree, stop and record the decision in an ADR.
6. Keep this file, `PLAN.md`, and the skills consistent; stale instructions are bugs.
7. Never commit, amend, or rewrite history unless the user explicitly asks for it in that turn. Leave changes
   in the working tree (staged or unstaged) for the user to review and commit themselves.
8. Keep commits focused and small when you do commit. Split a change into the smallest commits that each build
   on their own; never mix unrelated concerns (feature, refactor, docs) in one commit, and do not let a single
   commit grow past a reviewable size. A pull request may contain several commits — one large commit is a
   review problem, not a packaging convenience.

## graphify

This project has a knowledge graph at graphify-out/ with god nodes, community structure, and cross-file relationships.

When the user types `/graphify`, use the installed graphify skill or instructions before doing anything else.

Rules:
- When graphify-out/graph.json exists, use the graph before your first grep, search or source-file read for a codebase question, and put this rule in every subagent prompt that explores code. For a precise structural lookup, run a terse `file:line` command — `graphify def NAME`, `graphify callers NAME` / `graphify callees NAME` (add `--depth 3` for callers of callers), `graphify chain FROM TO`, `graphify importers FILE`, `graphify tests NAME`, or `graphify outline FILE`; `callers` already cross-checks with rg, so do not grep again to confirm. Use `graphify query "<question>"` for a broad question about how a feature spans files. Read raw files only for the lines these commands point to. Use `graphify path "<A>" "<B>"` for relationships and `graphify explain "<concept>"` for focused concepts. When the answer is under a Markdown heading, `graphify section "<heading>"` prints that section's text, so the .md need not be opened. These return a scoped subgraph, usually much smaller than GRAPH_REPORT.md or raw grep output.
- Dirty graphify-out/ files are expected after hooks or incremental updates; dirty graph files are not a reason to skip graphify. Only skip graphify if the task is about stale or incorrect graph output, or the user explicitly says not to use it.
- If graphify-out/wiki/index.md exists, use it for broad navigation instead of raw source browsing.
- Read graphify-out/GRAPH_REPORT.md only for broad architecture review or when query/path/explain do not surface enough context.
- After modifying code, run `graphify update .` to keep the graph current (AST-only, no API cost).
- A committed graphify-out/graph.json is rewritten whole on every build, so a large diff to it in a pull request is expected. Do not flag it as churn or suggest skipping the graph rebuild or its hooks.
