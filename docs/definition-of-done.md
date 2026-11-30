# Definition of Done — MVP

A phase is done when its own gate passes; the MVP is done when every item below is true. Nothing here is
optional, deferred, or "will do later".

## Functional

- [ ] Application starts on Java 25 and connects to PostgreSQL.
      Verify: `./gradlew bootRun`, check startup logs for Hikari + Flyway.
- [ ] Flyway creates the schema; `ddl-auto: validate` passes with the entity mapped.
      Verify: `./gradlew test`; inspect `flyway_schema_history` has V1.
- [ ] All four workflow states are available and enforced by the DB constraint.
      Verify: enum/constraint consistency test; invalid state insert is rejected.
- [ ] Tasks can be created, edited, and deleted.
      Verify: application tests + MockMvc route tests + manual walkthrough.
- [ ] Tasks can move between all four states, appending to the target column.
      Verify: `MoveTaskService` tests and a persistence round trip.
- [ ] The board displays tasks in the correct columns and order.
      Verify: board rendering test with mixed states/positions + manual walkthrough.
- [ ] Positions are maintained per column and never negative.
      Verify: `nextPosition` tests; constraint rejection test.

## Architecture

- [ ] Domain and application tests run without a Spring context.
      Verify: those test classes import no Spring test annotations and use plain JUnit/Mockito.
- [ ] No framework dependency leaks into `domain` or `application`.
      Verify: `./scripts/verify-architecture.sh` and `ArchitectureTest`.
- [ ] Persistence and web integration tests pass.
      Verify: `./gradlew test`; `./gradlew integrationTest` where Docker exists.
- [ ] Controllers call use cases only; no repository/JPA access in the web adapter.
      Verify: review + arch guard.
- [ ] All database access goes through `TaskRepository`.
      Verify: grep for `SpringDataTaskRepository` outside persistence; review.

## Quality and documentation

- [ ] `./gradlew check` is green.
- [ ] `./scripts/verify-architecture.sh` is green.
- [ ] Each accepted architectural decision has an ADR; no undocumented deviation from the plan.
- [ ] `docs/architecture/README.md` matches the actual package map.
- [ ] `docs/development.md` setup steps reproduce a working environment from scratch.
- [ ] No secrets, `.env`, or local credentials are committed.

## Known deviations to keep documented

| Deviation | Record |
| --- | --- |
| Integration tests use a local `kanban_test` DB by default | ADR-0006 |
| Optimistic locking deferred | ADR-0004 consequences |

## Verification commands

```bash
./gradlew check
./scripts/verify-architecture.sh
./gradlew integrationTest   # Docker only
./gradlew bootRun           # smoke test
```
