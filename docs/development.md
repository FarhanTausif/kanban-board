# Development Guide

## Prerequisites

| Tool | Version | Notes |
| --- | --- | --- |
| JDK | 25 LTS | Corretto 25 is installed; Gradle toolchain targets 25 |
| Gradle | 9.9.2 | Use `./gradlew`; no local install needed |
| PostgreSQL | 18.x | Local server on `localhost:5432` |
| Docker | optional | Only for `./gradlew integrationTest`; not installed here |

## Environment variables

| Variable | Required | Default | Purpose |
| --- | --- | --- | --- |
| `KANBAN_DB_USERNAME` | no | `kanban_user` | Application DB user |
| `KANBAN_DB_PASSWORD` | **yes** | — | Application DB password; no default in YAML |
| `KANBAN_DB_NAME` | no | `kanban_db` | Main database |
| `KANBAN_TEST_DB_NAME` | no | `kanban_test` | Test database |
| `KANBAN_LOCAL_USER_ID` | no | `00000000-0000-0000-0000-000000000001` | Owner id used by the MVP until Spring Security (ADR-0016) |
| `KANBAN_LOCAL_USER_USERNAME` | no | `local-user` | Username of the seeded local user |
| `KANBAN_LOCAL_USER_ENABLED` | no | `true` | Set `false` to stop seeding the local user; tests always disable it |
| `PGSUPERUSER` / `PGPASSWORD` | only for `dev-db.sh` | — | Admin credentials used to create role/databases (`PGSUPERPASSWORD` also accepted) |

```bash
export KANBAN_DB_USERNAME=kanban_user
export KANBAN_DB_PASSWORD='change-me-locally'
```

Never commit `.env` or real credentials. `.env` is ignored by git.

## Database

The current machine already has `kanban_db`, `kanban_test`, the `kanban_user` role, and a Flyway history table
with `V1`, `V2`, and `V3` applied. To make the setup reproducible on a new machine:

```bash
./scripts/dev-db.sh
```

The script is idempotent and uses a superuser connection. On a stock Ubuntu install, either:

```bash
PGSUPERUSER=postgres PGPASSWORD='<postgres-password>' ./scripts/dev-db.sh
```

or run the equivalent SQL manually:

```bash
sudo -u postgres psql -c "CREATE ROLE kanban_user LOGIN PASSWORD '...';"
sudo -u postgres createdb -O kanban_user kanban_db
sudo -u postgres createdb -O kanban_user kanban_test
```

Flyway applies migrations on startup and in tests. Do not use `ddl-auto: update`.

## Run

```bash
./gradlew bootRun
```

- UI: <http://localhost:8080/projects> (404 until phase 3 adds the page controllers).
- Project board: `http://localhost:8080/projects/{projectId}/board` (phase 3).
- API base: <http://localhost:8080/api/v1/projects>.
- Board JSON: `http://localhost:8080/api/v1/projects/{projectId}/board`.
- Config: `src/main/resources/application.yaml`.
- Hikari connects to `kanban_db`; Flyway applies `V1` (`projects` + `tasks`), `V2` (`users`), and `V3`
  (`projects.owner_id`) on startup.
- `LocalUserBootstrap` seeds the configured local user (`kanban.local-user.id`) before the first project is
  created, so `projects.owner_id` is always satisfied. The bootstrap is idempotent and disabled in the test
  profile; there is no seed migration. See ADR-0016.
- Architecture: `docs/architecture/README.md`; schema diagram: `docs/architecture/ERD.md`.

## Manual smoke test

The JSON API works now; the page walkthrough applies once phase 3 lands. With the app running:

### Pages

1. Open `/projects`, create a project with a name and optional description.
2. Open its board; create tasks with different priorities.
3. Move a task through all four states and confirm it appends to the target column.
4. Submit an empty task title; confirm the form re-renders with the field error and the values preserved.
5. Open a second project and confirm its board is independent.
6. Edit and delete a task.
7. Delete the first project; confirm the task count in the dialog and that `/projects` no longer lists it.
8. Open a task URL with the wrong project id; expect the 404 page.

### API

```bash
BASE=http://localhost:8080/api/v1

# 1. Empty project list -> 200 []
curl -i "$BASE/projects"

# 2. Create a project -> 201 + Location
curl -i -X POST "$BASE/projects" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Demo","description":"First board"}'

PROJECT_ID=<id from the response>

# 3. Create tasks with different priorities -> 201 + Location
curl -i -X POST "$BASE/projects/$PROJECT_ID/tasks" \
  -H 'Content-Type: application/json' \
  -d '{"title":"Write the API","priority":"HIGH"}'

TASK_ID=<id from the response>

# 4. Read the board and the task list -> 200
curl -s "$BASE/projects/$PROJECT_ID/board"
curl -s "$BASE/projects/$PROJECT_ID/tasks"

# 5. Move the task -> 200 with the updated task
curl -i -X PUT "$BASE/projects/$PROJECT_ID/tasks/$TASK_ID/state" \
  -H 'Content-Type: application/json' \
  -d '{"state":"IN_PROGRESS"}'

# 6. Update title/description/priority -> 200
curl -i -X PUT "$BASE/projects/$PROJECT_ID/tasks/$TASK_ID" \
  -H 'Content-Type: application/json' \
  -d '{"title":"Write the REST API","description":"Done","priority":"URGENT"}'

# 7. Second project: its board and task list are independent
curl -i -X POST "$BASE/projects" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Second"}'

# 8. Cross-project task id -> 404
curl -i "$BASE/projects/<other-project-id>/tasks/$TASK_ID"

# 9. Invalid body -> 400 application/problem+json
curl -i -X POST "$BASE/projects" \
  -H 'Content-Type: application/json' \
  -d '{"name":"   "}'

# 10. Delete the task, then the project -> 204, then GET -> 404
curl -i -X DELETE "$BASE/projects/$PROJECT_ID/tasks/$TASK_ID"
curl -i -X DELETE "$BASE/projects/$PROJECT_ID"
curl -i "$BASE/projects/$PROJECT_ID"
```

## Test

```bash
./gradlew test              # unit + local integration tests (no Docker)
./gradlew check             # test + static checks
./scripts/verify-architecture.sh
./gradlew integrationTest   # Testcontainers; requires Docker
```

Test levels and conventions: `.opencode/skills/testing/SKILL.md`.
Persistence tests use `kanban_test` through `src/test/resources/application-test.yaml`.

## Build

```bash
./gradlew clean build
```

Output: `build/libs/kanban-board-0.0.1-SNAPSHOT.jar`.

## Layout

```
src/main/java/com/example/kanban
├── KanbanBoardApplication
├── config                       # Clock + CurrentUserProvider wiring, local user bootstrap
├── controller                   # @Controller pages + @RestController /api/v1 + advices
├── dto                          # request/response records and page forms
├── exception                    # ProjectNotFoundException, TaskNotFoundException
├── model                        # Project, Task, Priority, WorkflowState
├── repository                   # Spring Data repositories + JPQL
└── service                      # ProjectService, TaskService
src/main/resources
├── application.yaml
├── db/migration                 # Flyway (V1: projects + tasks, V2: users, V3: ownership)
├── static                       # css, js, vendored Bootstrap
└── templates                    # projects.html, board.html, fragments, error
src/test/java/com/example/kanban
src/test/resources              # application-test.yaml (kanban_test)
```

Each layer package keeps a `package-info.java`. Production code uses constructor injection only; do not add
`@Autowired` in `src/main` (ADR-0013).

## Troubleshooting

| Symptom | Likely cause | Fix |
| --- | --- | --- |
| `password authentication failed for user "kanban_user"` | Env vars not exported or role password differs | `export KANBAN_DB_PASSWORD=...`, re-run `dev-db.sh` |
| `Connection refused` on 5432 | PostgreSQL not running | `pg_isready`; start the service |
| `password authentication failed for user "postgres"` in `dev-db.sh` | The superuser uses peer auth, not a password | `sudo -u postgres psql -c "CREATE DATABASE kanban_test OWNER kanban_user;"` |
| Tests fail connecting to `kanban_test` | Test database missing | `sudo -u postgres createdb -O kanban_user kanban_test` |
| `Schema-validation: missing table "tasks"` | Entity added before V1, or the migration never ran | Check `flyway_schema_history`; do not add entities before the migration |
| Flyway checksum mismatch | An applied migration was edited | Revert it; add `V4__...` instead |
| Flyway history exists but schema is wrong (local only) | Manual changes | Drop and recreate `kanban_db` locally, then restart |
| `users` table exists but nothing can log in | Expected: V2 is security groundwork only | Do not add Spring Security without a superseding ADR (ADR-0014) |
| Project insert fails with `owner_id` null or FK violation | The local user is missing and the bootstrap is disabled | Enable `kanban.local-user.enabled` or insert the configured user; `owner_id` references `users(id)` (ADR-0015, ADR-0016) |
| Local user is not created on startup | `kanban.local-user.enabled: false` or the username is taken by another id | Check the property and `users` rows; the bootstrap uses `ON CONFLICT DO NOTHING` |
| Project delete fails with an FK violation | Tasks were not deleted first, or deletion is outside the service transaction | Use `ProjectService.deleteProject`; never delete projects directly in SQL |
| Tasks leak into another project | Unscoped task query or missing `projectId` predicate | Scope by `projectId` in the repository method and JPQL |
| `415 Unsupported Media Type` | Missing or wrong `Content-Type` | Send `Content-Type: application/json` |
| `400` on `state` or `priority` | Value is not an enum name | Use `BACKLOG/IN_PROGRESS/REVIEW/DONE` or `LOW/MEDIUM/HIGH/URGENT` |
| Response is HTML or a redirect on `/api/v1` | A page controller is mapped under `/api/v1`, or a view name is returned | Keep `@RestController` classes on `/api/v1`; no `ModelAndView` |
| API errors are not `application/problem+json` | Exception escaped the scoped REST advice | Scope `@RestControllerAdvice` with `assignableTypes` and map every application exception |
| Browser shows a JSON error for a page | `@RestControllerAdvice` is unscoped and captured a page controller | Scope it with `assignableTypes`; render `error/400`/`error/404` from the page advice |
| `@Autowired` appears in a service | Field/setter injection habit | Use constructor injection with `final` fields; the architecture guard fails otherwise |
| `TemplateInputException` / template not found | View name and file disagree, or `templates/` is missing | View name is the path under `templates/` without `.html` |
| Page changes not visible after restart | Thymeleaf cache on | Keep `spring.thymeleaf.cache: false` in dev |
| `405` on a page form submit | Form method/action does not match the route | Page mutations are `POST`; check the `th:action` and `method` |
| `th:field` binding error on a record form | Form record is not the `th:object` model attribute | Add the form with `@ModelAttribute` and keep `th:object="${...}"` aligned |
| Cross-project task URL returns 404 | Expected scoping behavior | Do not "fix"; the task is invisible outside its project |
| `integrationTest` cannot find Docker | Docker/Podman absent | Keep using the local profile; run integration tests in CI |
| IntelliJ uses wrong JDK | IDE JDK not set | Set project SDK/toolchain to 25 |

## IDE

- Import as a Gradle project; let IntelliJ use the Gradle wrapper.
- Set the project SDK to Java 25 and the Gradle JVM to 25.
- Enable annotation processing is **not** needed (no Lombok, no MapStruct).
- Run configuration: Spring Boot → `KanbanBoardApplication`.

## Rules

The binding rules are in `AGENTS.md`; the architecture detail is in `docs/architecture/README.md`. When in
doubt, load the relevant skill or ask the `architect` subagent before writing code.
