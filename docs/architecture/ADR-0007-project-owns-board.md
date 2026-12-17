# ADR-0007: Project owns an implicit board

- **Status:** accepted
- **Date:** 2026-12-01
- **Deciders:** project author

## Context

The original plan modeled one global board. The refined MVP requires multiple projects, each with its own Kanban
board over the same four workflow states. The PDF listed "multiple boards" as a future extension; it is now
core scope. We need to decide whether a board is an entity, a table, or a projection.

## Decision

We will model `Project` as the aggregate root for board metadata and treat the board as a projection of the
project's tasks. There is no `boards` table and no `Board` entity. `Task` stores an immutable `projectId` and
is always accessed through project-scoped ports and routes. Workflow states remain a single global enum.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| `Board` entity with a 1:1 relation to `Project` | Extra table, id, and lifecycle for no MVP behavior; one board per project is fixed |
| `boards` table with per-board workflow states | Needed only for configurable workflows; out of scope |
| Keep a single global board | Contradicts the refined product scope |
| `Task` with `@ManyToOne Project` | Adds lazy-loading risk and entity coupling for a reference the domain already has as a UUID |

## Consequences

**Positive**

- Minimal schema and domain: projects plus tasks.
- All projects share the same state model, so columns and tests are uniform.
- Project-scoped ports make cross-project leaks visible in signatures.
- Multiple boards per project can later be added by introducing a `Board` aggregate and a `board_id` column.

**Negative / costs**

- A board cannot have its own name, description, or custom states.
- Task/board queries must always carry `projectId`; an unscoped lookup is a bug.
- Adding boards per project later requires a migration and a scoping redesign.
- Counting tasks for the project list endpoint needs an explicit grouped query.

**Neutral / follow-up**

- Keep `TaskJpaEntity.projectId` as a UUID column, not an association.
- Any future board entity must be introduced through a superseding ADR.

## Compliance

- V1 has `projects` and `tasks` only; no `boards` table.
- `TaskRepository` exposes only project-scoped task lookups.
- Routes nest tasks under `/api/projects/{projectId}`.
- Tests cover two projects with identical positions and cross-project 404s.

## Implementation note (2026-12-02)

After ADR-0012, "port" in this record means the project-scoped repository method
(`findByProjectIdAndId`, `findAllForProject`, `nextPosition`) and the matching service method. The decision
is unchanged.

## Amended by ADR-0019 (2026-12-15)

[ADR-0019](ADR-0019-per-project-workflow-states.md) keeps the one-board-per-project projection decision but
replaces the global workflow-state enum with per-project ordered `workflow_states` rows referenced by task
`stateId`; projects no longer share one fixed state list.

## Implementation note (2026-12-15)

[ADR-0019](ADR-0019-per-project-workflow-states.md) removes the "single global enum" sentence: each project now
owns an ordered `workflow_states` list, and `tasks.state_id` references it. The board is still a projection
with no `boards` table, board columns now come from `workflow_states.position` instead of enum order, and cards
remain ordered by `position` within `(project, state_id)`.

