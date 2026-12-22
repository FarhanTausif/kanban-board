# ADR-0019: Per-project workflow states

- **Status:** accepted
- **Date:** 2026-12-15
- **Deciders:** project author

## Context

[ADR-0003](ADR-0003-enum-workflow-states.md) modeled workflow states as a global Java enum persisted as a
string, with a matching PostgreSQL `CHECK` constraint, and [ADR-0007](ADR-0007-project-owns-board.md) gave
every project the same four states. That is simple and type-safe, but it cannot satisfy issue #5: a project
must be able to select from a predefined list of states, reorder them, add custom states, and remove states
while creating or updating the project.

The enum has three concrete limits:

- Adding or renaming a state requires a code change, a migration that rewrites `chk_task_state`, and a
  redeploy. Every project sees the change.
- A project cannot have its own column order or a subset of the predefined states.
- `tasks.state` stores a name, so renaming a state means rewriting task rows and every client contract.

The board remains a projection of a project's tasks; there is still no `boards` table. Task positions are
already scoped per `(project, state)`, and cross-project task access is already reported as missing (404).
The new state model must preserve both rules.

## Decision

We will replace the global `WorkflowState` enum with a per-project `workflow_states` table:

- `workflow_states(id, project_id, name, position, created_at, updated_at)`, with `project_id` referencing
  `projects(id)` `ON DELETE RESTRICT`, a case-insensitive unique name per project, and an index on
  `(project_id, position)`.
- `tasks.state` becomes `tasks.state_id UUID NOT NULL` referencing `workflow_states(id)`
  `ON DELETE RESTRICT`. The old `state` column and `chk_task_state` constraint are removed by a later
  migration.
- New projects receive the seven predefined states in order: `Backlog`, `To Do`, `In Progress`, `Review`,
  `Verification`, `Blocked`, `Done`. Existing projects are back-filled with the same list.
- A project must always have at least one state. The service normalizes positions to `0..n-1` after every
  create, rename, reorder, add, or remove.
- A state may be renamed or reordered without touching tasks, because tasks reference the state id.
- A state that still contains tasks cannot be removed. The service reports a conflict (409) and the database
  foreign key is the final safety net.
- Every task operation remains project-scoped: a state id from another project is reported as missing (404).
- Board columns are ordered by `workflow_states.position`; cards are ordered by `tasks.position` within a
  `(project, state_id)` pair. Priority never participates in ordering.

The existing task-position rule, append-to-end on create/move, is unchanged; only the state reference changes.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Keep the enum and add global states | Every new state is still a code change plus a migration, and all projects share it; does not satisfy per-project configuration |
| Store a JSON array of state names on `projects` | No referential integrity, no stable ids, no per-state ordering index, and task rows would still need a name or index |
| Introduce a `boards` entity with per-board states | Adds a lifecycle and table for a board that is still exactly one per project; more schema than the feature needs |
| Store `state` as a free-form string on tasks | Renaming a state means rewriting tasks, and a typo silently creates a new column |
| Add a unique constraint on `(project_id, position)` | Reorder swaps would violate it mid-update; the service can normalize inside one transaction without it |
| Keep a global enum alongside the table | Two sources of truth; clients and tests would disagree about whether a state is an enum value or a row |

## Consequences

**Positive**

- Projects can add, rename, reorder, and remove columns at runtime without a code change or migration.
- State ids are stable, so renaming a column does not rewrite task rows or break links.
- The database expresses the real ownership: a state belongs to one project, and a task references a state
  that belongs to its project.
- The board remains a projection; there is still no board table or board lifecycle.
- Query and API shapes carry state ids and names explicitly, which is friendlier to non-Java clients.

**Negative / costs**

- One migration creates the table and back-fills existing projects and tasks; another later drops the legacy
  `state` column.
- The board query must load states and tasks and group them; the old code could use `EnumMap`.
- The API contract changes from a global enum to `stateId`/`stateName` and a column list.
- Removing a state in use needs a deliberate user decision; the application blocks it rather than guessing a
  destination.
- The predefined list lives in application code; adding a new preset is still a code change, though users can
  create custom states without one.

**Neutral / follow-up**

- [ADR-0003](ADR-0003-enum-workflow-states.md) is superseded by this record; [ADR-0007](ADR-0007-project-owns-board.md)
  remains accepted, with its global-state sentence amended.
- `docs/architecture/ERD.md`, the persistence/project-board/thymeleaf/testing skills, and the API contract are
  updated with the new table and ids.
- State categories, WIP limits, and per-state policies such as "Blocked" are future extensions; this ADR only
  stores a name and an order.

## Compliance

- Migrations: `V5__add_workflow_states_and_task_state_id.sql` creates and back-fills; `V6__drop_legacy_task_state.sql`
  removes the old column and check. V1–V4 are never edited.
- `WorkflowState` is a JPA entity in `model`; `Task` stores `UUID stateId`, not an association.
- `WorkflowStateRepository` exposes only project-scoped lookups and ordered lists; `TaskRepository.nextPosition`
  takes a `stateId`.
- Service tests cover add, rename, reorder, remove-empty, remove-in-use, last-state rejection, cross-project
  state ids, and board ordering; persistence tests assert the FK and unique index.
- `scripts/verify-architecture.sh` keeps entities out of controllers and DTOs, and `./gradlew check` is the
  gate.
