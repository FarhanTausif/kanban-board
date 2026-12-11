# Kanban Board

A multi-project Kanban board built as a layered Spring Boot application. Every project owns exactly one
board with four workflow columns — **Backlog**, **In Progress**, **Review**, **Done** — and tasks move
between them through an explicit state change.

- **JSON REST API** at `/api/v1` (projects, tasks, and the board projection) with RFC 9457 errors.
- **Server-rendered UI** with Thymeleaf — phase 3, shipping next: page controllers, templates, and
  Bootstrap 5.3.9 vendored with no CDN.
- PostgreSQL schema managed by Flyway; Hibernate only validates it.
- Single-user MVP: project ownership is recorded per user, authentication is a later phase.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Java 25 (Gradle toolchain) |
| Framework | Spring Boot 4.0.10 (Spring MVC, Thymeleaf, Validation, Data JPA) |
| Build | Gradle 9.9.2 via the wrapper; no local Gradle needed |
| Database | PostgreSQL 18, Flyway migrations, Hibernate `ddl-auto: validate` |
| Testing | JUnit 5, Mockito, MockMvc, Testcontainers (optional) |
| UI assets | Bootstrap 5.3.9 vendored under `src/main/resources/static/` — no CDN (Web UI phase) |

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
| `KANBAN_LOCAL_USER_ID` | no | `00000000-0000-0000-0000-000000000001` | Owner id used until Spring Security lands |
| `KANBAN_LOCAL_USER_USERNAME` | no | `local-user` | Username of the seeded local user |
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

Flyway applies `V1` (projects + tasks), `V2` (users), and `V3` (project ownership) on startup, and
`LocalUserBootstrap` seeds the configured owner before the first project is created.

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

Base path `/api/v1`. Enums are serialized by name (`IN_PROGRESS`, `URGENT`), timestamps are ISO-8601 UTC
instants. Create returns `201` with `Location` and `{ "id": … }`, delete returns `204`, reads and updates
return `200`. Errors use `application/problem+json`.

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

Example:

```bash
BASE=http://localhost:8080/api/v1

PROJECT_ID=$(curl -s -X POST "$BASE/projects" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Demo","description":"First board"}' | sed -E 's/.*"id":"([^"]+)".*/\1/')

curl -s -X POST "$BASE/projects/$PROJECT_ID/tasks" \
  -H 'Content-Type: application/json' \
  -d '{"title":"Write the API","priority":"HIGH"}'

curl -s "$BASE/projects/$PROJECT_ID/board"
```

## Project layout

```
src/main/java/com/example/kanban
├── config          # Clock and CurrentUserProvider wiring, local user bootstrap
├── controller      # @RestController (/api/v1), page controllers, error advices
├── dto             # request/response records and page forms
├── exception       # ProjectNotFoundException, TaskNotFoundException
├── model           # Project, Task, Priority, WorkflowState
├── repository      # Spring Data repositories and JPQL
└── service         # ProjectService, TaskService, CurrentUserProvider

src/main/resources
├── application.yaml
├── db/migration    # Flyway: V1 projects + tasks, V2 users, V3 ownership
├── static          # css, js, vendored Bootstrap
└── templates       # Thymeleaf pages, fragments, error views
```

The `templates` and `static` trees arrive with the Web UI phase; the JSON API does not need them.

Dependencies point inward: `controller → service → repository → model`. Controllers never touch
repositories or entities, and services never import Spring MVC or Jackson.

## Database notes

- Schema changes are Flyway migrations only; never edit an applied migration, add the next one.
- `state`, `priority`, and `role` are stored as enum names, not ordinals.
- Tasks belong to exactly one project and are always queried project-scoped; a task id from another
  project is reported as `404`.
- Deleting a project removes its tasks first in one transaction; the foreign keys are `ON DELETE RESTRICT`.
- Positions are per `(project, state)` and append to the end; priority never affects ordering.

## Troubleshooting

| Symptom | Fix |
| --- | --- |
| `password authentication failed for user "kanban_user"` | Export `KANBAN_DB_PASSWORD`; re-run `./scripts/dev-db.sh` |
| `Connection refused` on 5432 | Start PostgreSQL (`pg_isready`) |
| Tests fail connecting to `kanban_test` | Create it: `createdb -O kanban_user kanban_test` |
| Flyway checksum mismatch | An applied migration was edited; revert it and add a new `V…` file |
| `415 Unsupported Media Type` | Send `Content-Type: application/json` |
| `400` on `state` or `priority` | Use `BACKLOG/IN_PROGRESS/REVIEW/DONE` or `LOW/MEDIUM/HIGH/URGENT` |
| Project insert fails on `owner_id` | The local user is missing; enable `kanban.local-user.enabled` |

## Documentation

- `PLAN.md` — scope, roadmap, decisions, definition of done.
- `docs/architecture/README.md` — layers, dependency rules, request flows.
- `docs/architecture/ERD.md` — schema diagram.
- `docs/architecture/ADR-*.md` — architecture decisions.
- `docs/development.md` — development guide and smoke tests.
- `AGENTS.md` — binding project rules.
