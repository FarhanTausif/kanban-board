# Definition of Done — MVP

A phase is done when its gate passes; the MVP is done when every item below is true. Nothing here is
optional, deferred, or "will do later".

## Projects

- [ ] Application starts on Java 25 and connects to PostgreSQL.
      Verify: `./gradlew bootRun`, startup logs show Hikari + Flyway.
- [ ] Flyway creates `users`, `projects` (with `owner_id`), and `tasks`, and `ddl-auto: validate` passes with
      both entities.
      Verify: `./gradlew test`; `flyway_schema_history` has V1, V2, and V3.
- [ ] `GET /projects` renders every project with name, description, task count, and last update.
      Verify: MockMvc page test with two projects + manual walkthrough.
- [ ] `GET /api/v1/projects` returns the same list as JSON.
      Verify: MockMvc JSON test with two projects + manual curl.
- [ ] Projects can be created, read, updated, and deleted on both surfaces.
      Verify: page + API route tests; validation errors return a re-rendered form or `400 ProblemDetail`.
- [ ] `POST /api/v1/projects` returns `201 Created`, a `Location` header, and `{ "id": ... }`.
      Verify: MockMvc `header().exists("Location")`, `status().isCreated()`, and `jsonPath("$.id")`.
- [ ] `POST /projects` redirects back to `/projects` and the new card is visible.
      Verify: MockMvc `status().is3xxRedirection()` and `redirectedUrl("/projects")`.
- [ ] `PUT /api/v1/projects/{id}` returns `200` with the updated project.
      Verify: MockMvc JSON assertions on the response body.
- [ ] `POST /projects/{id}` updates the project and redirects.
      Verify: MockMvc redirect assertion + manual walkthrough.
- [ ] Deleting a project removes its tasks and the project in one transaction on both surfaces.
      Verify: service test for call order; persistence test for the cascade; FK still blocks raw deletes.
- [ ] `DELETE /api/v1/projects/{id}` returns `204`; a follow-up `GET` returns `404`.
      Verify: MockMvc status assertions.
- [ ] Every project opens its own board through `GET /projects/{id}/board` and `GET /api/v1/projects/{id}/board`.
      Verify: page + JSON board tests with tasks in each state.
- [ ] Two projects can hold tasks with the same state and position without interfering.
      Verify: persistence test with identical `(state, position)` in both projects.
- [ ] Cross-project task access returns `404` and never mutates the other project's task.
      Verify: page + API + service tests for update/move/delete/get.

## Tasks

- [ ] Tasks can be created, read, listed, updated, deleted, and moved between all four states.
      Verify: service tests + page and API route tests + manual walkthrough.
- [ ] `POST /api/v1/projects/{p}/tasks` returns `201 Created`, a task `Location`, and `{ "id": ... }`.
      Verify: MockMvc status, header, and `jsonPath("$.id")` assertions.
- [ ] `POST /projects/{p}/tasks` creates the task and redirects to the board.
      Verify: MockMvc redirect assertion + manual walkthrough.
- [ ] New tasks start in `BACKLOG` and append to the end of the column.
      Verify: `TaskService.createTask` test and `nextPosition` test.
- [ ] Moving a task appends to the destination column; moving to the same state is a no-op.
      Verify: `TaskService.moveTask` tests; `updatedAt` unchanged on no-op.
- [ ] Moving uses `PUT /api/v1/projects/{p}/tasks/{t}/state` (JSON) and `POST .../state` (page form).
      Verify: MockMvc tests for `200`/redirect and `400` on an unknown state.
- [ ] Tasks have a priority that is required, defaulted to `MEDIUM`, editable, and visible.
      Verify: model test, constraint test, create/update JSON and page tests, badge markup.
- [ ] Positions are per `(project, state)` and never negative.
      Verify: `nextPosition` tests; check-constraint rejection.
- [ ] Board columns come from enum order and cards from position order.
      Verify: page + board JSON tests with mixed states/positions.

## Web UI

- [ ] Page controllers are `@Controller`; they return view names and redirects, never JSON.
      Verify: review; page controllers in `controller` have no `@RestController` and no `@ResponseBody`.
- [ ] All ten page routes in `PLAN.md` exist with the documented methods.
      Verify: MockMvc view-name and redirect tests per route.
- [ ] `projects.html` shows cards or an explicit empty state; `board.html` shows four labelled columns with
      per-column empty states.
      Verify: rendering tests with zero and several projects/tasks.
- [ ] Form validation failures re-render the page with field messages and the entered values preserved.
      Verify: MockMvc invalid-submit tests asserting the view name and `model().attributeHasFieldErrors(...)`.
- [ ] Missing project or task renders `error/404` with status `404`; malformed input renders `error/400`.
      Verify: MockMvc status + view-name tests.
- [ ] User content is escaped: `th:text` only, no `th:utext`.
      Verify: grep + a rendering test with `<script>` in a title.
- [ ] Static assets are served locally; no CDN links.
      Verify: grep for `http://`/`https://` in `templates/` and `static/`.
- [ ] Project deletion is a POST with confirmation, and the dialog states the task count.
      Verify: template review; no delete link uses `GET`.
- [ ] Priority badges use text as well as colour, and the four states are legible.
      Verify: manual walkthrough; markup review.

## REST contract

- [ ] Every API controller is a `@RestController` under `/api/v1`; no view names or templates.
      Verify: review + grep for `ModelAndView`, `.html`, `redirect:` in REST controller methods.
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
- [ ] The REST advice never handles page controllers; a browser never receives `ProblemDetail`.
      Verify: `@RestControllerAdvice(assignableTypes = ...)` + a page 404 rendering test.
- [ ] Project creation resolves its owner from `CurrentUserProvider`, never from the request body, and a
      fresh database gets the configured local user before the first project is created.
      Verify: service test with a mocked provider; startup log or `users` row; request DTOs have no owner field.
- [ ] No pagination, CORS, or authentication in the MVP; `users` and `projects.owner_id` are
      schema groundwork, and owner-scoped queries are deferred.
      Verify: review; these are documented as out of scope.

## Architecture

- [ ] Model and service tests run without a Spring context.
      Verify: those test classes import no Spring test annotations; plain JUnit/Mockito.
- [ ] No forbidden framework dependency leaks into `model`, `repository`, `service`, `dto`, or `exception`.
      Verify: `./scripts/verify-architecture.sh`.
- [ ] Every task repository method and route is project-scoped; no unscoped lookup exists.
      Verify: review + arch guard + service tests.
- [ ] Persistence, web, and REST integration tests pass.
      Verify: `./gradlew test`; `./gradlew integrationTest` where Docker exists.
- [ ] Both controller styles call services only; no repository/JPA access in either.
      Verify: review + arch guard.
- [ ] Page and REST controllers live in `controller`, do not import each other, and each advice is scoped
      with `assignableTypes`.
      Verify: `./scripts/verify-architecture.sh` + review.
- [ ] All database access goes through `ProjectRepository` / `TaskRepository`.
      Verify: grep for Spring Data usage outside `repository`.
- [ ] Services map entities to DTOs; controllers never see entities; `model` imports neither Thymeleaf nor
      Jackson.
      Verify: arch guard + review.
- [ ] The `users` table exists via V2 and `projects.owner_id` via V3; every project has one owner and tasks
      have no owner column. No Spring Security dependency or login flow exists yet.
      Verify: `flyway_schema_history` has V2 and V3; review `build.gradle` and the migrations.
- [ ] No `@Autowired` in `src/main`; constructor injection only.
      Verify: `./scripts/verify-architecture.sh` + review.

## Quality and documentation

- [ ] `./gradlew check` is green.
- [ ] `./scripts/verify-architecture.sh` is green.
- [ ] Each accepted decision has an ADR; no undocumented deviation from `PLAN.md`.
- [ ] `docs/architecture/README.md` matches the actual package map and both route sets.
- [ ] `docs/architecture/ERD.md` matches the V1 + V2 + V3 schema and the `model` package.
- [ ] `docs/api/openapi.yaml` matches the implemented `/api/v1` routes and schemas (Phase 5).
- [ ] `docs/development.md` reproduces a working environment from scratch, including the page walkthrough and
      curl examples.
- [ ] `PLAN.md` status reflects reality.
- [ ] No secrets, `.env`, or local credentials are committed.

## Known constraints (documented, not defects)

| Constraint | Record |
| --- | --- |
| Integration tests use local `kanban_test` by default | ADR-0006 |
| JPA entities are the model; no separate domain model | ADR-0012 |
| Optimistic locking deferred | ADR-0012 consequences |
| Constructor injection only; no `@Autowired` in `src/main` | ADR-0013 |
| One implicit board per project, no board table | ADR-0007 |
| Priority does not order or filter | ADR-0008 |
| No archive/undo for project deletion | ADR-0009 |
| Two delivery surfaces; only `/api/v1` is a REST contract | ADR-0011 |
| Page mutations use POST-redirect-GET; no CSRF because there is no Spring Security | ADR-0011 |
| `users` table is Spring Security groundwork; no login or user CRUD yet | ADR-0014 |
| Projects belong to exactly one user; tasks inherit ownership | ADR-0015 |
| One configured local user supplies the owner until Spring Security | ADR-0016 |
| JSON API is versioned in the URL (`/api/v1`); no pagination or CORS yet | ADR-0018, ADR-0011 |

## Verification commands

```bash
./gradlew check
./scripts/verify-architecture.sh
./gradlew integrationTest   # Docker only
./gradlew bootRun           # smoke: pages walkthrough + curl /api/v1/projects -> create -> board -> move
```
