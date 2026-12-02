# ADR-0004: Separate JPA entity and domain model

- **Status:** superseded by ADR-0012
- **Date:** 2026-11-30
- **Deciders:** project author

## Context

JPA entities are mutable, proxyable, require a no-arg constructor, and carry framework annotations. Letting
the domain model double as the entity would tie business rules to Hibernate and make the domain harder to test.
The plan requires a plain-Java `Task` and a separate persistence model.

## Decision

We will keep `Task` framework-free and introduce `TaskJpaEntity` plus `TaskPersistenceMapper` inside
`adapter/out/persistence`. The adapter implements the application's `TaskRepository` port and is the only
place that knows about JPA.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Annotate the domain `Task` as `@Entity` | Violates the dependency rule; drags Spring/JPA into the core |
| MapStruct or another mapper generator | Extra dependency and build step for five fields; manual mapping is clearer |
| Records as JPA entities | JPA requires a mutable entity with a no-arg constructor; records do not fit |

## Consequences

**Positive**

- Domain tests need no Spring or database.
- Schema changes are isolated to the adapter.
- The persistence model can diverge (e.g., add `version`, audit columns) without changing the domain.

**Negative / costs**

- Manual mapping code for every field; easy to forget a field.
- Two models to keep in sync.
- Optimistic locking cannot be added to the entity alone: the version must flow through the domain or the
  adapter must mutate a managed entity inside one transaction.

**Neutral / follow-up**

- Add round-trip mapping tests (domain → entity → domain).
- Defer optimistic locking; if required, write an ADR that includes `version` in the domain.

## Compliance

- `domain` package contains no `@Entity`/`@Id`/`@Column` (ArchUnit + grep guard).
- Persistence tests cover mapping and constraints.

## Superseded

Superseded on 2026-12-02 by [ADR-0012](ADR-0012-layered-architecture.md). The JPA entities in `model` are now
the application model; there is no separate domain entity or persistence mapper.
