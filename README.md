# Kanban Board

A multi-project Kanban board built as a layered Spring Boot application with Spring Security authentication,
account management, and role-based access control. Every project owns exactly one implicit board with its own ordered workflow columns
(seven defaults: **Backlog**, **To Do**, **In Progress**, **Review**, **Verification**, **Blocked**, **Done**)
and tasks that move between columns through an explicit state change.

Tickets carry human-readable keys (`PREFIX-N`), type, priority, optional story points, and user references for
assignee, reporter, and tester.

- **JSON REST API** at `/api/v1` (projects, tasks, boards, project members, and the read-only user directory)
  with RFC 9457 errors, session authentication, and CSRF protection.
- **Server-rendered UI** with Thymeleaf: login/registration, self-service account page, admin account
  management, project pages, a workflow state builder, dynamic boards, ticket metadata modals, and Bootstrap
  5.3.9 vendored with no CDN.
- PostgreSQL schema managed by Flyway (`V1`–`V9`); Hibernate only validates it.
- Role-based access and membership: `ADMIN`, `PROJECT_MANAGER`, and `USER`. A project is accessible to its
  owner, explicit `project_members`, and global `ADMIN`. `ADMIN`/`PROJECT_MANAGER` create, update, and delete
  projects (project managers must own or belong to the project); `USER` accounts modify only tickets they
  reported. Inaccessible ids return `404`; accessible-but-forbidden actions return `403` (ADR-0027).

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Java 25 (Gradle toolchain) |
| Framework | Spring Boot 4.0.10 (Spring MVC, Thymeleaf, Security 7, Validation, Data JPA) |
| Build | Gradle 9.9.2 via the wrapper; no local Gradle needed |
| Database | PostgreSQL 18, Flyway migrations, Hibernate `ddl-auto: validate` |
| Security | Spring Security session form login, BCrypt password hashing, CSRF (`XSRF-TOKEN`), session revocation |
| Testing | JUnit 5, Mockito, MockMvc, Spring Security Test, Testcontainers (optional) |
| UI assets | Bootstrap 5.3.9 vendored under `src/main/resources/static/` — no CDN |

## Requirements

- **JDK 25** (`java -version`; the toolchain pins 25).
- **PostgreSQL 18** reachable on `localhost:5432`.
- **bash** for the helper scripts.
- **Docker** — optional, only for `./gradlew integrationTest` (Testcontainers).

## Configuration

The application reads its database credentials, initial-admin bootstrap values, and session settings from the
environment; there is no default database password.

| Variable | Required | Default | Purpose |
| --- | --- | --- | --- |
| `KANBAN_DB_USERNAME` | no | `kanban_user` | Application database user |
| `KANBAN_DB_PASSWORD` | **yes** | — | Application database password |
| `KANBAN_DB_NAME` | no | `kanban_db` | Name used by `scripts/dev-db.sh` (the app connects to `kanban_db`) |
| `KANBAN_TEST_DB_NAME` | no | `kanban_test` | Test database used by the `test` profile |
| `KANBAN_ADMIN_BOOTSTRAP_ENABLED` | no | `true` | Enable initial-admin provisioning at startup (must be `false` only in tests or intentionally adminless runs) |
| `KANBAN_ADMIN_USERNAME` | **yes** when no `ADMIN` exists | — | Initial admin username; 3–30 chars `[A-Za-z0-9._-]` |
| `KANBAN_ADMIN_EMAIL` | **yes** when no `ADMIN` exists | — | Initial admin email; normalized lower-case, unique |
| `KANBAN_ADMIN_PASSWORD` | **yes** when no `ADMIN` exists | — | Initial admin password; ≥15 chars, ≤72 UTF-8 bytes, common passwords rejected; stored as a BCrypt hash |
| `KANBAN_SESSION_TIMEOUT` | no | `30m` | Session timeout (Spring duration syntax) |
| `KANBAN_SESSION_COOKIE_SECURE` | no | `true` | Mark the session cookie `Secure`; set `false` only for plain HTTP local development |
| `PGSUPERUSER` / `PGPASSWORD` | no | — | Superuser used only by `scripts/dev-db.sh` |

When no `ADMIN` account exists yet, startup provisions the first admin from the `KANBAN_ADMIN_*` values;
missing or invalid values fail startup on purpose (ADR-0025). Once an `ADMIN` exists, the bootstrap is a no-op
and the values are not validated. The test profile disables the bootstrap and seeds BCrypt-hashed fixtures.

Copy `.env.example`, or export the variables in your shell:

```bash
export KANBAN_DB_USERNAME=kanban_user
export KANBAN_DB_PASSWORD='choose-a-local-password'
export KANBAN_ADMIN_USERNAME=root
export KANBAN_ADMIN_EMAIL=root@example.test
export KANBAN_ADMIN_PASSWORD='choose-a-local-admin-password'
export KANBAN_SESSION_COOKIE_SECURE=false  # plain HTTP localhost only; default is true
```

The session cookie is `Secure` by default. Set `KANBAN_SESSION_COOKIE_SECURE=false` only for plain HTTP
localhost development, as in `.env.example`; omit it or keep it `true` behind HTTPS.

Spring Boot does not read `.env` files by itself; load them first (`set -a; . ./.env; set +a`).

## Run the project

The database credentials must be set in the process that launches the app. The examples below export them in
the shell; a fresh IDE run configuration does **not** inherit your shell (`.bashrc`) or exported variables, so
set them there too (see [IDE run button](#ide--ide-run-button-the-play-button) below).

### Quick start (terminal or any tool)

```bash
# 0. PostgreSQL must be reachable
pg_isready

# 1. Create the role and both databases (idempotent)
export KANBAN_DB_USERNAME=kanban_user
export KANBAN_DB_PASSWORD='choose-a-local-password'
export KANBAN_SESSION_COOKIE_SECURE=false  # plain HTTP localhost only
./scripts/dev-db.sh

# 2. Start the application
./gradlew bootRun

# 3. Open the UI, sign in with the configured admin or register a user
#    http://localhost:8080/login
```

`scripts/dev-db.sh` is idempotent, needs a PostgreSQL superuser, and prints the exports to use. If it cannot
connect automatically:

```bash
PGSUPERUSER=postgres PGPASSWORD='<postgres-password>' ./scripts/dev-db.sh
```

or, with peer/sudo auth (e.g. stock Ubuntu):

```bash
sudo -u postgres psql -c "CREATE ROLE kanban_user LOGIN PASSWORD 'choose-a-local-password';"
sudo -u postgres createdb -O kanban_user kanban_db
sudo -u postgres createdb -O kanban_user kanban_test
```

Flyway applies `V1`–`V9` on startup: legacy projects/tasks (`V1`), users (`V2`), project ownership (`V3`),
ticket prefixes/counters/numbers (`V4`), per-project workflow states (`V5`–`V6`), ticket metadata/user
references (`V7`), account emails plus case-insensitive unique indexes on username/email (`V8`), and the
`PROJECT_MANAGER` role plus `project_members` (`V9`).

### IDE run button (the Play button)

Env vars must be present in the process that launches the app, not just in your terminal. Clicking the IDE
Play button starts Gradle with a fresh process environment, so `KANBAN_DB_PASSWORD` may be missing even
though your terminal has it — that produces `password authentication failed for user "kanban_user"`.

Fix, once per IDE:

1. Run → Edit Configurations → select the `bootRun` / Spring Boot configuration.
2. Environment variables → add `KANBAN_DB_USERNAME=kanban_user`, `KANBAN_DB_PASSWORD=<your local password>`, and
   `KANBAN_SESSION_COOKIE_SECURE=false` for plain HTTP localhost (the default is `true`).
3. Apply, then run. Check unauthenticated access with
   `curl -i http://localhost:8080/api/v1/projects` (expect `401` until you sign in at `/login`).
4. Terminal alternative: export the variables in the same shell before running (as in the quick start), e.g.
   `set -a; . <your env file>; set +a`.

If the error persists, the role password may differ: re-run `./scripts/dev-db.sh` with the same
`KANBAN_DB_PASSWORD` (it also updates the role password), or check `pg_isready` for PostgreSQL on 5432.

> Note: `application.yaml` hardcodes `jdbc:postgresql://localhost:5432/kanban_db` and only reads username and
> password from the environment; `KANBAN_DB_HOST`, `KANBAN_DB_PORT`, and the app database name are not
> configurable via env. Only `KANBAN_TEST_DB_NAME` (for tests) comes from env in the test profile.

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
`KANBAN_DB_PASSWORD` and the `kanban_test` database. Testcontainers tests are tagged `testcontainers` and
excluded from `test`; they require Docker.

For agents: follow the quick start above, then verify with `curl -i http://localhost:8080/api/v1/projects`
(expecting `200` and `[]` for a clean DB). Do not hardcode credentials in source/config, do not "fix" an auth
error by editing `application.yaml` defaults, and do not add a `.env` loader or helper script without
discussion — the env vars belong in the process that launches the app.

The built jar is `build/libs/kanban-board-0.0.1-SNAPSHOT.jar`.

## Authentication and accounts

Page routes (Thymeleaf, session-based):

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| `GET` | `/login` | public | Sign-in page (username or email + password) |
| `POST` | `/login` | public | Spring Security form login; redirects to `/projects` on success, `/login?error` on failure |
| `GET` | `/register` | public | Registration form (username, email, password, confirm password) |
| `POST` | `/register` | public | Creates an enabled `USER` account; redirects to `/login?registered` |
| `POST` | `/logout` | authenticated | Invalidates the session, clears cookies, redirects to `/login?logout` (GET is not accepted) |
| `GET` | `/account` | authenticated | Signed-in profile and email/password forms |
| `POST` | `/account/email` | authenticated | Updates own email; duplicate → field error |
| `POST` | `/account/password` | authenticated | Verifies current password, saves new BCrypt hash, revokes all sessions, redirects to `/login?passwordChanged` |
| `GET` | `/admin/users` | `ADMIN` | Lists accounts with status/role controls |
| `POST` | `/admin/users/{id}/status` | `ADMIN` | Enable/disable an account (`enabled`) |
| `POST` | `/admin/users/{id}/role` | `ADMIN` | Change role (`USER`/`PROJECT_MANAGER`/`ADMIN`) |

Guardrails: admins cannot disable/change their own role, cannot disable/demote the last active `ADMIN`, cannot
set another user's password, and accounts are never hard-deleted. Project members are managed on the board's
Members modal (`POST /projects/{projectId}/members` and `POST /projects/{projectId}/members/{userId}/delete`),
available to the owner, `ADMIN`, and accessible `PROJECT_MANAGER` accounts; regular members can view the list. Disabling an account, changing its role, or
changing its password revokes all of its sessions. All page mutations are `POST` forms carrying a hidden
`_csrf` token.

Unauthenticated page requests redirect to `/login`; `/admin/**` without `ROLE_ADMIN` renders `error/403`.
Unauthenticated `/api/**` requests return `401 application/problem+json`; denied or CSRF-invalid `/api/**`
requests return `403 application/problem+json`.

## REST API

Base path `/api/v1`. **Every endpoint requires an authenticated session.** Enums are serialized by name
(`HIGH`, `URGENT`, `TASK`, `SUB_TASK`); workflow states are exposed by their stable `stateId` and current
`stateName`. Timestamps are ISO-8601 UTC instants. Create returns `201` with `Location` and `{ "id": … }`,
delete returns `204`, reads and updates return `200`. Errors use `application/problem+json`; duplicate project
prefixes and in-use state removal return `409 Conflict`. Requests and responses use `application/json`.

Mutating API calls (`POST`/`PUT`/`DELETE`) require the CSRF cookie/header pair: the `XSRF-TOKEN` cookie is
issued on GET requests and must be echoed in the `X-XSRF-TOKEN` header. `GET` requests do not require a CSRF
token. The `GET /api/v1/users` directory is read-only and exposes only `{ id, username }`; account management
is page-only in `v1` (ADR-0024). Members expose `ProjectMemberResponse(id, projectId, userId, username,
createdAt)`; adding a member uses `{ "userId": "<uuid>" }` and returns `201` with `Location`, deleting uses
`DELETE .../members/{userId}` and returns `204` (ADR-0027).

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
| `PUT` | `/api/v1/projects/{projectId}/tasks/{taskId}/position` |
| `DELETE` | `/api/v1/projects/{projectId}/tasks/{taskId}` |
| `GET` | `/api/v1/projects/{projectId}/members` |
| `POST` | `/api/v1/projects/{projectId}/members` |
| `DELETE` | `/api/v1/projects/{projectId}/members/{userId}` |
| `GET` | `/api/v1/users` |

Example with session cookies and CSRF:

```bash
BASE=http://localhost:8080
JAR=/tmp/kanban-cookies.txt

# Sign in (GET /login first issues the XSRF-TOKEN cookie; POST /login uses form fields + _csrf header)
curl -s -c "$JAR" "$BASE/login" >/dev/null
CSRF=$(awk '$6 == "XSRF-TOKEN" { print $7 }' "$JAR")
curl -s -b "$JAR" -c "$JAR" -X POST "$BASE/login" \
  -H "X-XSRF-TOKEN: $CSRF" \
  --data-urlencode 'username=root' \
  --data-urlencode 'password=choose-a-local-admin-password' >/dev/null

# Re-read the possibly rotated token, then call the API with cookie + header on mutations
CSRF=$(awk '$6 == "XSRF-TOKEN" { print $7 }' "$JAR")
PROJECT_ID=$(curl -s -b "$JAR" -c "$JAR" -X POST "$BASE/api/v1/projects" \
  -H 'Content-Type: application/json' \
  -H "X-XSRF-TOKEN: $CSRF" \
  -d '{"projectPrefix":"DEMO","name":"Demo","description":"First board"}' \
  | sed -E 's/.*"id":"([^"]+)".*/\1/')

curl -s -b "$JAR" "$BASE/api/v1/projects/$PROJECT_ID/board"
```

## Project layout

```
src/main/java/com/example/kanban
├── config          # SecurityConfig, CurrentUserProvider wiring, session revocation, admin bootstrap, Clock
├── controller      # @Controller pages/auth/account/admin, @RestController /api/v1, scoped advices
├── dto             # request/response records, account DTOs, and page forms
├── exception       # application exceptions (missing/conflict/invalid/forbidden/duplicate account/member)
├── model           # Project, WorkflowState, Task, User, ProjectMember + Priority, TaskType, UserRole
├── repository      # accessible/project-scoped repositories, account-capable UserRepository
└── service         # ProjectService, TaskService, ProjectMemberService, UserService, AccountService,
                    # ProjectAccessPolicy, CurrentUserProvider, ...

src/main/resources
├── application.yaml
├── db/migration    # Flyway V1–V9
├── static          # css, js, vendored Bootstrap
└── templates       # login/register/account/admin, projects, board, fragments, error views
```

Dependencies point inward: `controller → service → repository → model`. Controllers never touch repositories or
JPA entities (only the `Priority`/`TaskType`/`UserRole` enums for selects), and services never import Spring MVC
or Jackson. `AccountService` uses only Spring Security's `PasswordEncoder` interface; `SecurityContextHolder`
is read only in `config.SecurityCurrentUserProvider`.

## Database notes

- Schema changes are Flyway migrations only; never edit an applied migration, add the next one.
- `priority` and `type` are stored as enum names, not ordinals; per-project workflow state names are row data.
- Tasks belong to exactly one project and one workflow state; task and workflow-state access is first resolved
  through the accessible project (owner, explicit member, or `ADMIN`), so inaccessible or cross-project ids
  report `404`. Accessible-but-forbidden actions return `403`.
- Project membership lives in `project_members` with unique `(project_id, user_id)`; owners and `ADMIN` have
  access without a membership row.
- Deleting a project removes its tasks, then its workflow states, then its project members, then the project in
  one transaction; the foreign keys are `ON DELETE RESTRICT`.
- Task positions are per `(project, state_id)` and append to the end; priority never affects ordering.
- Project prefixes are unique and immutable; ticket numbers are unique per project, allocated under a
  pessimistic project lock, and displayed as `PREFIX-N`.
- Passwords are stored only as BCrypt hashes; `User` has no password-hash accessor and hashes never cross the
  HTTP boundary. Usernames and emails are unique case-insensitively (`V8`).

## Troubleshooting

| Symptom | Fix |
| --- | --- |
| `password authentication failed for user "kanban_user"` | Export `KANBAN_DB_PASSWORD`; re-run `./scripts/dev-db.sh` |
| `Connection refused` on 5432 | Start PostgreSQL (`pg_isready`) |
| Tests fail connecting to `kanban_test` | Create it: `createdb -O kanban_user kanban_test` |
| Startup fails with `Initial admin configuration is required` or invalid admin values | Export `KANBAN_ADMIN_USERNAME`, `KANBAN_ADMIN_EMAIL`, `KANBAN_ADMIN_PASSWORD` (or sign in with an existing admin) |
| Login always fails | Use the configured or registered username or email; passwords are case-sensitive and at least 15 characters (common passwords are rejected). Over plain HTTP localhost, also set `KANBAN_SESSION_COOKIE_SECURE=false` (the default is `true`) |
| `403` on an API mutation | Send the `XSRF-TOKEN` cookie value in the `X-XSRF-TOKEN` header and the session cookie |
| `401` on `/api/v1/**` | Sign in first; API calls use the session cookie (`JSESSIONID`) |
| Flyway checksum mismatch | An applied migration was edited; revert it and add a new `V…` file |
| `415 Unsupported Media Type` | Send `Content-Type: application/json` |
| `400` on `stateId`, `priority`, or `type` | Use a workflow state UUID from the project and enum names like `HIGH`, `URGENT`, `TASK` |
| `409 Conflict` on project create/update | Choose another project prefix or remove tasks from a workflow state before deleting it |
| An admin cannot disable/demote an account | Self-changes and disabling/demoting the last active admin are blocked by design |
| A user does not see another user's project | Expected access isolation; inaccessible ids return `404` — add them as a project member if intended |
| `403` on an accessible project or another user's ticket | `USER` accounts cannot modify/delete projects or act on tickets they did not report; use an `ADMIN`/`PROJECT_MANAGER` or the ticket's reporter |
| IDE Play / run button fails with `password authentication failed for user "kanban_user"` | The launch process lacks the env var (IDE run configs don't inherit `.bashrc`/exported vars) | Set `KANBAN_DB_USERNAME`/`KANBAN_DB_PASSWORD` in the IDE Run Configuration → Environment variables, or run from a terminal where they are exported; re-run `./scripts/dev-db.sh` if the role password differs |
| `./gradlew test` fails with `password authentication failed` | `KANBAN_DB_PASSWORD` not exported and/or `kanban_test` missing | Export the password and create the test DB (`createdb -O kanban_user kanban_test`); Docker is only needed for `./gradlew integrationTest` |

## Documentation

- `PLAN.md` — scope, roadmap, decisions, definition of done.
- `docs/architecture/README.md` — layers, dependency rules, request flows.
- `docs/architecture/ERD.md` — schema diagram.
- `docs/architecture/ADR-*.md` — architecture decisions.
- `docs/development.md` — development guide and smoke tests.
- `docs/definition-of-done.md` — MVP checklist.
- `AGENTS.md` — binding project rules.
