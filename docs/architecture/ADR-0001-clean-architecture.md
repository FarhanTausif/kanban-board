# ADR-0001: Clean Architecture with inward dependencies

- **Status:** superseded by ADR-0012
- **Date:** 2026-11-30
- **Deciders:** project author

## Context

The project is a learning vehicle for Robert C. Martin's Clean Architecture as much as a working Kanban board.
The business rules (task invariants, workflow states, state transitions) must remain testable without Spring
Boot, PostgreSQL, JPA, or the HTTP delivery framework, and the delivery/database must be replaceable.

The source plan (`kanban-plan.pdf`) proposes four conceptual layers: domain, application, interface adapters,
and frameworks/drivers, with a single Gradle module and package-by-layer organization.

## Decision

We will organize the code into `domain`, `application`, `adapter`, and `infrastructure` packages under
`com.example.kanban`, with all source dependencies pointing inward. The domain is plain Java; the application
exposes inbound ports and defines outbound ports; adapters implement the ports; infrastructure wires beans,
transactions, clocks, and configuration.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Single-layer Spring MVC app with services and repositories | Fastest, but the core would depend on Spring Data and a delivery framework; contradicts the project goal |
| Multi-module Gradle build with enforced module boundaries | Strong guarantee, but premature for one small app; package rules plus ArchUnit are enough (ADR-0002) |
| Hexagonal only, without naming Clean Architecture layers | Largely the same shape; the plan and book vocabulary are the learning target |

## Consequences

**Positive**

- Domain and application tests run as plain JUnit, quickly and deterministically.
- Persistence and delivery can change without touching business rules.
- A different delivery adapter can replace the REST adapter without rewriting use cases.

**Negative / costs**

- More types: ports, commands, mappers, adapters, wiring.
- Mapping between domain and JPA entities is manual boilerplate.
- Boundaries are only as strong as review discipline plus ArchUnit; packages do not enforce themselves.

**Neutral / follow-up**

- Add an ArchUnit test and keep `scripts/verify-architecture.sh` green.
- Record any boundary exception in a new ADR rather than silently importing outward.

## Compliance

- `scripts/verify-architecture.sh` checks forbidden imports.
- ArchUnit test `ArchitectureTest` enforces package rules (added in Phase 2).
- Review checklist in `.opencode/skills/clean-architecture/SKILL.md`.

## Superseded

Superseded on 2026-12-02 by [ADR-0012](ADR-0012-layered-architecture.md). The project moved to a standard
Spring Boot Layered Architecture to reduce indirection and make Spring internals (component scanning,
constructor injection, proxy-based transactions, MVC) the learning focus.
