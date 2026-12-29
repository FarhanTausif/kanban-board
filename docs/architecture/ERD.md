# Kanban Board — Entity Relationship Diagram

The schema has five tables: `users`, `projects`, `workflow_states`, `tasks`, and `project_members`. A user owns zero or many
projects (`projects.owner_id`, added by `V3`), and a project defines its own ordered workflow columns
(`workflow_states`, added by `V5`). Tasks belong to exactly one project and one workflow state; they inherit
project ownership and have no `owner_id` of their own. Tickets also reference users as optional assignee and
tester and as an immutable reporter (added by `V7`). `users` stores registered and bootstrap-provisioned
accounts with case-insensitively unique usernames and emails, BCrypt password hashes, roles, and enabled status
(`V2`, `V8`; see [ADR-0014](ADR-0014-users-table-ahead-of-spring-security.md),
[ADR-0024](ADR-0024-spring-security-authentication.md), and [ADR-0025](ADR-0025-initial-admin-bootstrap.md)).

Each project owns exactly one implicit board: a projection of its tasks grouped by its `workflow_states` rows.
There is no `boards` table. A ticket has both an opaque UUID resource id and a human-readable derived key
`project_prefix + "-" + ticket_number` (ADR-0020). The JPA entities in `com.example.kanban.model` map
one-to-one to the five tables; `User` never exposes its password hash through an accessor, and
`UserRepository.UserCredentials` is the narrow repository projection used only by authentication and
password-change code. Project access is owner/member/`ADMIN` scoped across the service and repository layers,
with `USER` ticket mutations restricted to the ticket reporter (ADR-0026, ADR-0027).

## Mermaid ERD

```mermaid
erDiagram
    USERS ||--o{ PROJECTS : "owns"
    USERS ||--o{ PROJECT_MEMBERS : "is granted"
    PROJECTS ||--o{ PROJECT_MEMBERS : "has members"
    USERS |o--o{ TASKS : "is assigned"
    USERS ||--o{ TASKS : "reports"
    USERS |o--o{ TASKS : "tests"
    PROJECTS ||--o{ WORKFLOW_STATES : "defines"
    PROJECTS ||--o{ TASKS : "contains"
    WORKFLOW_STATES ||--o{ TASKS : "groups"

    USERS {
        uuid id PK "Hibernate-generated UUID"
        varchar username "NOT NULL, unique, trimmed non-empty, max 120, lower(unique)"
        varchar email "NOT NULL, trimmed lower-case, max 254, lower(unique)"
        varchar password_hash "NOT NULL, BCrypt encoded hash only, no accessor"
        varchar role "USER / PROJECT_MANAGER / ADMIN, default USER"
        boolean enabled "NOT NULL, default true"
        timestamptz created_at "NOT NULL, set on creation"
        timestamptz updated_at "NOT NULL, set on update"
    }

    PROJECTS {
        uuid id PK "Hibernate-generated UUID"
        uuid owner_id FK "NOT NULL, immutable, references users.id"
        varchar project_prefix "NOT NULL, unique, uppercase 2-10, immutable"
        bigint ticket_counter "NOT NULL, default 0, last allocated ticket number"
        varchar name "NOT NULL, trimmed non-empty, max 120"
        text description "nullable"
        timestamptz created_at "NOT NULL, set on creation"
        timestamptz updated_at "NOT NULL, set on creation and update"
    }

    WORKFLOW_STATES {
        uuid id PK "Hibernate-generated UUID"
        uuid project_id FK "NOT NULL, references projects.id, immutable"
        varchar name "NOT NULL, trimmed non-empty, max 80, unique per project"
        integer position "NOT NULL, >= 0, ordered board column index"
        timestamptz created_at "NOT NULL, set on creation"
        timestamptz updated_at "NOT NULL, set on creation and update"
    }

    PROJECT_MEMBERS {
        uuid id PK "Hibernate-generated UUID"
        uuid project_id FK "NOT NULL, references projects.id, unique per user"
        uuid user_id FK "NOT NULL, references users.id"
        timestamptz created_at "NOT NULL, set on creation"
    }

    TASKS {
        uuid id PK "Hibernate-generated UUID"
        uuid project_id FK "NOT NULL, immutable, references projects.id"
        bigint ticket_number "NOT NULL, > 0, unique within project, immutable"
        varchar title "NOT NULL, trimmed non-empty, max 150"
        text description "nullable"
        varchar type "EPIC/STORY/TASK/BUG/ENHANCEMENT/SUB_TASK, default TASK"
        integer story_points "nullable, >= 0"
        uuid state_id FK "NOT NULL, references workflow_states.id"
        varchar priority "LOW/MEDIUM/HIGH/URGENT, default MEDIUM"
        integer position "NOT NULL, >= 0, scoped per project_id and state_id"
        uuid assignee_id FK "nullable, references users.id"
        uuid reporter_id FK "NOT NULL, immutable, references users.id"
        uuid tester_id FK "nullable, references users.id"
        timestamptz created_at "NOT NULL, set on creation"
        timestamptz updated_at "NOT NULL, set on every mutation"
    }
```

## Tables

### `users`

Accounts for authentication and management (`V2`, extended by `V8`). `model.User` maps the table and is written
through `AccountService` for registration, self-service profile changes, admin status/role management, and the
initial-admin bootstrap. Password hashes are BCrypt-encoded before persistence, have no getter, and are read
only through the repository's `UserCredentials` projection for authentication and password verification
(ADR-0024, ADR-0025).

| Column | Type | Nullable | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | NO | PRIMARY KEY | Hibernate-generated UUID (`@GeneratedValue`); tests may supply explicit fixture ids |
| `username` | `VARCHAR(120)` | NO | `UNIQUE`, `CHECK (btrim(username) <> '')`, unique index on `lower(username)` | Trimmed 3–30 chars matching `[A-Za-z0-9._-]+`; login identifier and directory display name; unique case-insensitively |
| `email` | `VARCHAR(254)` | NO | `CHECK (btrim(email) <> '')`, unique index on `lower(email)` | Trimmed, lowercased valid email; unique case-insensitively; added by `V8` (legacy rows get `user-<uuid>@legacy.invalid`) |
| `password_hash` | `VARCHAR(255)` | NO | `CHECK (btrim(password_hash) <> '')` | BCrypt hash only; mapped for schema validation with no accessor and never leaves persistence/DTO boundaries; legacy `'!'` rows are disabled by `V8` |
| `role` | `VARCHAR(30)` | NO | `CHECK (role IN ('USER', 'PROJECT_MANAGER', 'ADMIN')) DEFAULT 'USER'` | Account role (`UserRole`), not a ticket role; established users register as `USER`; the first `ADMIN` is provisioned from startup configuration; V9 adds `PROJECT_MANAGER` (ADR-0027) |
| `enabled` | `BOOLEAN` | NO | `DEFAULT TRUE` | Disabled accounts cannot log in; disabling revokes their sessions |
| `created_at` | `TIMESTAMPTZ` | NO | — | Set on creation |
| `updated_at` | `TIMESTAMPTZ` | NO | — | Set on update |

Account validation rules: usernames are 3–30 characters of `[A-Za-z0-9._-]`; emails are trimmed/lowercased and
at most 254 characters; passwords are at least 15 characters, at most 72 UTF-8 bytes, and must not match
entries in `src/main/resources/common-passwords.txt`. The initial-admin bootstrap validates these before
creating an enabled `ADMIN` (ADR-0025). Self-registration creates enabled `USER` accounts; self-service email
changes require current-password verification, and page-only admin status/role management enforces no hard
delete, no admin-set passwords, and self/last-admin guardrails, with session revocation on changes (ADR-0024).

### `projects`

| Column | Type | Nullable | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | NO | PRIMARY KEY | Hibernate-generated UUID (`@GeneratedValue`) |
| `owner_id` | `UUID` | NO | FK → `users(id)` ON DELETE RESTRICT | Immutable; the user who owns the project; resolved from authenticated `CurrentUserProvider`; project access is owner/member/`ADMIN` scoped (ADR-0026, ADR-0027) |
| `project_prefix` | `VARCHAR(10)` | NO | `UNIQUE`, `CHECK (project_prefix ~ '^[A-Z][A-Z0-9]{1,9}$')` | Immutable after creation; normalized uppercase; part of every ticket key; unique globally across projects (ADR-0020) |
| `ticket_counter` | `BIGINT` | NO | `DEFAULT 0` | Last allocated project-local ticket number; incremented under a pessimistic lock on the owner's project row |
| `name` | `VARCHAR(120)` | NO | `CHECK (btrim(name) <> '')` | Trimmed, non-empty; duplicates allowed |
| `description` | `TEXT` | YES | — | Optional; service limits it to `Project.MAX_DESCRIPTION_LENGTH` (2000) characters |
| `created_at` | `TIMESTAMPTZ` | NO | — | Set on creation |
| `updated_at` | `TIMESTAMPTZ` | NO | — | Set on creation and update |

### `workflow_states`

Per-project ordered board columns (ADR-0019). Each project has at least one and at most 20
(`WorkflowState.MAX_STATES_PER_PROJECT`) states; new projects receive the seven predefined states (`Backlog`,
`To Do`, `In Progress`, `Review`, `Verification`, `Blocked`, `Done`) unless the create request supplies its own
ordered list. State names are unique per project case-insensitively and at
most 80 characters. Positions are normalized to `0..n-1` by the service after every create/update. State access
is always through the accessible project and project-scoped state lookups.

| Column | Type | Nullable | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | NO | PRIMARY KEY | Hibernate-generated UUID (`@GeneratedValue`); stable task reference |
| `project_id` | `UUID` | NO | FK → `projects(id)` ON DELETE RESTRICT | Immutable; the state belongs to exactly one project |
| `name` | `VARCHAR(80)` | NO | `CHECK (btrim(name) <> '')`; unique index on `(project_id, lower(name))` | Renaming does not rewrite tasks |
| `position` | `INTEGER` | NO | `CHECK (position >= 0)` | Ordered board column index; normalized by the service |
| `created_at` | `TIMESTAMPTZ` | NO | — | Set on creation |
| `updated_at` | `TIMESTAMPTZ` | NO | — | Set on creation and update |

### `project_members`

Explicit membership grants for non-owner project access (V9, ADR-0027). A project is accessible to its owner,
its member rows, and global `ADMIN`. Members gain board/ticket access; `USER` members may modify only tickets
they reported, while `ADMIN` and `PROJECT_MANAGER` accounts may manage accessible projects and tickets.

| Column | Type | Nullable | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | NO | PRIMARY KEY | Hibernate-generated UUID (`@GeneratedValue`) |
| `project_id` | `UUID` | NO | FK → `projects(id)` ON DELETE RESTRICT; unique with `user_id` | Membership is project-scoped |
| `user_id` | `UUID` | NO | FK → `users(id)` ON DELETE RESTRICT | Account granted access; owner is not stored as a member |
| `created_at` | `TIMESTAMPTZ` | NO | — | Set on creation |

### `tasks`

| Column | Type | Nullable | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | NO | PRIMARY KEY | Hibernate-generated UUID (`@GeneratedValue`); routes and `Location` use this id |
| `project_id` | `UUID` | NO | FK → `projects(id)` ON DELETE RESTRICT | Immutable; project-scoped; no JPA association; ownership inherited from the project |
| `ticket_number` | `BIGINT` | NO | `CHECK (ticket_number > 0)`, `UNIQUE (project_id, ticket_number)` | Project-local, starts at 1, immutable; allocated under the project row lock |
| `title` | `VARCHAR(150)` | NO | `CHECK (btrim(title) <> '')` | Trimmed, non-empty |
| `description` | `TEXT` | YES | — | Optional; service limits it to `Task.MAX_DESCRIPTION_LENGTH` (2000) characters |
| `type` | `VARCHAR(20)` | NO | `CHECK (type IN ('EPIC','STORY','TASK','BUG','ENHANCEMENT','SUB_TASK')) DEFAULT 'TASK'` | `TaskType` enum stored by name; create default `TASK` |
| `story_points` | `INTEGER` | YES | `CHECK (story_points IS NULL OR story_points >= 0)` | Optional; clearing on update stores `NULL` |
| `state_id` | `UUID` | NO | FK → `workflow_states(id)` ON DELETE RESTRICT | References a state belonging to the task's project; enforced by project-scoped service lookups |
| `priority` | `VARCHAR(20)` | NO | `CHECK (priority IN ('LOW','MEDIUM','HIGH','URGENT')) DEFAULT 'MEDIUM'` | `Priority` enum stored by name; create default `MEDIUM`; display only |
| `position` | `INTEGER` | NO | `CHECK (position >= 0)` | Per `(project_id, state_id)`; append-to-end on create/move, normalized to `0..n-1` by within-column reorder (ADR-0023); gaps tolerated otherwise |
| `assignee_id` | `UUID` | YES | FK → `users(id)` ON DELETE RESTRICT | Optional; validated user id; clearing on update stores `NULL` |
| `reporter_id` | `UUID` | NO | FK → `users(id)` ON DELETE RESTRICT | Resolved from the authenticated `CurrentUserProvider` on create; immutable afterwards |
| `tester_id` | `UUID` | YES | FK → `users(id)` ON DELETE RESTRICT | Optional; validated user id; clearing on update stores `NULL` |
| `created_at` | `TIMESTAMPTZ` | NO | — | Set on creation |
| `updated_at` | `TIMESTAMPTZ` | NO | — | Set on every mutation |

The task user references are UUID columns rather than `@ManyToOne` associations, matching `project_id` and
`state_id`. They point to the global user directory, are not project-scoped, and a missing user id is rejected
as a validation failure (400) rather than silently ignored. `reporter_id` is never accepted from a request DTO.

### Indexes and unique constraints

| Name | Table | Columns | Notes |
|---|---|---|---|
| `users_pkey` | `users` | `id` | Primary key |
| `uq_users_username` | `users` | `username` | Original unique constraint; case-insensitive uniqueness enforced by `uq_users_username_lower` |
| `uq_users_username_lower` | `users` | `(lower(username))` | Case-insensitive unique login/display name (V8) |
| `uq_users_email_lower` | `users` | `(lower(email))` | Case-insensitive unique email (V8) |
| `projects_pkey` | `projects` | `id` | Primary key |
| `uq_projects_project_prefix` | `projects` | `project_prefix` | Ticket key prefixes are unique (case-normalized to uppercase) |
| `idx_projects_owner_id` | `projects` | `owner_id` | Owner-scoped project lookups |
| `project_members_pkey` | `project_members` | `id` | Primary key |
| `uq_project_members_project_user` | `project_members` | `(project_id, user_id)` | One membership row per project/account (V9) |
| `idx_project_members_user_id` | `project_members` | `user_id` | Accessible-project lookups by member (V9) |
| `workflow_states_pkey` | `workflow_states` | `id` | Primary key |
| `uq_workflow_states_project_name` | `workflow_states` | `(project_id, lower(name))` | Case-insensitive unique state name per project |
| `idx_workflow_states_project_position` | `workflow_states` | `(project_id, position)` | Ordered column reads |
| `tasks_pkey` | `tasks` | `id` | Primary key |
| `uq_tasks_project_ticket_number` | `tasks` | `(project_id, ticket_number)` | Project-local ticket numbering safety net |
| `idx_tasks_project_state_id_position` | `tasks` | `(project_id, state_id, position)` | Per-column append/order reads |
| `idx_tasks_assignee_id` | `tasks` | `assignee_id` | Assignee lookup support |
| `idx_tasks_reporter_id` | `tasks` | `reporter_id` | Reporter lookup support |
| `idx_tasks_tester_id` | `tasks` | `tester_id` | Tester lookup support |

There is deliberately no `UNIQUE (project_id, state_id, position)`: append-to-end and deletes tolerate gaps,
and within-column reordering normalizes the column to `0..n-1` inside one transaction (ADR-0023). Likewise
there is no `UNIQUE (workflow_states.project_id, position)`, because the service normalizes state reorder
positions inside one transaction and a unique constraint would reject intermediate swaps.

## Relationships

- **users → projects (1:N)** — A user owns zero or many projects; every project has exactly one owner whose
  `owner_id` is `NOT NULL`. Access is granted to the owner, explicit `project_members`, and global `ADMIN`;
  inaccessible project ids behave as missing (404), while accessible-but-forbidden actions return 403
  (ADR-0027). Only the first-admin bootstrap's one-time legacy adoption (`reassignOwner`) moves projects.
- **projects ↔ users via `project_members` (1:N each)** — A non-owner account gains project access through one
  membership row. Membership is unique per `(project, user)` and deleted explicitly when the project is
  deleted. The owner and global `ADMIN` accounts have access without a membership row.
- **projects → workflow_states (1:N)** — Every project defines at least one ordered workflow state. Removing a
  state that still contains tasks is blocked by the service (409) and by the `ON DELETE RESTRICT` foreign key.
- **projects → tasks (1:N)** — A project owns zero or more tasks. The FK `project_id` is `NOT NULL`, so every
  task belongs to exactly one project. Tasks inherit project access through their project; they have no
  `owner_id`.
- **workflow_states → tasks (1:N)** — Every task references one state via `state_id`. The state lookup is
  project-scoped in the service and resolved through an accessible project, so a state id from another project
  or an inaccessible project behaves like a missing state (404).
- **users → tasks (assignee, reporter, tester)** — A user may be assigned to, report, or test zero or many
  tasks. `reporter_id` is required and immutable through the application; `assignee_id` and `tester_id` are
  optional and may be cleared. A user row referenced by a task cannot be deleted while the reference exists
  (`ON DELETE RESTRICT`).
- **ON DELETE RESTRICT** — A user cannot be deleted while they own projects or are referenced by tasks; a
  project cannot be deleted while it still has tasks or workflow states; a state cannot be deleted while tasks
  reference it. Deletions are explicit in the application: `ProjectService.deleteProject` deletes tasks, then
  workflow states, then the project in one transaction. Accounts are never hard-deleted in the application.
- **No board table** — The board is a projection of a project's workflow states and tasks. Columns are ordered
  by `workflow_states.position`; cards are ordered by `tasks.position` within each `(project, state)`. Cards
  change state with an append-to-end move and can be reordered within their current column through the position
  sub-resource (ADR-0023).

## Enum and role storage

`priority` and `type` are stored as Java enum **names** (`EnumType.STRING`), never ordinals. `users.role` is
stored as an enum name checked by the database and drives Spring Security authorities (`ROLE_USER`,
`ROLE_PROJECT_MANAGER`, `ROLE_ADMIN`). `ADMIN` has global project/ticket/member access; `PROJECT_MANAGER` must
own or belong to a project to manage it (ADR-0027). The DB `CHECK` constraint and Java enum
must change together. Workflow state names are row data, not an enum.

| Java type | DB check values | Notes |
|---|---|---|
| `Priority` | `LOW`, `MEDIUM`, `HIGH`, `URGENT` | Task display data; never participates in ordering/filtering |
| `TaskType` | `EPIC`, `STORY`, `TASK`, `BUG`, `ENHANCEMENT`, `SUB_TASK` | New tasks default to `TASK` |
| `UserRole` | `USER`, `PROJECT_MANAGER`, `ADMIN` | Account role; `ROLE_ADMIN` guards `/admin/**`; `ADMIN` and `PROJECT_MANAGER` manage projects; `ADMIN` has global project access (ADR-0027) |
| Workflow state name | Any trimmed non-empty `VARCHAR(80)` | Per-project row in `workflow_states`, unique case-insensitively |

## Migration history

| Migration | Purpose |
|---|---|
| `V1__create_projects_and_tasks.sql` | Creates `projects` and `tasks` with initial FK, checks, position index, and legacy global state column |
| `V2__create_users.sql` | Creates `users` with unique username, role check, and encoded password groundwork (ADR-0014) |
| `V3__add_project_owner.sql` | Adds `projects.owner_id` FK to `users` and owner index (ADR-0015) |
| `V4__add_project_prefix_and_ticket_numbers.sql` | Adds `project_prefix`, `ticket_counter`, and `tasks.ticket_number`; back-fills prefixes/numbers; adds uniqueness and format checks (ADR-0020) |
| `V5__add_workflow_states_and_task_state_id.sql` | Creates `workflow_states`, back-fills seven default states and `tasks.state_id`, adds FK/index (ADR-0019) |
| `V6__drop_legacy_task_state.sql` | Drops the legacy global `tasks.state` column and its check constraint (ADR-0019) |
| `V7__add_ticket_metadata.sql` | Adds `type`, `story_points`, `assignee_id`, `reporter_id`, and `tester_id`; back-fills reporter from project owner; adds checks, FKs, and indexes (ADR-0021) |
| `V8__add_user_accounts_and_email.sql` | Adds required `email` (back-filled with `user-<uuid>@legacy.invalid`), disables legacy `'!'` password rows, adds non-blank email check and case-insensitive unique indexes on username and email (ADR-0024, ADR-0025) |
| `V9__add_project_manager_role_and_project_members.sql` | Widens the `users.role` check to `USER`/`PROJECT_MANAGER`/`ADMIN` and creates `project_members` with unique `(project_id, user_id)` and user index (ADR-0027) |

V1–V9 are the current schema. Applied migrations are never edited; future changes add the next numbered file.
There is no seed migration for accounts: the initial admin is provisioned at startup from `KANBAN_ADMIN_*`
configuration only when no `ADMIN` exists (ADR-0025), and the test profile disables it while fixtures seed
BCrypt-hashed test accounts.

## Layered package mapping

| Layer | Package | Responsibility |
|---|---|---|
| Model | `com.example.kanban.model` | JPA entities `Project`, `Task`, `User`, `WorkflowState`, `ProjectMember` + enums `Priority`, `TaskType`, `UserRole`; no Spring MVC/Thymeleaf annotations; `User` has no credential accessor |
| Repository | `com.example.kanban.repository` | Spring Data JPA repositories + JPQL: accessible-scoped `ProjectRepository`, project-scoped `TaskRepository`/`WorkflowStateRepository`/`ProjectMemberRepository`, `UserRepository` with narrow credential projection and account writes |
| Service | `com.example.kanban.service` | Business operations: `ProjectService`/`TaskService` with `ProjectAccessPolicy`, `ProjectMemberService`, read-only `UserService`, `AccountService`, `CurrentUserProvider`, `SessionRevocation`; entity ↔ DTO mapping |
| DTO | `com.example.kanban.dto` | Request/response records and page form records; `AccountResponse` for page models; only `UserSummaryResponse(id, username)` crosses public HTTP for users |
| Controller | `com.example.kanban.controller` | `@Controller` Thymeleaf pages (projects, board, auth, account, admin) + `@RestController` `/api/v1` JSON + scoped exception advices + `CurrentUserAdvice` |
| Config | `com.example.kanban.config` | Security filter chain, `PasswordEncoder`, session registry/revocation, API security handlers, CSRF cookie filter, `CurrentUserProvider`, initial-admin bootstrap, `Clock` |
| Exception | `com.example.kanban.exception` | `ProjectNotFoundException`, `TaskNotFoundException`, `ProjectPrefixAlreadyUsedException`, `WorkflowStateNotFoundException`, `WorkflowStateInUseException`, `ProjectMemberNotFoundException`, `AccountNotFoundException`, `DuplicateAccountException`, `ForbiddenOperationException` |

## Source

Schema migrations:
`src/main/resources/db/migration/V1__create_projects_and_tasks.sql`,
`V2__create_users.sql`, `V3__add_project_owner.sql`,
`V4__add_project_prefix_and_ticket_numbers.sql`,
`V5__add_workflow_states_and_task_state_id.sql`, `V6__drop_legacy_task_state.sql`,
`V7__add_ticket_metadata.sql`, `V8__add_user_accounts_and_email.sql`, and
`V9__add_project_manager_role_and_project_members.sql`.

Decisions: [ADR-0007](ADR-0007-project-owns-board.md) (board ownership),
[ADR-0008](ADR-0008-priority-enum.md) (priority),
[ADR-0009](ADR-0009-project-deletion.md) (project deletion),
[ADR-0012](ADR-0012-layered-architecture.md) (layers),
[ADR-0014](ADR-0014-users-table-ahead-of-spring-security.md) (users),
[ADR-0015](ADR-0015-project-ownership.md) (ownership),
[ADR-0016](ADR-0016-single-local-user.md) (local user, superseded by ADR-0024),
[ADR-0019](ADR-0019-per-project-workflow-states.md) (per-project workflow states),
[ADR-0020](ADR-0020-human-readable-ticket-keys.md) (ticket keys),
[ADR-0021](ADR-0021-read-only-user-references.md) (read-only user references),
[ADR-0022](ADR-0022-pre-release-api-evolution.md) (pre-release `v1` evolution),
[ADR-0023](ADR-0023-drag-and-drop-task-reordering.md) (drag-and-drop and within-column task reordering),
[ADR-0024](ADR-0024-spring-security-authentication.md) (authentication, BCrypt, CSRF, account management),
[ADR-0025](ADR-0025-initial-admin-bootstrap.md) (initial admin bootstrap), and
[ADR-0026](ADR-0026-strict-owner-isolation.md) (strict owner isolation, amended by ADR-0027), and
[ADR-0027](ADR-0027-role-based-access-control.md) (role-based access control and project membership).
