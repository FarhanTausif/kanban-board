# Definition of Done — MVP

A phase is done when its gate passes; the MVP is done when every item below is true. Nothing here is
optional, deferred, or "will do later".

## Projects and boards

- [ ] Application starts on Java 25 and connects to PostgreSQL.
      Verify: `./gradlew bootRun`, startup logs show Hikari + Flyway.
- [ ] Flyway creates `projects` and `tasks`, and `ddl-auto: validate` passes with both entities.
      Verify: `./gradlew test`; `flyway_schema_history` has V1.
- [ ] `/projects` lists every project with name, description, task count, and last update.
      Verify: MockMvc rendering test with two projects + manual walkthrough.
- [ ] Projects can be created, edited, and deleted.
      Verify: route tests; validation errors re-render.
- [ ] Deleting a project removes its tasks and the project in one transaction.
      Verify: application test for call order; persistence test for the cascade; FK still blocks raw deletes.
- [ ] Every project opens its own board with the four columns.
      Verify: board rendering test with tasks in each state.
- [ ] Two projects can hold tasks with the same state and position without interfering.
      Verify: persistence test with identical `(state, position)` in both projects.
- [ ] Cross-project task access returns 404 and never mutates the other project's task.
      Verify: MockMvc + application tests for update/move/delete/get.

## Tasks

- [ ] Tasks can be created, edited, deleted, and moved between all four states.
      Verify: application tests + MockMvc route tests + manual walkthrough.
- [ ] New tasks start in `BACKLOG` and append to the end of the column.
      Verify: `CreateTaskService` test and `nextPosition` test.
- [ ] Moving a task appends to the destination column; moving to the same state is a no-op.
      Verify: `MoveTaskService` tests; `updatedAt` unchanged on no-op.
- [ ] Tasks have a priority that is required, defaulted to `MEDIUM`, editable, and visible.
      Verify: domain test, constraint test, board rendering test.
- [ ] Positions are per `(project, state)` and never negative.
      Verify: `nextPosition` tests; check-constraint rejection.
- [ ] Board columns come from enum order and cards from position order.
      Verify: board rendering test with mixed states/positions.

## Architecture

- [ ] Domain and application tests run without a Spring context.
      Verify: those test classes import no Spring test annotations; plain JUnit/Mockito.
- [ ] No framework dependency leaks into `domain` or `application`.
      Verify: `./scripts/verify-architecture.sh` and `ArchitectureTest`.
- [ ] Every task port and route is project-scoped; no unscoped lookup exists.
      Verify: review + arch guard + application tests.
- [ ] Persistence and web integration tests pass.
      Verify: `./gradlew test`; `./gradlew integrationTest` where Docker exists.
- [ ] Controllers call use cases only; no repository/JPA access in the web adapter.
      Verify: review + arch guard.
- [ ] All database access goes through `ProjectRepository` / `TaskRepository`.
      Verify: grep for Spring Data usage outside `adapter/out/persistence`.

## Quality and documentation

- [ ] `./gradlew check` is green.
- [ ] `./scripts/verify-architecture.sh` is green.
- [ ] Each accepted decision has an ADR; no undocumented deviation from `PLAN.md`.
- [ ] `docs/architecture/README.md` matches the actual package map and routes.
- [ ] `docs/development.md` reproduces a working environment from scratch.
- [ ] `PLAN.md` status reflects reality.
- [ ] No secrets, `.env`, or local credentials are committed.

## Known constraints (documented, not defects)

| Constraint | Record |
| --- | --- |
| Integration tests use local `kanban_test` by default | ADR-0006 |
| Optimistic locking deferred | ADR-0004 consequences |
| One implicit board per project, no board table | ADR-0007 |
| Priority does not order or filter | ADR-0008 |
| No archive/undo for project deletion | ADR-0009 |

## Verification commands

```bash
./gradlew check
./scripts/verify-architecture.sh
./gradlew integrationTest   # Docker only
./gradlew bootRun           # smoke: /projects → open board → create task
```
