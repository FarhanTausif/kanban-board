# ADR-0002: Single Gradle module

- **Status:** accepted
- **Date:** 2026-11-30
- **Deciders:** project author

## Context

Clean Architecture can be enforced at compile time with separate Gradle modules (domain, application,
adapters, infrastructure). This project is a single Spring Boot application with one team member and a small
domain. The source plan recommends one module to avoid premature complexity.

## Decision

We will keep a single Gradle module and express layer boundaries through packages, review rules, ArchUnit,
and a shell guard. We will not introduce multi-module structure unless the project grows enough to justify it.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Four Gradle modules with `api`/`implementation` dependencies | Real compiler enforcement, but build complexity and ceremony outweigh the benefit now |
| Two modules (core vs. app) | A middle ground, but still adds build overhead for one bounded context |

## Consequences

**Positive**

- Simple build, one test task, fast iteration.
- No module publishing or dependency-graph maintenance.
- Refactoring package names is cheap.

**Negative / costs**

- The compiler does not stop an accidental `domain → Spring` import.
- Boundary enforcement relies on ArchUnit, the grep guard, and review.
- A future extraction into modules requires moving packages and adjusting the build.

**Neutral / follow-up**

- Keep package names aligned with the documented layer map.
- Revisit if more bounded contexts (boards, users, notifications) appear.

## Compliance

- `scripts/verify-architecture.sh` in the phase gate.
- ArchUnit layered-architecture rule.
- Any new top-level package requires an ADR update.
