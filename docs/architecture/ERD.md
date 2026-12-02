# Kanban Board — Entity Relationship Diagram

The MVP schema has two tables: `projects` and `tasks`. Each project owns exactly one implicit board (a
projection of its tasks); there is no separate board table. The JPA entities in `com.example.kanban.model`
map one-to-one to these tables.

## Mermaid ERD

```mermaid
erDiagram
    PROJECTS ||--o{ TASKS : "owns"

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
| `projects_pkey` | `id` | UNIQUE | Primary key |
| `tasks_pkey` | `id` | UNIQUE | Primary key |
| `idx_tasks_project_state_position` | `(project_id, state, position)` | B-tree | Per-column ordering |

## Relationships

- **projects → tasks (1:N)** — A project owns zero or more tasks. The FK `project_id` is `NOT NULL`, so every
  task belongs to exactly one project.
- **ON DELETE RESTRICT** — A project cannot be deleted while it still has tasks. The application deletes
  tasks first, then the project, inside one transaction (`ProjectService.deleteProject`).
- **No board table** — The board is a projection of a project's tasks grouped by `state`.

## Enum storage

`state` and `priority` are stored as enum **names** (`VARCHAR`), never ordinals. The DB `CHECK` constraint
and the Java enum must change together:

| Java enum | DB check values |
|---|---|
| `WorkflowState` | `BACKLOG`, `IN_PROGRESS`, `REVIEW`, `DONE` |
| `Priority` | `LOW`, `MEDIUM`, `HIGH`, `URGENT` |

## Layered package mapping

| Layer | Package | Responsibility |
|---|---|---|
| Model | `com.example.kanban.model` | JPA entities (`Project`, `Task`) + enums (`WorkflowState`, `Priority`) |
| Repository | `com.example.kanban.repository` | Spring Data JPA repositories + JPQL queries |
| Service | `com.example.kanban.service` | Business operations (`ProjectService`, `TaskService`) |
| DTO | `com.example.kanban.dto` | Request/response records for controllers |
| Controller | `com.example.kanban.controller` | `@Controller` (Thymeleaf) + `@RestController` (`/api`) |
| Config | `com.example.kanban.config` | Spring beans: `Clock`, wiring |
| Exception | `com.example.kanban.exception` | `ProjectNotFoundException`, `TaskNotFoundException` |

## Source

Schema: `src/main/resources/db/migration/V1__create_projects_and_tasks.sql`.
Decision: [ADR-0012](ADR-0012-layered-architecture.md). Board ownership: [ADR-0007](ADR-0007-project-owns-board.md).
