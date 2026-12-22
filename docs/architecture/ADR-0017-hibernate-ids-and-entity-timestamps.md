# ADR-0017: Hibernate-generated IDs and entity-owned timestamps

- **Status:** accepted
- **Date:** 2026-12-07
- **Deciders:** project author

## Context

`Project` and `Task` were created with service-supplied UUIDs and service-supplied `Instant` timestamps. That
produced constructors and builders with long positional argument lists — `Task` had nine arguments, `Project`
six — where adjacent `String`, `Instant`, and enum arguments were easy to transpose. A code review asked for
`@GeneratedValue(strategy = GenerationType.UUID)` on the identifier and for `createdAt` to be set to
`Instant.now()` inside the entity, which removes three parameters from each creation path.

The previous rules — "UUIDs are generated in the service layer" and "inject `Clock` into services" — were
recorded in `AGENTS.md`, `PLAN.md`, the persistence/testing/spring-boot skills, and enforced partly by
`scripts/verify-architecture.sh`. Changing them requires this ADR.

## Decision

We will let Hibernate generate entity identifiers with `@GeneratedValue(strategy = GenerationType.UUID)` and
let the entities own their timestamps: constructors set `createdAt` and `updatedAt` from `Instant.now()`, and
`touch()` refreshes `updatedAt` on mutation. Services no longer receive a `Clock`; the `Clock` bean remains for
`LocalUserBootstrap`, which writes the `users` table through JDBC.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Keep service-generated UUIDs and injected `Clock` | Explicit and deterministic, but keeps long constructor/builder argument lists with type-adjacent values and adds no protection the database does not already provide |
| Keep service-generated IDs, only move timestamps into the entity | Removes two arguments but leaves the id parameter and a split ownership of time |
| JPA lifecycle callbacks (`@PrePersist`/`@PreUpdate`) with `Instant.now()` | Timestamps become visible only after a flush, so create/update responses would carry stale values unless every service used `saveAndFlush`; construction-time values keep responses correct |
| Hibernate `@CreationTimestamp`/`@UpdateTimestamp` | Same flush-visibility problem and ties the model to Hibernate annotations instead of plain JPA |
| A parameter object or builder for `Project` and `Task` only | Hides rather than removes the id/time arguments and still leaves the service as the time source |

## Consequences

**Positive**

- `Project` construction drops to three arguments; `Task` build paths drop `id`, `createdAt`, and `updatedAt`.
- Services have no clock dependency and no UUID plumbing; create/update/move read timestamps from the entity
  they just built or touched, so responses stay correct without an extra flush.
- Entity state is self-contained: a newly constructed project or task already has its creation timestamps.

**Negative / costs**

- Unit tests that mock repositories must assign ids to the entity the mock returns, because `persist` never
  runs. `TestEntities.withId(...)`/`withAudit(...)` provide that through reflection; persistence tests let
  Hibernate assign real values.
- Timestamp assertions become range-based (`before ≤ createdAt ≤ after`) instead of equality against a fixed
  clock. Exact persistence behaviour is covered by repository tests.
- PostgreSQL stores `TIMESTAMPTZ` with microsecond precision, so round-trip timestamp comparisons truncate to
  microseconds.
- `CreatedResponse` relies on `save(...)` returning the persisted instance with its id populated, which Spring
  Data does for new entities.

**Neutral / follow-up**

- Supersedes the ID and timestamp rules in `AGENTS.md` and `PLAN.md` that referenced service generation and
  the injected `Clock`; the ID/time rows in `docs/architecture/README.md` and the ID notes in
  `docs/architecture/ERD.md` are updated accordingly.
- `users.id` stays configured (`kanban.local-user.id`) because there is no `User` entity yet (ADR-0014,
  ADR-0016).

## Implementation note (2026-12-15)

[ADR-0020](ADR-0020-human-readable-ticket-keys.md) keeps this decision and adds a second, human-facing
identifier: `tasks.ticket_number` (sequential per project, allocated under a pessimistic project lock) plus an
immutable `projects.project_prefix`. The ticket key `PREFIX-N` is derived; the UUID stays the primary key, the
foreign key, the route id, and the `Location` value. Entity-owned timestamps are unchanged. [ADR-0021](ADR-0021-read-only-user-references.md)
also means `users` now has a read-only entity, though the configured id is still supplied by the bootstrap.

## Implementation note (2026-12-18)

`User` is now a Hibernate-generated entity (`@GeneratedValue(strategy = GenerationType.UUID)`) as well; the
configured local-user id/bootstrap are removed ([ADR-0024](ADR-0024-spring-security-authentication.md)).
`InitialAdminBootstrap` creates the first admin through `AccountService` with unsaved entities, so Hibernate
assigns its id and the entity owns timestamps; `AccountFixture` supplies explicit ids only for tests. The
clock bean remains for application-level non-entity time, while entities continue to own their timestamps.

## Compliance

- `scripts/verify-architecture.sh` rejects wall-clock reads in `service` and `controller`, so `Instant.now()`
  only appears in `model`.
- `ProjectTest`/`TaskTest` assert that construction owns both timestamps and that `touch()` moves `updatedAt`.
- `ProjectRepositoryTest`/`TaskRepositoryTest` assert that Hibernate assigns the id and timestamps on persist.
- Service tests assert generated ids and timestamp ranges; `./gradlew check` and the architecture script are the
  phase gate.
