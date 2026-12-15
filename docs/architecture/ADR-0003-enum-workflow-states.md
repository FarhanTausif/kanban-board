# ADR-0003: Enum-based workflow states

- **Status:** superseded by [ADR-0019](ADR-0019-per-project-workflow-states.md)
- **Date:** 2026-11-30
- **Deciders:** project author

## Context

The MVP needs exactly four states: `BACKLOG`, `IN_PROGRESS`, `REVIEW`, `DONE`. A future version may allow
user-defined states. The domain must not depend on the database, and state values must never be reinterpreted
by reordering.

## Decision

We will model workflow states as a Java enum in the domain, persisted as a string, with a matching PostgreSQL
`CHECK` constraint in the initial migration. We will not build a `workflow_states` table in the MVP.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Database-backed `workflow_states` table | Needed only for runtime-configurable states; adds joins, ordering, and an admin surface now |
| String constants in the domain | No exhaustiveness, easy typos, weaker type safety |
| Persist ordinal values | Reordering enum constants would corrupt existing rows |

## Consequences

**Positive**

- Exhaustive `switch`/pattern matching and compile-time safety.
- Simple schema and queries; no join for the board.
- Enum order gives a deterministic column order.

**Negative / costs**

- Adding a state requires code change, new migration to replace `chk_task_state`, a client column, and redeploy.
- The state list is duplicated in Java and SQL; they can drift.
- Runtime customization is impossible without the future table.

**Neutral / follow-up**

- Add an integration test asserting the DB constraint matches the enum.
- When custom states become a requirement, write a superseding ADR and migrate `state` to `workflow_state_id`.

## Compliance

- `@Enumerated(EnumType.STRING)` on the JPA entity.
- `chk_task_state` in `V1__create_projects_and_tasks.sql`.
- Constraint/enum consistency test in the persistence test suite.

## Implementation note (2026-12-02)

The enum now lives in `com.example.kanban.model` as part of the layered model (ADR-0012). The decision is
unchanged.

## Superseded (2026-12-15)

[ADR-0019](ADR-0019-per-project-workflow-states.md) replaces the global enum with a per-project
`workflow_states` table. The enum, `chk_task_state`, and `tasks.state` are removed by
`V6__drop_legacy_task_state.sql`; tasks then reference `workflow_states(id)` through `state_id`. Renaming a
state no longer rewrites task rows, and adding a state no longer needs a code change.

