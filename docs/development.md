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
| `PGSUPERUSER` / `PGPASSWORD` | only for `dev-db.sh` | — | Admin credentials used to create role/databases (`PGSUPERPASSWORD` also accepted) |

```bash
export KANBAN_DB_USERNAME=kanban_user
export KANBAN_DB_PASSWORD='change-me-locally'
```

Never commit `.env` or real credentials. `.env` is ignored by git.

## Database

The current machine already has `kanban_db`, the `kanban_user` role, and a Flyway history table. To make the
setup reproducible (including `kanban_test`):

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

- API base: <http://localhost:8080/api/projects> (returns 404 until the REST adapter exists).
- Project board: `http://localhost:8080/api/projects/{projectId}/board`.
- Config: `src/main/resources/application.yaml`.
- Hikari can connect to `kanban_db`; Flyway currently reports "No migrations found" until Phase 1 adds V1.

## Manual smoke test

After Phase 5/6, with the app running:

```bash
BASE=http://localhost:8080/api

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
Persistence tests use `kanban_test` through `src/test/resources/application-test.yaml` (Phase 1).

## Build

```bash
./gradlew clean build
```

Output: `build/libs/kanban-board-0.0.1-SNAPSHOT.jar`.

## Layout

```
src/main/java/com/example/kanban
src/main/resources
├── application.yaml
└── db/migration                   # Flyway (V1 pending: projects + tasks)
src/test/java/com/example/kanban
src/test/resources                # application-test.yaml (pending)
```

## Troubleshooting

| Symptom | Likely cause | Fix |
| --- | --- | --- |
| `password authentication failed for user "kanban_user"` | Env vars not exported or role password differs | `export KANBAN_DB_PASSWORD=...`, re-run `dev-db.sh` |
| `Connection refused` on 5432 | PostgreSQL not running | `pg_isready`; start the service |
| `No migrations found` | V1 not added yet | Expected until Phase 1 |
| `Schema-validation: missing table "tasks"` | Entity added before V1 | Add/apply the Flyway migration |
| Flyway checksum mismatch | An applied migration was edited | Revert it; add `V2__...` instead |
| Flyway history exists but schema is wrong (local only) | Manual changes | Drop and recreate `kanban_db` locally, then restart |
| Project delete fails with an FK violation | Tasks were not deleted first, or deletion is outside the use case | Use `DeleteProjectUseCase`; never delete projects directly in SQL |
| Tasks leak into another project | Unscoped task query or missing `projectId` predicate | Scope by `projectId` in the port and JPQL |
| `415 Unsupported Media Type` | Missing or wrong `Content-Type` | Send `Content-Type: application/json` |
| `400` on `state` or `priority` | Value is not an enum name | Use `BACKLOG/IN_PROGRESS/REVIEW/DONE` or `LOW/MEDIUM/HIGH/URGENT` |
| Response is HTML or a redirect | Controller returns a view name or is `@Controller` | Use `@RestController` and return DTOs/`ResponseEntity` |
| Errors are not `application/problem+json` | Exception is not mapped by `RestExceptionHandler` | Add a handler; keep one `@RestControllerAdvice` |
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
