---
name: Persistence and Flyway
description: PostgreSQL schema, Flyway migrations, JPA entity vs domain mapping, JPQL queries, enum and position rules, and adapter design for this project.
---

# Persistence and Flyway

## Schema (V1)

Table `tasks`:

| Column | Type | Constraint |
| --- | --- | --- |
| `id` | `UUID` | primary key |
| `title` | `VARCHAR(150)` | not null |
| `description` | `TEXT` | null |
| `state` | `VARCHAR(30)` | not null, `chk_task_state` |
| `position` | `INTEGER` | not null default 0, `>= 0` |
| `created_at` | `TIMESTAMPTZ` | not null |
| `updated_at` | `TIMESTAMPTZ` | not null |

Index: `idx_tasks_state_position (state, position)`.

Do not add a `UNIQUE (state, position)` constraint: append-to-end plus reordering would need immediate
reindexing. Gaps are allowed; order by `position`.

## Migration rules

- Location: `src/main/resources/db/migration`.
- Naming: `V<n>__<snake_case_description>.sql` (e.g. `V1__create_tasks_table.sql`).
- Never edit an applied migration. Add `V2__...` instead.
- No Hibernate schema generation. `ddl-auto: validate` only.
- Add the migration **before** or **with** the entity; otherwise startup fails validation.
- Flyway already ran once against `kanban_db` and created `flyway_schema_history` with zero migrations, so V1
  will be applied normally on the next start.
- Destructive resets are local-only: drop the schema and re-run. Never script this against shared databases.

## Domain ↔ persistence

- Domain `Task` is a plain class; no annotations.
- `TaskJpaEntity` lives in `adapter/out/persistence`; it may use `@Entity`, `@Id`, `@Column`,
  `@Enumerated(EnumType.STRING)`.
- Mapping happens only in `TaskPersistenceMapper`.
- The adapter implements `TaskRepository`; Spring Data lives behind `SpringDataTaskRepository`.
- Do not expose the JPA entity outside the adapter. Do not return it from a use case.

```java
@Repository
public class JpaTaskRepositoryAdapter implements TaskRepository {
    private final SpringDataTaskRepository springData;
    private final TaskPersistenceMapper mapper;

    @Override
    public Task save(Task task) {
        TaskJpaEntity saved = springData.save(mapper.toEntity(task));
        return mapper.toDomain(saved);
    }
}
```

## Enum rules

- Persist `WorkflowState` as a string: `@Enumerated(EnumType.STRING)` + `VARCHAR(30)`.
- The DB `CHECK` constraint mirrors the enum. Both must change together, plus a test that compares them:

```java
@Test
void db_constraint_matches_enum() {
    // SELECT pg_get_constraintdef(...) and assert every enum name appears, and nothing else
}
```

- Adding `TESTING` later requires: enum constant, new migration dropping/recreating `chk_task_state`, UI column,
  and the consistency test. Record it in an ADR first.

## IDs and time

- UUID generated in the domain (`UUID.randomUUID()`), never `@GeneratedValue`.
- `Instant` maps to `TIMESTAMPTZ` with Hibernate 6/7 defaults. Set
  `spring.jpa.properties.hibernate.jdbc.time_zone: UTC` once persistence tests exist.
- Do not use `LocalDateTime` on the domain or the entity.

## Position semantics

- 0-based, per state.
- Create: `position = nextPosition(state)`, implemented as `coalesce(max(position), -1) + 1`.
- Move: append to the end of the destination state (same formula); no arbitrary insert in the MVP.
- Delete: leave a gap. Do not reindex.
- Reorder use case: deferred. When added, define dense vs sparse positions and locking in an ADR.
- Port addition:

```java
int nextPosition(WorkflowState state);
```

with JPQL:

```java
@Query("""
        SELECT COALESCE(MAX(t.position), -1) + 1
        FROM TaskJpaEntity t
        WHERE t.state = :state
        """)
int nextPosition(@Param("state") WorkflowState state);
```

## JPQL

- Prefer JPQL over native SQL. Native SQL only for PostgreSQL-specific behavior, with a comment explaining why.
- Query entities, not projections, unless a read model genuinely needs one.
- Sorting/grouping for the board is done in the application layer with an `EnumMap`, not with SQL `CASE`.
- Name queries after intent: `findAllByStateOrderByPositionAsc`, `nextPosition`.

## Transactions and concurrency

- The adapter participates in the use case transaction; do not open nested transactions.
- Optimistic locking is deferred. If added, `version` must be part of the domain model (or the adapter must
  mutate a managed entity inside one transaction) — a `version` only on the detached JPA entity does not
  protect the map-to-domain flow.
- Assume last-write-wins in the MVP; state it in the ADR/comments where it matters.

## Testing

- Testcontainers (tagged) is the clean-slate option; see the `testing` skill.
- With the local profile, use a dedicated `kanban_test` database. Do not point tests at `kanban_db`.
- Assert: save/load round trip, enum string persistence, ordering by position, `nextPosition`, constraint
  rejection for a negative position and an unknown state.

## Review checklist

- [ ] New/changed schema is a Flyway migration, not entity annotations alone.
- [ ] `ddl-auto` remains `validate`.
- [ ] Entity is inside the persistence adapter and never leaks.
- [ ] Enum is stored as a string; constraint and enum agree (with a test).
- [ ] Positions follow append-to-end and are non-negative.
- [ ] JPQL reads naturally; no native SQL without a reason.
- [ ] Maps `Instant`, not `LocalDateTime`.
