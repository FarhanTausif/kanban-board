# ADR-0008: Priority enum persisted as a string

- **Status:** accepted
- **Date:** 2026-12-01
- **Deciders:** project author

## Context

Tasks need a visible priority. The original plan listed priorities as a future extension. The refined MVP adds
them, but they must not complicate ordering, which remains position-based. The value must be stable across
enum reordering and easy to validate in the database.

## Decision

We will model priority as a required domain enum `LOW`, `MEDIUM`, `HIGH`, `URGENT`, defaulting to `MEDIUM`.
It is persisted with `@Enumerated(EnumType.STRING)` in a `VARCHAR(20)` column with a `CHECK` constraint. It is
returned as a JSON enum name and accepted on task create/update; it never affects ordering or filtering in the
MVP.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Persist ordinals | Reordering enum constants would silently change meaning |
| Free-text priority | No validation, inconsistent display, hard to query |
| Numeric 1–5 | More granular than needed; less readable in SQL and JSON |
| Separate `priorities` table | Runtime configurable, but unnecessary for four fixed levels |
| Use priority as the sort key | Conflicts with manual position ordering |

## Consequences

**Positive**

- Type safety and exhaustive client mapping.
- Stable storage; adding or reordering constants does not corrupt rows.
- Trivial schema and no joins.
- Priority can later drive filtering without a schema change.

**Negative / costs**

- Adding/removing a level requires an enum change, a migration replacing the check constraint, and client updates.
- The enum and SQL constraint can drift; a consistency test is required.
- No per-project custom priorities.
- No filtering or sorting by priority until a later change.

**Neutral / follow-up**

- Keep the priority mapping in one response mapper.
- If filtering is added, define whether it is client-side or a query, and record it.

## Compliance

- `priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM'` with `chk_task_priority`.
- `@Enumerated(EnumType.STRING)` on the entity.
- Persistence tests assert all four names are accepted and unknown values are rejected.
- Reviewers reject priority-based ordering.

## Implementation note (2026-12-02)

The enum now lives in `com.example.kanban.model`; services default omitted priorities to `MEDIUM` before
saving. The decision is unchanged.
