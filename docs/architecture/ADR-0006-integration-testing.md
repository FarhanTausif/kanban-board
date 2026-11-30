# ADR-0006: Integration testing without Docker

- **Status:** accepted
- **Date:** 2026-11-30
- **Deciders:** project author

## Context

The plan specifies Testcontainers with PostgreSQL for persistence integration tests. The development machine
has PostgreSQL 18.6 running locally but no Docker or Podman installed, so `@Testcontainers` tests cannot start.
The build already includes Testcontainers 2.x artifacts for future/CI use.

## Decision

We will make persistence tests run against a dedicated local database `kanban_test` by default, using the
`test` profile. Testcontainers-backed tests will remain in the repository, tagged `testcontainers`, excluded
from `./gradlew test`, and runnable through `./gradlew integrationTest` when Docker is available (CI or another
machine).

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Require Docker for all persistence tests | Blocks local development on this machine today |
| H2 in PostgreSQL compatibility mode | Different SQL/dialect behavior; would not validate the real schema |
| Embedded PostgreSQL library | Extra dependency and lifecycle complexity; local server already exists |
| Drop Testcontainers entirely | Loses the CI/clean-slate path the plan asks for |

## Consequences

**Positive**

- `./gradlew test` works on this machine without host changes.
- Tests still run against real PostgreSQL 18.
- Testcontainers remains available for CI and clean-slate verification.

**Negative / costs**

- Local persistence tests share state in `kanban_test`; tests must clean up after themselves.
- Two execution paths can drift if only one is exercised.
- CI must run `integrationTest` explicitly; it is not part of `check` yet.
- Developers must create `kanban_test` (`scripts/dev-db.sh` does).

**Neutral / follow-up**

- Never point tests at `kanban_db`.
- Do not use `flyway clean` on the local database; use Testcontainers when a pristine schema is required.
- Revisit when Docker is installed; CI should run both suites.

## Compliance

- `@Tag("testcontainers")` on container tests.
- Gradle `test` excludes the tag; `integrationTest` includes it.
- `src/test/resources/application-test.yaml` targets `kanban_test`.
- `scripts/dev-db.sh` creates both databases.
