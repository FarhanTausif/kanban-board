# Definition of Done — MVP

A phase is done when its gate passes; the MVP is done when every item below is true. Nothing here is
optional, deferred, or "will do later".

## Projects and API

- [ ] Application starts on Java 25 and connects to PostgreSQL.
      Verify: `./gradlew bootRun`, startup logs show Hikari + Flyway.
- [ ] Flyway creates `projects` and `tasks`, and `ddl-auto: validate` passes with both entities.
      Verify: `./gradlew test`; `flyway_schema_history` has V1.
- [ ] `GET /api/projects` lists every project with name, description, task count, and last update.
      Verify: MockMvc JSON test with two projects + manual curl.
- [ ] Projects can be created, read, updated, and deleted.
      Verify: route tests; validation errors return `400 ProblemDetail`.
- [ ] `POST /api/projects` returns `201 Created`, a `Location` header, and `{ "id": ... }`.
      Verify: MockMvc `header().exists("Location")`, `status().isCreated()`, and `jsonPath("$.id")`.
- [ ] `PUT /api/projects/{id}` returns `200` with the updated project.
      Verify: MockMvc JSON assertions on the response body.
- [ ] Deleting a project removes its tasks and the project in one transaction.
      Verify: application test for call order; persistence test for the cascade; FK still blocks raw deletes.
- [ ] `DELETE /api/projects/{id}` returns `204`; a follow-up `GET` returns `404`.
      Verify: MockMvc status assertions.
- [ ] Every project opens its own board through `GET /api/projects/{id}/board`.
      Verify: board JSON test with tasks in each state.
- [ ] Two projects can hold tasks with the same state and position without interfering.
      Verify: persistence test with identical `(state, position)` in both projects.
- [ ] Cross-project task access returns `404` and never mutates the other project's task.
      Verify: MockMvc + application tests for update/move/delete/get.

## Tasks

- [ ] Tasks can be created, read, listed, updated, deleted, and moved between all four states.
      Verify: application tests + MockMvc route tests + manual curl.
- [ ] `POST /api/projects/{p}/tasks` returns `201 Created`, a task `Location`, and `{ "id": ... }`.
      Verify: MockMvc status, header, and `jsonPath("$.id")` assertions.
- [ ] New tasks start in `BACKLOG` and append to the end of the column.
      Verify: `CreateTaskUseCase` test and `nextPosition` test.
- [ ] Moving a task appends to the destination column; moving to the same state is a no-op.
      Verify: `MoveTaskUseCase` tests; `updatedAt` unchanged on no-op.
- [ ] Moving uses `PUT /api/projects/{p}/tasks/{t}/state` with `{"state": "..."}`.
      Verify: MockMvc test for `200` and for `400` on an unknown state.
- [ ] Tasks have a priority that is required, defaulted to `MEDIUM`, editable, and returned in JSON.
      Verify: domain test, constraint test, create/update JSON tests.
- [ ] Positions are per `(project, state)` and never negative.
      Verify: `nextPosition` tests; check-constraint rejection.
- [ ] Board columns come from enum order and cards from position order.
      Verify: board JSON test with mixed states/positions.

## REST contract

- [ ] Every controller is a `@RestController`; no view names, templates, or redirects exist.
      Verify: review + grep for `ModelAndView`, `.html`, `redirect:`.
- [ ] Responses are `application/json`; errors are `application/problem+json`.
      Verify: MockMvc `content().contentTypeCompatibleWith(...)`.
- [ ] Validation failures return `400` with field errors; malformed JSON returns `400`.
      Verify: MockMvc invalid-body tests.
- [ ] Unknown project/task, and cross-project task access, return `404 ProblemDetail`.
      Verify: MockMvc tests; no stack traces in the body.
- [ ] Unsupported media types return `415`.
      Verify: MockMvc test without `Content-Type: application/json`.
- [ ] Enums are serialized by name; timestamps are ISO-8601 UTC.
      Verify: JSON assertions on `state`, `priority`, `updatedAt`.
- [ ] No pagination, version prefix, CORS, or authentication in the MVP.
      Verify: review; these are documented as out of scope.

## Architecture

- [ ] Domain and application tests run without a Spring context.
      Verify: those test classes import no Spring test annotations; plain JUnit/Mockito.
- [ ] No framework dependency leaks into `domain` or `application`.
      Verify: `./scripts/verify-architecture.sh` and `ArchitectureTest`.
- [ ] Every task port and route is project-scoped; no unscoped lookup exists.
      Verify: review + arch guard + application tests.
- [ ] Persistence and REST integration tests pass.
      Verify: `./gradlew test`; `./gradlew integrationTest` where Docker exists.
- [ ] Controllers call use cases only; no repository/JPA access in the REST adapter.
      Verify: review + arch guard.
- [ ] All database access goes through `ProjectRepository` / `TaskRepository`.
      Verify: grep for Spring Data usage outside `adapter/out/persistence`.
- [ ] DTO mapping lives in `adapter/in/rest`; application and domain never import Jackson.
      Verify: arch guard + review.

## Quality and documentation

- [ ] `./gradlew check` is green.
- [ ] `./scripts/verify-architecture.sh` is green.
- [ ] Each accepted decision has an ADR; no undocumented deviation from `PLAN.md`.
- [ ] `docs/architecture/README.md` matches the actual package map and routes.
- [ ] `docs/api/openapi.yaml` matches the implemented routes and schemas (Phase 6).
- [ ] `docs/development.md` reproduces a working environment from scratch, including curl examples.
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
| JSON REST API only; no server-rendered UI | ADR-0010 |
| No API versioning, pagination, or CORS yet | ADR-0010 consequences |

## Verification commands

```bash
./gradlew check
./scripts/verify-architecture.sh
./gradlew integrationTest   # Docker only
./gradlew bootRun           # smoke: curl /api/projects -> create -> board -> move
```
