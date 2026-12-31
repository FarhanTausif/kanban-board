# Architecture Overview

A multi-project Kanban board with a server-rendered Thymeleaf UI and a JSON REST API, built as a Spring Boot
Layered Architecture application. Authentication and sessions are handled by Spring Security with BCrypt
password hashing, CSRF protection, self-service account pages, admin account management, and an initial-admin
bootstrap from environment variables. Every project owns one implicit board whose ordered columns are
per-project `workflow_states` rows (seven defaults: Backlog, To Do, In Progress, Review, Verification,
Blocked, Done). Tickets carry human-readable keys (`PREFIX-N`), type, optional story points, and references to
users as assignee, reporter, and tester. **Access is role-based and membership-scoped**: project access
belongs to the owner, explicit `project_members`, and global `ADMIN`; only `ADMIN`/`PROJECT_MANAGER`
create/update/delete projects; `USER` accounts modify only tickets they reported. Assignment targets are active
accounts with project access unless an `ADMIN`/`PROJECT_MANAGER` auto-adds an outsider as a member;
unassignment never removes membership, and member removal stays allowed with a ticket-reference warning.
Inaccessible ids behave as missing (404); accessible-but-forbidden actions return 403 (ADR-0027). The core rule:
**source dependencies point inward.** Framework, database, security, and HTTP are details around a layered
service core.

**Diagrams:** the entity relationship diagram is in [ERD.md](ERD.md). Decisions are in
[ADR-0012](ADR-0012-layered-architecture.md) (layered architecture),
[ADR-0013](ADR-0013-constructor-injection.md) (constructor injection),
[ADR-0014](ADR-0014-users-table-ahead-of-spring-security.md) (users table groundwork),
[ADR-0015](ADR-0015-project-ownership.md) (project ownership),
[ADR-0016](ADR-0016-single-local-user.md) (superseded by 0024),
[ADR-0017](ADR-0017-hibernate-ids-and-entity-timestamps.md) (generated ids, entity-owned timestamps),
[ADR-0018](ADR-0018-api-url-versioning.md) (versioned `/api/v1` JSON surface; strict rule superseded
pre-release by ADR-0022),
[ADR-0019](ADR-0019-per-project-workflow-states.md) (per-project workflow states),
[ADR-0020](ADR-0020-human-readable-ticket-keys.md) (ticket keys and numbering),
[ADR-0021](ADR-0021-read-only-user-references.md) (ticket user references),
[ADR-0022](ADR-0022-pre-release-api-evolution.md) (pre-release `v1` evolution),
[ADR-0023](ADR-0023-drag-and-drop-task-reordering.md) (drag-and-drop and within-column reordering),
[ADR-0024](ADR-0024-spring-security-authentication.md) (security, BCrypt, CSRF, account management),
[ADR-0025](ADR-0025-initial-admin-bootstrap.md) (initial admin bootstrap), and
[ADR-0026](ADR-0026-strict-owner-isolation.md) (strict owner isolation, amended by ADR-0027), and
[ADR-0027](ADR-0027-role-based-access-control.md) (role-based access control and project membership).

## Layers

```
┌──────────────────────────────────────────────────────────────────────┐
│ Frameworks & drivers                                                 │
│  Spring Boot 4 · Spring Security 7 · Spring MVC (Thymeleaf + REST)   │
│  Jackson · Hibernate/JPA · PostgreSQL · RFC 9457 ProblemDetail       │
│  config  (composition root: SecurityConfig, Clock, CurrentUserProvider,│
│           session revocation, initial-admin bootstrap)               │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │ Controller layer                                               │  │
│  │ @Controller (pages/auth/account/admin) @RestController (/api/v1)│  │
│  │  ┌──────────────────────────────────────────────────────────┐  │  │
│  │  │ Service layer                                            │  │  │
│  │  │  ProjectService · TaskService · UserService · AccountService│
│  │  │  CurrentUserProvider · SessionRevocation                  │  │  │
│  │  │  ┌──────────────────────────────────────────────────────┐ │  │  │
│  │  │  │ Repository layer                                     │ │  │  │
│  │  │  │  ProjectRepository · TaskRepository                  │ │  │  │
│  │  │  │  WorkflowStateRepository · UserRepository            │ │  │  │
│  │  │  │  ┌──────────────────────────────────────────────────┐ │ │  │  │
│  │  │  │  │ Model layer                                      │ │ │  │  │
│  │  │  │  │ Project · Task · WorkflowState · User            │ │ │  │  │
│  │  │  │  │ Priority · TaskType · UserRole                   │ │ │  │  │
│  │  │  │  └──────────────────────────────────────────────────┘ │ │  │  │
│  │  │  └──────────────────────────────────────────────────────┘ │  │  │
│  │  └──────────────────────────────────────────────────────────┘  │  │
│  └────────────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────────┘
```

## Responsibilities

| Layer | Package | Question it answers | Key types |
| --- | --- | --- | --- |
| Model | `com.example.kanban.model` | What is a project, state, task, membership, or user account, and what is always true? | Entities `Project`, `WorkflowState`, `Task`, `ProjectMember`, `User`; enums `Priority`, `TaskType`, `UserRole` |
| Repository | `com.example.kanban.repository` | How is state stored and queried? | Accessible-scoped `ProjectRepository`, project-scoped `TaskRepository`/`WorkflowStateRepository`/`ProjectMemberRepository`, `UserRepository` with narrow credentials projection |
| Service | `com.example.kanban.service` | What operations does the system offer? | `ProjectService`, `TaskService`, `ProjectMemberService`, `UserService`, `AccountService`, `CurrentUserProvider`, `SessionRevocation`, `TextValidation`, `WorkflowStateDefaults` (public `NAMES` shared with the create form), package-private `WorkflowStateReconciler` and `ProjectAccessPolicy` |
| DTO | `com.example.kanban.dto` | What crosses the HTTP boundary? | Request/response records, page form records, `AccountResponse`, `UserSummaryResponse`, workflow state records |
| Controller | `com.example.kanban.controller` | How is a page or JSON response rendered? | `@Controller` (Thymeleaf pages/auth/account/admin), `@RestController` (`/api/v1`), scoped exception handlers, `CurrentUserAdvice` |
| Config | `com.example.kanban.config` | How is everything assembled? | `SecurityConfig`, `SecurityCurrentUserProvider`, `SecuritySessionRevocation`, `ApiAuthenticationEntryPoint`, `ApiAccessDeniedHandler`, `CsrfCookieFilter`, `AdminBootstrapProperties`, `InitialAdminBootstrap`, `AppConfig` (`Clock`) |
| Exception | `com.example.kanban.exception` | Which application failures are expected? | Missing/conflict/validation exceptions including `AccountNotFoundException`, `DuplicateAccountException`, `ForbiddenOperationException`, `InvalidRequestException` |

Both controller styles call the same service layer and never know the other exists. Services accept request
DTOs and return response DTOs; entities never leave the service layer. `UserService` is the read-only ticket
directory; `AccountService` owns registration, profile changes, admin status/role management, and initial-admin
provisioning. Account management is page-only in `v1`; `/api/v1` exposes only the read-only user directory
(ADR-0024).

## Dependency matrix

`→` means "may depend on". Anything not shown is forbidden.

```
config → model, repository, service, dto, exception, controller
controller → service, dto, exception (and model enums Priority/TaskType)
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
depends on `config`. Services never import Spring MVC, Thymeleaf, Jackson, JPA, controller, or config classes;
`AccountService` uses only Spring Security's `PasswordEncoder` interface for hashing. Controllers never import
JPA entities (`Project`, `Task`, `User`, `WorkflowState`) or repositories. `SecurityContextHolder` is read only
in `config.SecurityCurrentUserProvider`; services depend on `CurrentUserProvider`/`SessionRevocation` ports.

## Package map

```
com.example.kanban
├── KanbanBoardApplication
├── config           SecurityConfig, SecurityCurrentUserProvider, SecuritySessionRevocation,
│                    ApiAuthenticationEntryPoint, ApiAccessDeniedHandler, SecurityProblemResponse,
│                    CsrfCookieFilter, AdminBootstrapProperties, InitialAdminBootstrap, AppConfig (Clock)
├── controller       ProjectPageController, BoardPageController, AuthPageController, AccountPageController,
│                    AdminPageController, CurrentUserAdvice, ProjectController, TaskController,
│                    BoardController, UserController, PageExceptionHandler, RestExceptionHandler
├── dto              ProjectRequest, TaskRequest, MoveTaskRequest, ReorderTaskRequest, WorkflowStateRequest,
│                    AddProjectMemberRequest, ProjectMemberResponse, ProjectMemberForm,
│                    ProjectForm, ProjectEditForm, TaskForm, MoveTaskForm, ReorderTaskForm,
│                    CreateProjectRequest, UpdateProjectRequest, WorkflowStateInput,
│                    CreateTaskRequest, UpdateTaskRequest, AccountResponse, RegisterRequest, RegisterForm,
│                    UpdateEmailRequest, EmailForm, ChangePasswordRequest, ChangePasswordForm,
│                    InitialAdminRequest, AccountStatusForm, AccountRoleForm,
│                    ProjectResponse, ProjectSummaryResponse, TaskResponse, BoardResponse,
│                    BoardColumnResponse, WorkflowStateResponse, UserSummaryResponse, CreatedResponse
├── exception        ProjectNotFoundException, TaskNotFoundException,
│                    ProjectPrefixAlreadyUsedException, WorkflowStateNotFoundException,
│                    WorkflowStateInUseException, ProjectMemberNotFoundException, AccountNotFoundException,
│                    DuplicateAccountException, ForbiddenOperationException,
│                    InvalidRequestException
├── model            Project, WorkflowState, ProjectMember, Task, User entities;
│                    Priority, TaskType, UserRole enums
├── repository       ProjectRepository, TaskRepository, WorkflowStateRepository, ProjectMemberRepository,
│                    UserRepository, TaskRepository.ProjectTaskCount, UserRepository.UserCredentials
└── service          ProjectService, TaskService, ProjectMemberService, UserService, AccountService,
                     CurrentUserProvider, SessionRevocation, TextValidation, WorkflowStateDefaults,
                     WorkflowStateReconciler, ProjectAccessPolicy
```

## Request flows

**Security filter chain (all requests)**

```
request
  → Spring Security filter chain
      • public: /login, /register, /css/**, /js/**, /vendor/**, /favicon.ico, /error
      • /admin/** requires ROLE_ADMIN
      • everything else requires an authenticated session
  → CSRF: csrf.spa() cookie XSRF-TOKEN (readable) + header X-XSRF-TOKEN for API or hidden _csrf in forms;
          CsrfCookieFilter materializes the deferred cookie
  → /api/** unauthenticated: ApiAuthenticationEntryPoint → 401 application/problem+json
     /api/** denied/CSRF-invalid: ApiAccessDeniedHandler → 403 application/problem+json
     non-API unauthenticated: redirect to /login
     non-API denied: AccessDeniedHandlerImpl → error/403
  → session: IF_REQUIRED, changeSessionId on login, SessionRegistry + HttpSessionEventPublisher,
             maximumSessions(-1), expiredUrl /login?expired, timeout KANBAN_SESSION_TIMEOUT (default 30m)
```

**Login, logout, registration**

```
GET /login                          → login template (public); authenticated users redirect to /projects
POST /login (username or email)     → SecurityConfig formLogin + UserDetailsService
  → UserRepository.findCredentialsByLogin(trimmed login, case-insensitive)
  → KanbanUserDetails + BCryptPasswordEncoder.matches
  ← redirect /projects (success) or /login?error (bad/disabled/unknown credentials)
POST /logout                        → invalidate session, clear authentication, delete JSESSIONID +
                                      XSRF-TOKEN, redirect /login?logout (GET is not accepted)

GET /register                       → register template (public)
POST /register                      → AuthPageController (@Valid RegisterForm)
  → AccountService.register (write @Transactional)
  → normalize username/email, validate password; duplicate username/email → DuplicateAccountException
  → BCrypt encode password; save enabled USER
  ← redirect /login?registered; validation errors re-render register with field errors
```

**Self-service account page**

```
GET /account                        → AccountPageController → AccountService.currentAccount()
  → AccountResponse (id, username, email, role, enabled, createdAt; never password hash)
POST /account/email                 → AccountService.updateEmail (normalize, case-insensitive unique)
  ← redirect /account?updated or re-render with email field error
POST /account/password              → AccountService.changePassword
  → verify current password against UserRepository.UserCredentials hash
  → validate new password, encode BCrypt, save
  → SessionRevocation.revokeAll(userId) expires all registered sessions
  → invalidate current HttpSession
  ← redirect /login?passwordChanged; errors re-render with field errors
```

**Admin account management (page-only, `ROLE_ADMIN`)**

```
GET /admin/users                    → AccountService.listAccounts() (ADMIN checked in filter chain and service)
POST /admin/users/{id}/status       → AccountService.changeEnabled(id, enabled)
POST /admin/users/{id}/role         → AccountService.changeRole(id, role)
  guardrails: cannot disable/change own role; cannot disable/demote the last active ADMIN;
              no hard delete; no admin-set passwords; role/status changes revoke all target sessions
  ← redirect /admin/users; forbidden actions flash adminError; invalid role/status is rejected
```

**List projects (page and API; accessible-scoped)**

```
GET /projects  or  GET /api/v1/projects
  → ProjectPageController / ProjectController (authenticated)
  → ProjectService.listProjects (read-only @Transactional)
  → ProjectAccessPolicy: ADMIN uses findAllOrderedByName(); others use findAccessibleOrderedByUser(userId)
    (owner OR explicit project_members row)
  → TaskRepository.countByProjectIds(projectIds)     (one grouped JPQL query)
  → List<ProjectSummaryResponse> (includes projectPrefix, taskCount, updatedAt)
```

**Create project (API; page mirrors via form POST)**

```
POST /api/v1/projects
  → ProjectController (@Valid CreateProjectRequest)
  → ProjectService.createProject (write @Transactional)
  → ProjectAccessPolicy.requireCanCreateProject()    (ADMIN/PROJECT_MANAGER only; else 403)
  → owner = CurrentUserProvider.currentUserId()
  → normalize/validate projectPrefix and name (InvalidRequestException → 400)
  → default workflow states unless request supplies an ordered list
  → ProjectRepository.existsByProjectPrefix(prefix)  (else 409; global uniqueness)
  → Project(owner, prefix, name, description)
  → ProjectRepository.saveAndFlush(project)
    (a concurrent loser's uq_projects_project_prefix violation → ProjectPrefixAlreadyUsedException → 409)
  → WorkflowStateRepository.saveAll(default/user states)
  ← 201 Created, Location, CreatedResponse
```

The prefix is required, unique, uppercase, 2–10 letters/digits starting with a letter, and immutable after
creation. Descriptions are capped at 2000 characters. If `workflowStates` is omitted, the seven predefined
states are created; if present, it must contain at least one and at most 20 non-blank names with no duplicate
names case-insensitively.

**Update project and workflow states (accessible-scoped)**

```
PUT /api/v1/projects/{p}  or  POST /projects/{p}
  → ProjectService.updateProject (write @Transactional)
  → ProjectAccessPolicy.requireAccessibleProject(p) (inaccessible/missing → 404)
  → ProjectAccessPolicy.requireCanManageProject()   (accessible USER → 403)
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

**Create task (page and API; accessible-scoped)**

```
POST /projects/{p}/tasks  or  POST /api/v1/projects/{p}/tasks
  → BoardPageController / TaskController (@Valid form/request)
  → TaskService.createTask (write @Transactional)
  → ProjectAccessPolicy.lockAccessibleProject(p) (PESSIMISTIC_WRITE lock on admin or accessible project; else 404)
  → WorkflowStateRepository.findByProjectIdOrderByPositionAsc(p) first state
  → validate title, storyPoints >= 0
  → reconcileAssignment: assignee/tester must be existing active accounts; regular members may only target
    accounts with project access; ADMIN/PROJECT_MANAGER outsider targets auto-add one project_members row
  → defaults: priority = MEDIUM when null, type = TASK when null
  → reporter = ownerId (CurrentUserProvider)
  → TaskRepository.nextPosition(p, initialState.id)
  → project.nextTicketNumber()                    (counter increment under lock)
  → taskRepository.save(task)
  ← redirect to the board / 201 Created, Location, CreatedResponse
```

**All task reads/updates/deletes/moves/reorders (accessible-scoped)**

```
Any task operation:
  → ProjectAccessPolicy.requireAccessibleProject(p) / lockAccessibleProject(p)
    (ADMIN: findById/findByIdForUpdate; others: findAccessibleByUser/findAccessibleByUserForUpdate)
    (missing or inaccessible → ProjectNotFoundException → 404)
  → project-scoped task/state lookups (TaskRepository.findByProjectIdAndId,
    WorkflowStateRepository.findByProjectIdAndId)
  → cross-project or inaccessible ids behave as missing → 404
  → update/delete/move/reorder call requireCanModifyTicket(task)
    (ADMIN/PROJECT_MANAGER pass; USER must be task.reporterId; else 403)
```

**Move task (page and API; accessible-scoped)**

```
PUT /api/v1/projects/{p}/tasks/{t}/state  or  POST /projects/{p}/tasks/{t}/state
  → MoveTaskRequest / MoveTaskForm with target stateId
  → TaskService.moveTask (write @Transactional)
  → lockAccessibleProject(p) (PESSIMISTIC_WRITE)
  → TaskRepository.findByProjectIdAndId(p, t)    (else 404)
  → requireCanModifyTicket(task)                 (USER non-reporter → 403)
  → no-op if task.stateId == target stateId
  → WorkflowStateRepository.findByProjectIdAndId(p, target stateId)
    (missing/foreign state → WorkflowStateNotFoundException → 404)
  → nextPosition(p, targetStateId) before task.setStateId/setPosition/touch
    (a JPQL read auto-flushes, so changing state first would make the task count itself)
  → save
  ← 200 TaskResponse / redirect to the board
```

**Reorder task within its column (page and API; accessible-scoped)**

```
PUT /api/v1/projects/{p}/tasks/{t}/position  or  POST /projects/{p}/tasks/{t}/position
  → ReorderTaskRequest / ReorderTaskForm with zero-based final position
  → TaskService.reorderTask (write @Transactional)
  → lockAccessibleProject(p) (PESSIMISTIC_WRITE)
  → TaskRepository.findByProjectIdAndId(p, t)    (else 404)
  → requireCanModifyTicket(task)                 (USER non-reporter → 403)
  → WorkflowStateRepository.findByProjectIdAndId(p, stateId)
  → TaskRepository.findAllForProjectState(p, stateId)  (ORDER BY position ASC, id ASC)
  → validate position in 0..size-1              (else InvalidRequestException → 400)
  → same index: return current response; no timestamp changes
  → remove/reinsert at final index; normalize 0..n-1; touch moved/changed tasks
  → taskRepository.saveAll(changed)
  ← 200 TaskResponse / redirect to the board
```

**Board read (page and API; accessible-scoped)**

```
GET /projects/{p}/board  or  GET /api/v1/projects/{p}/board
  → TaskService.getBoard (read-only @Transactional)
  → ProjectAccessPolicy.requireAccessibleProject(p) (else 404)
  → WorkflowStateRepository.findByProjectIdOrderByPositionAsc(p)
  → TaskRepository.findAllForProject(p)           (ordered by position)
  → group tasks by stateId, preserving task position order within each column
  → BoardResponse(projectId, projectPrefix, projectName,
                  columns: List<BoardColumnResponse(stateId, stateName, position, tasks)>)
```

The board page also loads `ProjectService.getProject(p)` for the in-place edit-workflow modal,
`UserService.listUsers()` for display names (`userNames`), and `ProjectMemberService.listAssignableUsers(p)`
for the assignee/tester pickers (`assignableUsers`, `canAssignOutsideProjectMembers`), exposing
`editProjectForm`, `editProjectAction`, `openProjectModal`, `editingProjectId`, `priorities`, `types`, member
data (`members`, `memberTicketReferences`, `canManageMembers`, `addableMembers`), and task modal state in
addition to the board and task forms. `CurrentUserAdvice` adds `currentUser` (`AccountResponse`) to page models
so the shared navbar shows the signed-in username, Account/Admin links, and a POST logout form. Drag-and-drop on
the page is a progressive enhancement submitting the existing move form for cross-column drops and the
position form for same-column drops; select + Move and Move up/down remain accessible fallbacks (ADR-0023).

**Delete project (either surface; accessible-scoped)**

```
DELETE /api/v1/projects/{p}   or   POST /projects/{p}/delete
  → ProjectService.deleteProject (single @Transactional method)
  → ProjectAccessPolicy.requireAccessibleProject(p) (else 404)
  → ProjectAccessPolicy.requireCanManageProject()   (accessible USER → 403)
  → TaskRepository.deleteByProjectId(p)
  → WorkflowStateRepository.deleteByProjectId(p)
  → ProjectMemberRepository.deleteByProjectId(p)
  → ProjectRepository.delete(project)
  ← 204 No Content            or   redirect to /projects
```

`ON DELETE RESTRICT` foreign keys are the final safety net for raw SQL deletes.

**Project membership (authenticated; accessible project required)**

```
GET    /api/v1/projects/{p}/members            or page board members modal
POST   /api/v1/projects/{p}/members            or POST /projects/{p}/members
DELETE /api/v1/projects/{p}/members/{userId}   or POST /projects/{p}/members/{userId}/delete
  → ProjectMemberService
  → requireAccessibleProject(p)                 (inaccessible/missing → 404)
  → list: any accessible caller
  → add/remove/addable-users: requireCanManageMembers(project)
      (owner, ADMIN, or accessible PROJECT_MANAGER; regular member → 403)
  → listAssignableUsers: active directory accounts filtered to existing project access for regular members,
      all active accounts for ADMIN/PROJECT_MANAGER (which also sets canAssignOutsideProjectMembers)
  → countMemberTicketReferences: distinct project tickets referencing each explicit member as
      reporter, assignee, or tester (Members modal warning; removal remains allowed)
  → add validates userId required/not owner/exists/enabled/not duplicate (else 400)
  → remove missing row → ProjectMemberNotFoundException → 404; referenced tickets keep their references
  → responses expose ProjectMemberResponse(id, projectId, userId, username, createdAt)
```

**User directory (authenticated)**

```
GET /api/v1/users  or  UserService.listUsers() for page pickers
  → UserRepository.findAllOrderedByUsername()     (LOWER(username), username)
  → List<UserSummaryResponse(id, username)>
```

**Initial admin bootstrap (startup, ADR-0025)**

```
Startup (InitialAdminBootstrap ApplicationRunner)
  → if kanban.admin.enabled == false: skip
  → AccountService.provisionInitialAdmin(InitialAdminRequest(env username/email/password))
      → if any ADMIN exists: return false without validating env vars
      → validate username/email/password; conflicting username/email or invalid/missing value fails startup
      → save enabled ADMIN with BCrypt hash
      → find legacy rows (password_hash = '!') and reassign their projects to the new admin
```

## Invariants and rules

Service-enforced / schema-backed:

1. Every account has a unique case-insensitive username (3–30 chars, `[A-Za-z0-9._-]`), a unique
   case-insensitive email (trimmed, lowercased, ≤254), a password of at least 15 characters and at most 72
   UTF-8 bytes that is not listed in `src/main/resources/common-passwords.txt`, a BCrypt-encoded
   `password_hash`, role `USER`/`PROJECT_MANAGER`/`ADMIN`, and `enabled` status. Plaintext passwords are never
   stored or logged.
2. Registration creates enabled `USER` accounts. Self-service changes can update own email/password (verifying
   the current password); admins can only change status/role, never passwords, and cannot disable/demote
   themselves or the last active `ADMIN`. No account hard delete exists.
3. Session security: form login accepts username or email case-insensitively; logout invalidates the session;
   session fixation rotates session id; disabling/role changes/password changes revoke all sessions; CSRF
   tokens guard every mutating request.
4. Project name is non-null, trimmed, non-empty, and at most `Project.MAX_NAME_LENGTH` (120) characters;
   names may repeat. Project descriptions are optional and capped at `Project.MAX_DESCRIPTION_LENGTH` (2000)
   characters.
5. Project prefix is required on create, trimmed/normalized uppercase, 2–10 characters matching
   `^[A-Z][A-Z0-9]{1,9}$`, unique across projects, and immutable after creation. The duplicate-prefix
   pre-check is a fast path; a concurrent insert that still violates `uq_projects_project_prefix` is translated
   to the same conflict (409), while unrelated integrity failures remain server errors.
6. Every project has exactly one owner (`projects.owner_id`), resolved from `CurrentUserProvider`; a user may
   own zero or many projects; tasks inherit project access and have no `owner_id`. Project access is granted to
   the owner, explicit `project_members` rows, and global `ADMIN`; inaccessible projects behave as missing
   (404). Only `ADMIN` and `PROJECT_MANAGER` create/update/delete projects; `USER` accounts may modify only
   tickets they reported (ADR-0027).
7. Every project has at least one workflow state and at most `WorkflowState.MAX_STATES_PER_PROJECT` (20);
   default states are `Backlog`, `To Do`, `In Progress`, `Review`, `Verification`, `Blocked`, `Done` in that
   order, defined once in `WorkflowStateDefaults.NAMES` and shared with the create-project page form.
8. Workflow state names are trimmed, non-empty, at most `WorkflowState.MAX_NAME_LENGTH` (80) characters,
   unique per project case-insensitively; positions are normalized to `0..n-1`; a state with tasks cannot be
   removed (409).
9. Task title is non-null, trimmed, non-empty, and at most `Task.MAX_TITLE_LENGTH` (150) characters. Task
   descriptions are optional and capped at `Task.MAX_DESCRIPTION_LENGTH` (2000) characters.
   `TextValidation.requireMaxLength` and `TextValidation.requireOptionalMaxLength` enforce these limits in the
   service layer using the entity constants, so DTO annotations are not the only guard.
10. A task always has exactly one project and one state from that project; project, task, or state ids from an
    inaccessible project or another project are reported as missing (404).
11. `priority` is never null; new tasks default to `MEDIUM`; `type` is never null and new tasks default to
    `TASK`; both are stored as enum names and `priority` never affects ordering/filtering.
12. `position >= 0`; creating or moving a task appends to the end of the destination `(project, state)` column;
    moving to the same state is a no-op and does not change `updatedAt`. Reordering within the current column
    takes the zero-based final index after removing the task; invalid indexes are `400`, the column is
    normalized to `0..n-1`, and only moved/changed tasks are touched. Create, move, and reorder lock the
    accessible project row (`PESSIMISTIC_WRITE`) so position allocation/reindexing serializes per project.
    Cross-column reorder/insertion at an arbitrary index is out of scope (ADR-0023).
13. Ticket numbers start at 1 per project, are unique within the project, and are immutable. Creation locks the
    accessible project row (`PESSIMISTIC_WRITE`) and increments `ticket_counter`; the derived key is
    `projectPrefix + "-" + ticketNumber`. The same lock serializes task move and reorder positions.
14. `storyPoints` is optional, zero or more when present, and cleared when null on update. `assigneeId` and
    `testerId` are optional, must reference existing enabled user rows, and are cleared when null on update.
    `TaskService.reconcileAssignment` validates both targets before saving: accounts with existing project
    access (owner, global `ADMIN`, explicit member) need no new membership; regular members may target only
    such accounts (outsider target → `InvalidRequestException` on `assigneeId`/`testerId` → 400); `ADMIN` and
    `PROJECT_MANAGER` may target an active outsider, which auto-adds one `project_members` row. Unassignment
    clears ticket references only and never removes membership.
15. `reporterId` is required, resolved from `CurrentUserProvider` on create, and never accepted from a request
    DTO or changed by update. A missing or disabled assignment target is a validation failure (400).
16. `createdAt` and `updatedAt` are set by the entity (`Instant.now()` in constructors, `touch()` on
    mutation); services never read the wall clock. `Project.nextTicketNumber()` owns the counter increment.
17. Services map entities to DTOs; entities never leave the service layer.

Application-enforced:

18. Project access goes through `ProjectAccessPolicy`: `ADMIN` uses global lookups; others use owner-or-member
    `findAccessibleByUser`/`findAccessibleByUserForUpdate`/`findAccessibleOrderedByUser`. Task/workflow-state
    operations first resolve the accessible project then use project-scoped lookups. Inaccessible and
    cross-project ids are 404; accessible-but-forbidden actions are 403.
19. Project deletion removes tasks, then workflow states, then project members, then the project in one
    `@Transactional` method.
20. Board columns are ordered by `workflow_states.position`; cards are ordered by `tasks.position` within a
    column. Priority never participates in ordering.
21. No `@Autowired` in `src/main`; constructor injection only (ADR-0013).
22. A `Project` row is locked for task creation ticket allocation and for move/reorder position changes; the
    `(project_id, ticket_number)` unique constraint is the ticket safety net. Project and workflow-state writes
    and reads stay inside service transactions.
23. User ids are global (not project-scoped); a missing user id is a validation failure (400), not an ignored
    value. `UserSummaryResponse(id, username)` is the only user shape crossing HTTP; credentials never appear
    in controllers, DTOs, page models, or JSON.
24. Credentials: `User` has no getter for `password_hash`; `UserRepository.UserCredentials` is the only
    credential read path and stays in persistence/authentication/password-change code; `AccountResponse` and
    `UserSummaryResponse` never contain hashes. `AccountService` BCrypt-encodes immediately before saving.
25. Admin bootstrap runs only when no ADMIN exists; missing/invalid variables then fail startup; existing
    ADMIN makes it a no-op without validating variables (ADR-0025).
26. `AdminBootstrapProperties`/`InitialAdminBootstrap` read `kanban.admin.*`; the test profile disables the
    bootstrap and tests seed accounts via `AccountFixture`.

Controller-enforced:

25. Page auth failures redirect to `/login`; `/api/**` auth/access failures return RFC 9457
    `application/problem+json` `401`/`403` via security handlers. `/admin/**` requires `ROLE_ADMIN`; the page
    exception advice maps `ForbiddenOperationException` → `error/403`, `AccountNotFoundException` → `error/404`,
    `DuplicateAccountException` → `error/409`.
26. Page mutations use POST-redirect-GET; all forms (including logout) are POST and carry Spring Security's
    hidden `_csrf` token. No business rules in templates. Project create/edit modals scroll internally with
    fixed header/footer; the board is viewport-pinned with its horizontal scrollbar at the bottom of the screen
    and columns scrolling internally. The board opens the shared edit-workflow modal in place and posts to
    `/projects/{projectId}/board/edit`.
27. Every task route includes the project id; no task-only URL. The page move form submits `stateId`; the API
    move payload carries `stateId`. Reordering submits `position` to the page `/position` route or API
    `PUT .../position`; drag-and-drop submits those forms and keeps select + Move and Move up/down fallbacks.
22. Form validation re-renders the page with field errors and preserved input; project create maps duplicate
    prefixes and project update binds one indexed `states` list of `{ id, name }` rows so each id stays paired
    with its name, mapping invalid state lists and in-use-state removal to field errors via the shared
    `ProjectEditRequests.updateProject` helper used by both page controllers. Board page exceptions for missing
    workflow states map to 404 and invalid input to 400. Registration/email/password forms map
    validation/duplicate/forbidden errors to field/global errors or scoped error pages as appropriate.
23. `th:text` only for user content; `th:utext` is forbidden.
24. Controllers never import JPA entities; they work with DTOs. The board page uses `UserService` for the
    read-only picker directory and `TaskType`/`Priority` enums for selects. `CurrentUserAdvice` adds the
    signed-in profile DTO for the navbar.
25. Errors render `error/400`/`error/403`/`error/404`/`error/409` on page routes, never JSON.
    `PageExceptionHandler` maps missing resources to 404, `ForbiddenOperationException` to 403,
    `DuplicateAccountException` to 409, and `BindException`/`MethodArgumentTypeMismatchException`/
    `InvalidRequestException` to 400. A bare `IllegalArgumentException` is not mapped and surfaces as a server
    error.
26. Both advices are scoped with `assignableTypes`, because page and REST controllers share `controller`, and
    both are ordered first so Boot's general `ProblemDetailsExceptionHandler` cannot take their failures.
    The REST advice covers `ProjectController`, `TaskController`, `BoardController`, and `UserController`.

REST-enforced:

27. Resource-oriented paths under `/api/v1`; no verbs in URLs. Every API request requires authentication;
    pages use form login and session cookies. `GET /api/v1/users` is an authenticated read-only directory.
28. Create returns `201` + `Location`; delete returns `204`; updates/reads return `200`.
29. Errors use RFC 9457 `ProblemDetail` with `application/problem+json`. `RestExceptionHandler` maps missing
    project/task/state/member (including inaccessible/cross-project) to 404 (`https://kanban.example/errors/not-found`),
    duplicate prefix and in-use state to 409 (`.../conflict`), `InvalidRequestException` validation failures to
    400 (`.../validation`), field validation errors with an `errors` array, and unreadable bodies to 400
    (`.../malformed-request`). Security handlers return 401 (`.../unauthorized`) for unauthenticated API calls
    and 403 (`.../forbidden`) for denied/CSRF-invalid API calls. A bare `IllegalArgumentException` from the JDK,
    Spring, or Hibernate is not mapped and surfaces as a server error.
30. Framework failures the REST advice does not declare (415, non-UUID path segment, unmapped path) fall
    through to Boot and still use `application/problem+json`.
37. CSRF: mutating API calls (`POST`/`PUT`/`DELETE`) must echo the `XSRF-TOKEN` cookie in the `X-XSRF-TOKEN`
    header; HTML forms carry hidden `_csrf`. Missing/invalid tokens are rejected (403). `GET` requests do not
    require a CSRF token.
38. JSON only; authentication uses the session cookie (`JSESSIONID`, HttpOnly, SameSite=Lax, Secure by default);
    no CORS in the MVP. Before the first release, breaking changes evolve `/api/v1` in place (ADR-0022); from
    the first release onward, additive changes stay in `v1` and breaking changes add `/api/v2` (ADR-0018).
39. Enums are serialized by name (`MEDIUM`, `URGENT`, `TASK`, `SUB_TASK`); workflow states are exposed by
    `stateId`/`stateName`, not an enum. Timestamps are ISO-8601 UTC `Instant` values. Projects are ordered by
    `LOWER(name), name`; tasks by `position`; users by `LOWER(username), username`; workflow states by
    `position`.
40. Account registration/login/profile/admin management are page-only. `AccountResponse` (used by page models)
    is not serialized on `/api/v1`; `UserSummaryResponse(id, username)` remains the only user shape on public
    JSON.

Access control and user references (schema-enforced, V2/V3/V7/V8/V9):

- Every project has exactly one owner: `projects.owner_id` is `NOT NULL` and references `users(id)`.
  A user may own zero or many projects; deleting a referenced user is blocked by `ON DELETE RESTRICT`.
- Tasks inherit project access through their project and have no `owner_id`.
- `project_members` grants non-owner accounts project access; the owner, members, and global `ADMIN` can access
  a project. `PROJECT_MANAGER`/`ADMIN` manage accessible projects and members; `USER` accounts modify only
  tickets they reported. Assignment by `ADMIN`/`PROJECT_MANAGER` to an active outsider creates a membership
  row; unassignment never deletes it, and member removal is allowed even when project tickets reference the
  member (the Members modal shows the reference warning and counts).
- `users` is mapped by `model.User`; `UserRepository` supports account writes for `AccountService` and the
  initial-admin bootstrap, with a narrow `UserCredentials` projection exposing `password_hash` only to
  authentication/password-change code. `password_hash` never appears in DTOs, page models, templates, or JSON.
- Owner, reporter, and role resolution use `service.CurrentUserProvider`, implemented by
  `config.SecurityCurrentUserProvider` from the authenticated `KanbanUserDetails` principal. Request DTOs never
  carry owner, reporter, or role ids/values.
- `assignee_id`, `reporter_id`, and `tester_id` are ticket relationships (ADR-0021), not account roles. A
  ticket may have an assignee or tester cleared on update without changing project membership; the reporter
  stays fixed after creation. Assignment targets must be existing enabled accounts and are reconciled against
  project access (outsiders auto-added only by `ADMIN`/`PROJECT_MANAGER`). User ids are global (not
  owner-scoped) for ticket references, while the directory endpoint lists `id`/`username` only.
- `V8` requires `users.email`, back-fills legacy rows with `user-<id>@legacy.invalid`, disables legacy
  `password_hash = '!'` rows, and adds case-insensitive unique indexes on username and email.
- `V9` widens `users.role` to `USER`/`PROJECT_MANAGER`/`ADMIN` and creates `project_members` with unique
  `(project_id, user_id)`; project access is owner + members + `ADMIN` (ADR-0027).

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
| Schema | Flyway migrations V1–V9; Hibernate `validate`; never edit applied migrations | 0004, 0012, 0024 |
| Project/board model | Project entity; one implicit board; board is a projection; no board table | 0007 |
| Workflow states | Per-project `workflow_states` rows ordered by `position`; tasks reference `stateId`; default seven states; at least one state; in-use removal is 409; names unique per project case-insensitively | 0019 |
| Task scoping | Project-scoped task and state repository methods; cross-project access is 404 | 0007, 0019 |
| Project access | Owner + explicit `project_members` + global `ADMIN`; `PROJECT_MANAGER`/`ADMIN` manage accessible projects; `USER` ticket mutations limited to the reporter; assignment targets must be active and project-accessible unless an `ADMIN`/`PROJECT_MANAGER` auto-adds an outsider; unassignment keeps membership; member removal stays allowed with a ticket-reference warning; inaccessible ids 404, forbidden actions 403 | 0015, 0026, 0027 |
| Authentication | Spring Security form login (username or email, case-insensitive), BCrypt, session fixation protection, session registry revocation | 0024 |
| Account management | Self-registration and `/account` email/password; admin `/admin/users` status/role guardrails over `USER`/`PROJECT_MANAGER`/`ADMIN`; page-only in v1; no hard delete | 0024, 0027 |
| Initial admin | `KANBAN_ADMIN_*` startup provisioning only when no ADMIN exists; invalid/missing config fails startup; test profile disables; legacy project adoption | 0025 |
| CSRF | `csrf.spa()` cookie `XSRF-TOKEN` + header `X-XSRF-TOKEN`; hidden `_csrf` on forms; `CsrfCookieFilter`; 403 on failure | 0024 |
| Errors | page advice → error views; REST advice → `ProblemDetail`; security handlers → 401/403 `ProblemDetail` for `/api/**`; framework `415` fall-through | 0011, 0012, 0022, 0024 |
| Users schema | `users` table in V2, email/unique lower indexes in V8, `PROJECT_MANAGER` role in V9; `project_members` in V9; `User`/`ProjectMember` entities; no production seed migration | 0014, 0024, 0025, 0027 |
| Current user | `CurrentUserProvider` port; `SecurityCurrentUserProvider` from authenticated principal; supplies owner, reporter, and `currentUserRole()` | 0024, 0026, 0027 |
| Boundary enforcement | `scripts/verify-architecture.sh`; credentials never in controller/dto | 0012, 0021, 0024 |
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
| [0014](ADR-0014-users-table-ahead-of-spring-security.md) | Users table ahead of Spring Security | accepted (completed by 0024, 0025, 0026) |
| [0015](ADR-0015-project-ownership.md) | Projects belong to a user | accepted (owner scoping implemented by 0026) |
| [0016](ADR-0016-single-local-user.md) | One local user until Spring Security | superseded by 0024 |
| [0017](ADR-0017-hibernate-ids-and-entity-timestamps.md) | Hibernate-generated ids and entity-owned timestamps | accepted |
| [0018](ADR-0018-api-url-versioning.md) | Version the JSON API in the URL | superseded pre-release by 0022 (strict rule returns after first release) |
| [0019](ADR-0019-per-project-workflow-states.md) | Per-project workflow states | accepted |
| [0020](ADR-0020-human-readable-ticket-keys.md) | Human-readable ticket keys and per-project numbering | accepted |
| [0021](ADR-0021-read-only-user-references.md) | Read-only user references for assignee, reporter, and tester | accepted (amended by 0024 for accounts) |
| [0022](ADR-0022-pre-release-api-evolution.md) | Evolve `/api/v1` in place before the first release | accepted |
| [0023](ADR-0023-drag-and-drop-task-reordering.md) | Drag-and-drop and within-column task reordering | accepted |
| [0024](ADR-0024-spring-security-authentication.md) | Spring Security authentication, sessions, BCrypt, and account management | accepted |
| [0025](ADR-0025-initial-admin-bootstrap.md) | Initial administrator provisioned from startup configuration | accepted |
| [0026](ADR-0026-strict-owner-isolation.md) | Strict owner isolation for projects, boards, and tasks | accepted (amended by 0027) |
| [0027](ADR-0027-role-based-access-control.md) | Role-based access control and project membership | accepted |

Template: [template.md](template.md). New decisions: `/adr <title>`.

## Extended later

pagination, CORS, OAuth2/LDAP or multi-factor authentication, REST account/admin endpoints, multi-instance
shared session registry, password reset/email verification, changing/aliasing a project's ticket prefix,
per-state categories or WIP limits, cross-column insertion at an arbitrary index, multi-select drag, a SPA or
mobile client over the same API, multiple boards per project, priority filters, due dates, labels, comments,
activity history, notifications, archiving, and audited admin board support if ever needed. A state-removal
workflow that reassigns tasks instead of blocking in-use removal also needs its own decision. Each needs an ADR
and must not bend the dependency rule. The API is already versioned in the URL (`/api/v1`, ADR-0018) and may
evolve in place until the first release (ADR-0022).
