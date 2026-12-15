# Kanban Board

A multi-project Kanban board built as a layered Spring Boot application. Every project owns exactly one
implicit board with its own ordered workflow columns (seven defaults: **Backlog**, **To Do**, **In Progress**,
**Review**, **Verification**, **Blocked**, **Done**) and tasks that move between columns through an explicit
state change.

Tickets carry human-readable keys (`PREFIX-N`), type, priority, optional story points, and read-only user
references for assignee, reporter, and tester.

- **JSON REST API** at `/api/v1` (projects, tasks, boards, and the read-only user directory) with RFC 9457
  errors.
- **Server-rendered UI** with Thymeleaf: project pages, a workflow state builder, dynamic boards, ticket
  metadata modals, and Bootstrap 5.3.9 vendored with no CDN.
- PostgreSQL schema managed by Flyway (`V1`–`V7`); Hibernate only validates it.
- Single-user MVP: project ownership is recorded per user and the read-only user directory backs ticket
  references, while authentication is a later phase.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Java 25 (Gradle toolchain) |
| Framework | Spring Boot 4.0.10 (Spring MVC, Thymeleaf, Validation, Data JPA) |
| Build | Gradle 9.9.2 via the wrapper; no local Gradle needed |
| Database | PostgreSQL 18, Flyway migrations, Hibernate `ddl-auto: validate` |
| Testing | JUnit 5, Mockito, MockMvc, Testcontainers (optional) |
| UI assets | Bootstrap 5.3.9 vendored under `src/main/resources/static/` — no CDN |

## Requirements

- **JDK 25** (`java -version`; the toolchain pins 25).
- **PostgreSQL 18** reachable on `localhost:5432`.
- **bash** for the helper scripts.
- **Docker** — optional, only for `./gradlew integrationTest` (Testcontainers).

## Configuration

The application reads its database credentials from the environment; there is no default password.

| Variable | Required | Default | Purpose |
| --- | --- | --- | --- |
| `KANBAN_DB_USERNAME` | no | `kanban_user` | Application database user |
| `KANBAN_DB_PASSWORD` | **yes** | — | Application database password |
| `KANBAN_DB_NAME` | no | `kanban_db` | Name used by `scripts/dev-db.sh` (the app connects to `kanban_db`) |
| `KANBAN_TEST_DB_NAME` | no | `kanban_test` | Test database used by the `test` profile |
| `KANBAN_LOCAL_USER_ID` | no | `00000000-0000-0000-0000-000000000001` | Owner/reporter id used until Spring Security lands |
| `KANBAN_LOCAL_USER_USERNAME` | no | `local-user` | Username of the seeded local user |
| `KANBAN_LOCAL_USER_ENABLED` | no | `true` | Set `false` to skip seeding the local user; tests always disable it |
| `PGSUPERUSER` / `PGPASSWORD` | no | — | Superuser used only by `scripts/dev-db.sh` |

Copy `.env.example`, or export the variables in your shell:

```bash
export KANBAN_DB_USERNAME=kanban_user
export KANBAN_DB_PASSWORD='choose-a-local-password'
```

Spring Boot does not read `.env` files by itself; load them first (`set -a; . ./.env; set +a`).

## Run the project

```bash
# 1. Create the role and both databases (idempotent)
export KANBAN_DB_PASSWORD='choose-a-local-password'
./scripts/dev-db.sh

# 2. Start the application
./gradlew bootRun

# 3. Check it is up
curl -i http://localhost:8080/api/v1/projects
```

`scripts/dev-db.sh` needs a PostgreSQL superuser. If it cannot connect automatically:

```bash
PGSUPERUSER=postgres PGPASSWORD='<postgres-password>' ./scripts/dev-db.sh
```

or run the equivalent SQL yourself:

```sql
CREATE ROLE kanban_user LOGIN PASSWORD 'choose-a-local-password';
CREATE DATABASE kanban_db OWNER kanban_user;
CREATE DATABASE kanban_test OWNER kanban_user;
```

Flyway applies `V1`–`V7` on startup: legacy projects/tasks (`V1`), users (`V2`), project ownership (`V3`),
ticket prefixes/counters/numbers (`V4`), per-project workflow states (`V5`–`V6`), and ticket metadata/user
references (`V7`). `LocalUserBootstrap` seeds the configured local user before the first project is created so
the project owner and ticket reporter FK are satisfied.

## Commands

| Task | Command |
| --- | --- |
| Run the app | `./gradlew bootRun` |
| Unit, slice, and local integration tests | `./gradlew test` |
| Full gate (tests + static checks) | `./gradlew check` |
| Testcontainers tests (requires Docker) | `./gradlew integrationTest` |
| Build the jar | `./gradlew clean build` |
| Create the local role and databases | `./scripts/dev-db.sh` |
| Guard the layered dependency rule | `./scripts/verify-architecture.sh` |

Tests use `kanban_test` through `src/test/resources/application-test.yaml`, so `./gradlew test` also needs
`KANBAN_DB_PASSWORD`. Testcontainers tests are tagged `testcontainers` and excluded from `test`.

The built jar is `build/libs/kanban-board-0.0.1-SNAPSHOT.jar`.

## REST API

Base path `/api/v1`. Enums are serialized by name (`HIGH`, `URGENT`, `TASK`, `SUB_TASK`); workflow states are
exposed by their stable `stateId` and current `stateName`. Timestamps are ISO-8601 UTC instants. Create returns
`201` with `Location` and `{ "id": … }`, delete returns `204`, reads and updates return `200`. Errors use
`application/problem+json`; duplicate project prefixes and in-use state removal return `409 Conflict`.

| Method | Path |
| --- | --- |
| `GET` | `/api/v1/projects` |
| `POST` | `/api/v1/projects` |
| `GET` | `/api/v1/projects/{projectId}` |
| `PUT` | `/api/v1/projects/{projectId}` |
| `DELETE` | `/api/v1/projects/{projectId}` |
| `GET` | `/api/v1/projects/{projectId}/board` |
| `GET` | `/api/v1/projects/{projectId}/tasks` |
| `POST` | `/api/v1/projects/{projectId}/tasks` |
| `GET` | `/api/v1/projects/{projectId}/tasks/{taskId}` |
| `PUT` | `/api/v1/projects/{projectId}/tasks/{taskId}` |
| `PUT` | `/api/v1/projects/{projectId}/tasks/{taskId}/state` |
| `DELETE` | `/api/v1/projects/{projectId}/tasks/{taskId}` |
| `GET` | `/api/v1/users` |

Example:

```bash
BASE=http://localhost:8080/api/v1

PROJECT_ID=$(curl -s -X POST "$BASE/projects" \
  -H 'Content-Type: application/json' \
  -d '{"projectPrefix":"DEMO","name":"Demo","description":"First board"}' \
  | sed -E 's/.*"id":"([^"]+)".*/\1/')

# Move target: use a stateId from the board's columns.
curl -s "$BASE/projects/$PROJECT_ID/board"

curl -s -X POST "$BASE/projects/$PROJECT_ID/tasks" \
  -H 'Content-Type: application/json' \
  -d '{"title":"Write the API","priority":"HIGH","type":"STORY","storyPoints":3}'

curl -s "$BASE/users"
```

## Project layout

```
src/main/java/com/example/kanban
├── config          # Clock and CurrentUserProvider wiring, local user properties/bootstrap
├── controller      # @Controller pages, @RestController /api/v1, scoped error advices
├── dto             # request/response records and page forms
├── exception       # five application exceptions (missing/conflict/invalid input)
├── model           # Project, WorkflowState, Task, User + Priority, TaskType, UserRole
├── repository      # Project/Task/WorkflowState repositories, read-only UserRepository
└── service         # ProjectService, TaskService, UserService, CurrentUserProvider

src/main/resources
├── application.yaml
├── db/migration    # Flyway V1–V7
├── static          # css, js, vendored Bootstrap
└── templates       # Thymeleaf pages, fragments, error views
```

Dependencies point inward: `controller → service → repository → model`. Controllers never touch repositories or
JPA entities (only the `Priority`/`TaskType` enums for selects), and services never import Spring MVC or Jackson.

## Database notes

- Schema changes are Flyway migrations only; never edit an applied migration, add the next one.
- `priority` and `type` are stored as enum names, not ordinals; per-project workflow state names are row data.
- Tasks belong to exactly one project and one workflow state; task and workflow-state lookups are project-scoped,
  so an id from another project is reported as `404`.
- Deleting a project removes its tasks, then its workflow states, then the project in one transaction; the
  foreign keys are `ON DELETE RESTRICT`.
- Task positions are per `(project, state_id)` and append to the end; priority never affects ordering.
- Project prefixes are unique and immutable; ticket numbers are unique per project, allocated under a
  pessimistic project lock, and displayed as `PREFIX-N`.
- `users` is read-only in the MVP: `GET /api/v1/users` exposes only `id` and `username`; no login or user CRUD
  exists yet.

## Troubleshooting

| Symptom | Fix |
| --- | --- |
| `password authentication failed for user "kanban_user"` | Export `KANBAN_DB_PASSWORD`; re-run `./scripts/dev-db.sh` |
| `Connection refused` on 5432 | Start PostgreSQL (`pg_isready`) |
| Tests fail connecting to `kanban_test` | Create it: `createdb -O kanban_user kanban_test` |
| Flyway checksum mismatch | An applied migration was edited; revert it and add a new `V…` file |
| `415 Unsupported Media Type` | Send `Content-Type: application/json` |
| `400` on `stateId`, `priority`, or `type` | Use a workflow state UUID from the project and enum names like `HIGH`, `URGENT`, `TASK` |
| `409 Conflict` on project create/update | Choose another project prefix or remove tasks from a workflow state before deleting it |
| Project insert fails on `owner_id` or task insert on `reporter_id` | The local user is missing; enable `kanban.local-user.enabled` or insert the configured user |

## Documentation

- `PLAN.md` — scope, roadmap, decisions, definition of done.
- `docs/architecture/README.md` — layers, dependency rules, request flows.
- `docs/architecture/ERD.md` — schema diagram.
- `docs/architecture/ADR-*.md` — architecture decisions.
- `docs/development.md` — development guide and smoke tests.
- `docs/definition-of-done.md` — MVP checklist.
- `AGENTS.md` — binding project rules.
