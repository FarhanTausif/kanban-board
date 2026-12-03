# Kanban Board — Entity Relationship Diagram

The schema has three tables: `users`, `projects`, and `tasks`. `users` is Spring Security groundwork added by
`V2`; it is not linked to projects or tasks yet (see [ADR-0014](ADR-0014-users-table-ahead-of-spring-security.md)).
Each project owns exactly one implicit board (a projection of its tasks); there is no separate board table. The
JPA entities in `com.example.kanban.model` map one-to-one to their tables; the `User` entity is deferred until
the security phase.

## Mermaid ERD

```mermaid
erDiagram
    PROJECTS ||--o{ TASKS : "owns"

    USERS {
        uuid id PK "application-generated UUID"
        varchar username "NOT NULL, unique, trimmed non-empty, max 120"
        varchar password_hash "NOT NULL, encoded hash only, max 255"
        varchar role "USER / ADMIN, default USER"
        boolean enabled "NOT NULL, default true"
        timestamptz created_at "NOT NULL, set on creation"
        timestamptz updated_at "NOT NULL, set on update"
    }

    PROJECTS {
        uuid id PK "application-generated UUID"
        varchar name "NOT NULL, trimmed non-empty, max 120"
        text description "nullable"
        timestamptz created_at "NOT NULL, set on creation"
        timestamptz updated_at "NOT NULL, set on creation and update"
    }

    TASKS {
        uuid id PK "application-generated UUID"
        uuid project_id FK "NOT NULL, immutable, references projects.id"
        varchar title "NOT NULL, trimmed non-empty, max 150"
        text description "nullable"
        varchar state "BACKLOG / IN_PROGRESS / REVIEW / DONE"
        varchar priority "LOW / MEDIUM / HIGH / URGENT, default MEDIUM"
        integer position ">= 0, scoped per project_id and state"
        timestamptz created_at "NOT NULL, set on creation"
        timestamptz updated_at "NOT NULL, set on every mutation"
    }
```

## Tables

### `users`

Spring Security groundwork (V2). No entity, repository, or login flow exists yet, and no project or task
references a user.

| Column | Type | Nullable | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | NO | PRIMARY KEY | Application-generated UUID |
| `username` | `VARCHAR(120)` | NO | `UNIQUE`, `CHECK (btrim(username) <> '')` | Login identifier; case-sensitive |
| `password_hash` | `VARCHAR(255)` | NO | `CHECK (btrim(password_hash) <> '')` | Encoded hash only; never plaintext |
| `role` | `VARCHAR(30)` | NO | `CHECK (role IN ('USER', 'ADMIN')) DEFAULT 'USER'` | Mapped to `ROLE_*` by Spring Security |
| `enabled` | `BOOLEAN` | NO | `DEFAULT TRUE` | `UserDetails.isEnabled()` |
| `created_at` | `TIMESTAMPTZ` | NO | — | Set on creation |
| `updated_at` | `TIMESTAMPTZ` | NO | — | Set on update |

### `projects`

| Column | Type | Nullable | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | NO | PRIMARY KEY | Application-generated UUID |
| `name` | `VARCHAR(120)` | NO | `CHECK (btrim(name) <> '')` | Trimmed, non-empty; duplicates allowed |
| `description` | `TEXT` | YES | — | Optional |
| `created_at` | `TIMESTAMPTZ` | NO | — | Set on creation |
| `updated_at` | `TIMESTAMPTZ` | NO | — | Set on creation and update |

### `tasks`

| Column | Type | Nullable | Constraints | Notes |
|---|---|---|---|---|
| `id` | `UUID` | NO | PRIMARY KEY | Application-generated UUID |
| `project_id` | `UUID` | NO | FK → `projects(id)` ON DELETE RESTRICT | Immutable; project-scoped |
| `title` | `VARCHAR(150)` | NO | `CHECK (btrim(title) <> '')` | Trimmed, non-empty |
| `description` | `TEXT` | YES | — | Optional |
| `state` | `VARCHAR(30)` | NO | `CHECK (state IN (...))` | `BACKLOG`/`IN_PROGRESS`/`REVIEW`/`DONE` |
| `priority` | `VARCHAR(20)` | NO | `CHECK (priority IN (...)) DEFAULT 'MEDIUM'` | `LOW`/`MEDIUM`/`HIGH`/`URGENT` |
| `position` | `INTEGER` | NO | `CHECK (position >= 0)` | Per `(project_id, state)`, append-to-end |
| `created_at` | `TIMESTAMPTZ` | NO | — | Set on creation |
| `updated_at` | `TIMESTAMPTZ` | NO | — | Set on every mutation |

### Indexes

| Index | Columns | Type | Notes |
|---|---|---|---|
| `users_pkey` | `id` | UNIQUE | Primary key |
| `uq_users_username` | `username` | UNIQUE | One account per login name |
| `projects_pkey` | `id` | UNIQUE | Primary key |
| `tasks_pkey` | `id` | UNIQUE | Primary key |
| `idx_tasks_project_state_position` | `(project_id, state, position)` | B-tree | Per-column ordering |

## Relationships

- **projects → tasks (1:N)** — A project owns zero or more tasks. The FK `project_id` is `NOT NULL`, so every
  task belongs to exactly one project.
- **users (no relationship yet)** — The `users` table is intentionally unlinked. Ownership of projects and
  tasks is a future ADR and migration; the MVP stays single-user.
- **ON DELETE RESTRICT** — A project cannot be deleted while it still has tasks. The application deletes
  tasks first, then the project, inside one transaction (`ProjectService.deleteProject`).
- **No board table** — The board is a projection of a project's tasks grouped by `state`.

## Enum and role storage

`state`, `priority`, and `role` are stored as enum-like **names** (`VARCHAR`), never ordinals. The DB `CHECK`
constraint and the Java type must change together:

| Java type | DB check values |
|---|---|
| `WorkflowState` | `BACKLOG`, `IN_PROGRESS`, `REVIEW`, `DONE` |
| `Priority` | `LOW`, `MEDIUM`, `HIGH`, `URGENT` |
| `UserRole` (future) | `USER`, `ADMIN` |

## Layered package mapping

| Layer | Package | Responsibility |
|---|---|---|
| Model | `com.example.kanban.model` | JPA entities (`Project`, `Task`) + enums (`WorkflowState`, `Priority`); `User` deferred to the security phase |
| Repository | `com.example.kanban.repository` | Spring Data JPA repositories + JPQL queries |
| Service | `com.example.kanban.service` | Business operations (`ProjectService`, `TaskService`) |
| DTO | `com.example.kanban.dto` | Request/response records for controllers |
| Controller | `com.example.kanban.controller` | `@Controller` (Thymeleaf) + `@RestController` (`/api`) |
| Config | `com.example.kanban.config` | Spring beans: `Clock`, wiring |
| Exception | `com.example.kanban.exception` | `ProjectNotFoundException`, `TaskNotFoundException` |

## Source

Schema: `src/main/resources/db/migration/V1__create_projects_and_tasks.sql` and
`V2__create_users.sql`.
Decisions: [ADR-0012](ADR-0012-layered-architecture.md) (layers),
[ADR-0014](ADR-0014-users-table-ahead-of-spring-security.md) (users),
[ADR-0007](ADR-0007-project-owns-board.md) (board ownership).
