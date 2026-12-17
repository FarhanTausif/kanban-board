# Kanban Board — Entity Relationship Diagram

The schema has four tables: `users`, `projects`, `workflow_states`, and `tasks`. A user owns zero or many
projects (`projects.owner_id`, added by `V3`), and a project defines its own ordered workflow columns
(`workflow_states`, added by `V5`). Tasks belong to exactly one project and one workflow state; they inherit
project ownership and have no `owner_id` of their own. Tickets also reference users as optional assignee and
tester and as an immutable reporter (added by `V7`). `users` is Spring Security groundwork and is mapped
read-only for the ticket user directory (see [ADR-0014](ADR-0014-users-table-ahead-of-spring-security.md),
[ADR-0015](ADR-0015-project-ownership.md), and [ADR-0021](ADR-0021-read-only-user-references.md)).

Each project owns exactly one implicit board: a projection of its tasks grouped by its `workflow_states` rows.
There is no `boards` table. A ticket has both an opaque UUID resource id and a human-readable derived key
`project_prefix + "-" + ticket_number` (ADR-0020). The JPA entities in `com.example.kanban.model` map
one-to-one to the four tables; `User` is read-only and exposes no credentials.

## Mermaid ERD

```mermaid
erDiagram
    USERS ||--o{ PROJECTS : "owns"
    USERS |o--o{ TASKS : "is assigned"
    USERS ||--o{ TASKS : "reports"
    USERS |o--o{ TASKS : "tests"
    PROJECTS ||--o{ WORKFLOW_STATES : "defines"
    PROJECTS ||--o{ TASKS : "contains"
    WORKFLOW_STATES ||--o{ TASKS : "groups"

    USERS {
        uuid id PK "configured UUID for the local user"
        varchar username "NOT NULL, unique, trimmed non-empty, max 120"
        varchar password_hash "NOT NULL, encoded hash only, no accessor"
        varchar role "USER / ADMIN, default USER"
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

Spring Security groundwork (`V2`) and the read-only account directory referenced by project ownership and
ticket roles (`V3`, `V7`). `model.User` maps the table, but `UserRepository` is read-only and no login or user
management exists (ADR-0014, ADR-0021).

| Column | Type | Nullable | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | NO | PRIMARY KEY | Configured UUID (`kanban.local-user.id`); seeded by `LocalUserBootstrap` outside tests (ADR-0016) |
| `username` | `VARCHAR(120)` | NO | `UNIQUE`, `CHECK (btrim(username) <> '')` | Directory display name and future login identifier; case-sensitive |
| `password_hash` | `VARCHAR(255)` | NO | `CHECK (btrim(password_hash) <> '')` | Encoded hash only; mapped for schema validation but has no accessor and never leaves persistence |
| `role` | `VARCHAR(30)` | NO | `CHECK (role IN ('USER', 'ADMIN')) DEFAULT 'USER'` | Account role (`UserRole`), not a ticket role |
| `enabled` | `BOOLEAN` | NO | `DEFAULT TRUE` | Future `UserDetails.isEnabled()` |
| `created_at` | `TIMESTAMPTZ` | NO | — | Set on creation |
| `updated_at` | `TIMESTAMPTZ` | NO | — | Set on update |

### `projects`

| Column | Type | Nullable | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | NO | PRIMARY KEY | Hibernate-generated UUID (`@GeneratedValue`) |
| `owner_id` | `UUID` | NO | FK → `users(id)` ON DELETE RESTRICT | Immutable; the user who owns the project; resolved from `CurrentUserProvider` |
| `project_prefix` | `VARCHAR(10)` | NO | `UNIQUE`, `CHECK (project_prefix ~ '^[A-Z][A-Z0-9]{1,9}$')` | Immutable after creation; normalized uppercase; part of every ticket key (ADR-0020) |
| `ticket_counter` | `BIGINT` | NO | `DEFAULT 0` | Last allocated project-local ticket number; incremented under a pessimistic project lock |
| `name` | `VARCHAR(120)` | NO | `CHECK (btrim(name) <> '')` | Trimmed, non-empty; duplicates allowed |
| `description` | `TEXT` | YES | — | Optional |
| `created_at` | `TIMESTAMPTZ` | NO | — | Set on creation |
| `updated_at` | `TIMESTAMPTZ` | NO | — | Set on creation and update |

### `workflow_states`

Per-project ordered board columns (ADR-0019). Each project has at least one state; new projects receive the
seven predefined states (`Backlog`, `To Do`, `In Progress`, `Review`, `Verification`, `Blocked`, `Done`) unless
the create request supplies its own ordered list. State names are unique per project case-insensitively and at
most 80 characters. Positions are normalized to `0..n-1` by the service after every create/update.

| Column | Type | Nullable | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | NO | PRIMARY KEY | Hibernate-generated UUID (`@GeneratedValue`); stable task reference |
| `project_id` | `UUID` | NO | FK → `projects(id)` ON DELETE RESTRICT | Immutable; the state belongs to exactly one project |
| `name` | `VARCHAR(80)` | NO | `CHECK (btrim(name) <> '')`; unique index on `(project_id, lower(name))` | Renaming does not rewrite tasks |
| `position` | `INTEGER` | NO | `CHECK (position >= 0)` | Ordered board column index; normalized by the service |
| `created_at` | `TIMESTAMPTZ` | NO | — | Set on creation |
| `updated_at` | `TIMESTAMPTZ` | NO | — | Set on creation and update |

### `tasks`

| Column | Type | Nullable | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | NO | PRIMARY KEY | Hibernate-generated UUID (`@GeneratedValue`); routes and `Location` use this id |
| `project_id` | `UUID` | NO | FK → `projects(id)` ON DELETE RESTRICT | Immutable; project-scoped; no JPA association |
| `ticket_number` | `BIGINT` | NO | `CHECK (ticket_number > 0)`, `UNIQUE (project_id, ticket_number)` | Project-local, starts at 1, immutable; allocated under the project row lock |
| `title` | `VARCHAR(150)` | NO | `CHECK (btrim(title) <> '')` | Trimmed, non-empty |
| `description` | `TEXT` | YES | — | Optional |
| `type` | `VARCHAR(20)` | NO | `CHECK (type IN ('EPIC','STORY','TASK','BUG','ENHANCEMENT','SUB_TASK')) DEFAULT 'TASK'` | `TaskType` enum stored by name; create default `TASK` |
| `story_points` | `INTEGER` | YES | `CHECK (story_points IS NULL OR story_points >= 0)` | Optional; clearing on update stores `NULL` |
| `state_id` | `UUID` | NO | FK → `workflow_states(id)` ON DELETE RESTRICT | References a state belonging to the task's project; enforced by project-scoped service lookups |
| `priority` | `VARCHAR(20)` | NO | `CHECK (priority IN ('LOW','MEDIUM','HIGH','URGENT')) DEFAULT 'MEDIUM'` | `Priority` enum stored by name; create default `MEDIUM`; display only |
| `position` | `INTEGER` | NO | `CHECK (position >= 0)` | Per `(project_id, state_id)`; append-to-end on create/move, normalized to `0..n-1` by within-column reorder (ADR-0023); gaps tolerated otherwise |
| `assignee_id` | `UUID` | YES | FK → `users(id)` ON DELETE RESTRICT | Optional; validated user id; clearing on update stores `NULL` |
| `reporter_id` | `UUID` | NO | FK → `users(id)` ON DELETE RESTRICT | Resolved from `CurrentUserProvider` on create; immutable afterwards |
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
| `uq_users_username` | `users` | `username` | One account per login name |
| `projects_pkey` | `projects` | `id` | Primary key |
| `uq_projects_project_prefix` | `projects` | `project_prefix` | Ticket key prefixes are unique (case-normalized to uppercase) |
| `idx_projects_owner_id` | `projects` | `owner_id` | Owner-scoped project lookups |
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
  `owner_id` is `NOT NULL`. Ownership is recorded now; owner-scoped queries and cross-owner 404 arrive with the
  security phase.
- **projects → workflow_states (1:N)** — Every project defines at least one ordered workflow state. Removing a
  state that still contains tasks is blocked by the service (409) and by the `ON DELETE RESTRICT` foreign key.
- **projects → tasks (1:N)** — A project owns zero or more tasks. The FK `project_id` is `NOT NULL`, so every
  task belongs to exactly one project. Tasks inherit ownership through their project; they have no `owner_id`.
- **workflow_states → tasks (1:N)** — Every task references one state via `state_id`. The state lookup is
  project-scoped in the service, so a state id from another project behaves like a missing state (404).
- **users → tasks (assignee, reporter, tester)** — A user may be assigned to, report, or test zero or many
  tasks. `reporter_id` is required and immutable through the application; `assignee_id` and `tester_id` are
  optional and may be cleared. A user row referenced by a task cannot be deleted while the reference exists
  (`ON DELETE RESTRICT`).
- **ON DELETE RESTRICT** — A user cannot be deleted while they own projects or are referenced by tasks; a
  project cannot be deleted while it still has tasks or workflow states; a state cannot be deleted while tasks
  reference it. Deletions are explicit in the application: `ProjectService.deleteProject` deletes tasks, then
  workflow states, then the project in one transaction.
- **No board table** — The board is a projection of a project's workflow states and tasks. Columns are ordered
  by `workflow_states.position`; cards are ordered by `tasks.position` within each `(project, state)`. Cards
  change state with an append-to-end move and can be reordered within their current column through the position
  sub-resource (ADR-0023).

## Enum and role storage

`priority` and `type` are stored as Java enum **names** (`EnumType.STRING`), never ordinals. `users.role` is an
enum-like name checked by the database; `UserRole` exists in the model, but no security layer uses it yet. The
DB `CHECK` constraint and Java enum must change together. Workflow state names are row data, not an enum.

| Java type | DB check values | Notes |
|---|---|---|
| `Priority` | `LOW`, `MEDIUM`, `HIGH`, `URGENT` | Task display data; never participates in ordering/filtering |
| `TaskType` | `EPIC`, `STORY`, `TASK`, `BUG`, `ENHANCEMENT`, `SUB_TASK` | New tasks default to `TASK` |
| `UserRole` | `USER`, `ADMIN` | Account role only; no login/security wiring yet |
| Workflow state name | Any trimmed non-empty `VARCHAR(80)` | Per-project row in `workflow_states`, unique case-insensitively |

## Migration history

| Migration | Purpose |
|---|---|
| `V1__create_projects_and_tasks.sql` | Creates `projects` and `tasks` with initial FK, checks, position index, and legacy global state column |
| `V2__create_users.sql` | Creates `users` with unique username and account role check (ADR-0014) |
| `V3__add_project_owner.sql` | Adds `projects.owner_id` FK to `users` and owner index (ADR-0015) |
| `V4__add_project_prefix_and_ticket_numbers.sql` | Adds `project_prefix`, `ticket_counter`, and `tasks.ticket_number`; back-fills prefixes/numbers; adds uniqueness and format checks (ADR-0020) |
| `V5__add_workflow_states_and_task_state_id.sql` | Creates `workflow_states`, back-fills seven default states and `tasks.state_id`, adds FK/index (ADR-0019) |
| `V6__drop_legacy_task_state.sql` | Drops the legacy global `tasks.state` column and its check constraint (ADR-0019) |
| `V7__add_ticket_metadata.sql` | Adds `type`, `story_points`, `assignee_id`, `reporter_id`, and `tester_id`; back-fills reporter from project owner; adds checks, FKs, and indexes (ADR-0021) |

V1–V7 are the current schema. Applied migrations are never edited; future changes add the next numbered file.

## Layered package mapping

| Layer | Package | Responsibility |
|---|---|---|
| Model | `com.example.kanban.model` | JPA entities `Project`, `Task`, `User`, `WorkflowState` + enums `Priority`, `TaskType`, `UserRole`; no Spring MVC/Thymeleaf annotations; `User` has no credential accessor |
| Repository | `com.example.kanban.repository` | Spring Data JPA repositories + JPQL: `ProjectRepository`, `TaskRepository`, `WorkflowStateRepository`, read-only `UserRepository` |
| Service | `com.example.kanban.service` | Business operations: `ProjectService`, `TaskService`, read-only `UserService`, `CurrentUserProvider`; entity ↔ DTO mapping |
| DTO | `com.example.kanban.dto` | Request/response records and page form records; only `UserSummaryResponse(id, username)` crosses HTTP for users |
| Controller | `com.example.kanban.controller` | `@Controller` Thymeleaf pages + `@RestController` `/api/v1` JSON + scoped exception advices |
| Config | `com.example.kanban.config` | `Clock` and `CurrentUserProvider` beans, local-user properties/bootstrap |
| Exception | `com.example.kanban.exception` | `ProjectNotFoundException`, `TaskNotFoundException`, `ProjectPrefixAlreadyUsedException`, `WorkflowStateNotFoundException`, `WorkflowStateInUseException` |

## Source

Schema migrations:
`src/main/resources/db/migration/V1__create_projects_and_tasks.sql`,
`V2__create_users.sql`, `V3__add_project_owner.sql`,
`V4__add_project_prefix_and_ticket_numbers.sql`,
`V5__add_workflow_states_and_task_state_id.sql`, `V6__drop_legacy_task_state.sql`, and
`V7__add_ticket_metadata.sql`.

Decisions: [ADR-0007](ADR-0007-project-owns-board.md) (board ownership),
[ADR-0008](ADR-0008-priority-enum.md) (priority),
[ADR-0009](ADR-0009-project-deletion.md) (project deletion),
[ADR-0012](ADR-0012-layered-architecture.md) (layers),
[ADR-0014](ADR-0014-users-table-ahead-of-spring-security.md) (users),
[ADR-0015](ADR-0015-project-ownership.md) (ownership),
[ADR-0016](ADR-0016-single-local-user.md) (local user),
[ADR-0019](ADR-0019-per-project-workflow-states.md) (per-project workflow states),
[ADR-0020](ADR-0020-human-readable-ticket-keys.md) (ticket keys),
[ADR-0021](ADR-0021-read-only-user-references.md) (read-only user references),
[ADR-0022](ADR-0022-pre-release-api-evolution.md) (pre-release `v1` evolution), and
[ADR-0023](ADR-0023-drag-and-drop-task-reordering.md) (drag-and-drop and within-column task reordering).
