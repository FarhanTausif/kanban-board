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
| `KANBAN_DB_NAME` | no | `kanban_db` | Main database name used by `scripts/dev-db.sh` (the app connects to `kanban_db`) |
| `KANBAN_TEST_DB_NAME` | no | `kanban_test` | Test database |
| `KANBAN_ADMIN_BOOTSTRAP_ENABLED` | no | `true` | Enables initial-admin provisioning at startup |
| `KANBAN_ADMIN_USERNAME` | **yes** when no `ADMIN` exists | — | Initial admin username (3–30 chars `[A-Za-z0-9._-]`) |
| `KANBAN_ADMIN_EMAIL` | **yes** when no `ADMIN` exists | — | Initial admin email (valid address, unique case-insensitively) |
| `KANBAN_ADMIN_PASSWORD` | **yes** when no `ADMIN` exists | — | Initial admin password (≥15 chars, ≤72 UTF-8 bytes, common passwords rejected; BCrypt-hashed) |
| `KANBAN_SESSION_TIMEOUT` | no | `30m` | Session timeout (Spring duration syntax) |
| `KANBAN_SESSION_COOKIE_SECURE` | no | `true` | Mark the session cookie `Secure`; set `false` only for plain HTTP local development |
| `PGSUPERUSER` / `PGPASSWORD` | only for `dev-db.sh` | — | Admin credentials used to create role/databases (`PGSUPERPASSWORD` also accepted) |

```bash
export KANBAN_DB_USERNAME=kanban_user
export KANBAN_DB_PASSWORD='change-me-locally'
export KANBAN_ADMIN_USERNAME=root
export KANBAN_ADMIN_EMAIL=root@example.test
export KANBAN_ADMIN_PASSWORD='change-this-admin-password'
export KANBAN_SESSION_COOKIE_SECURE=false  # plain HTTP localhost only; default is true
```

The session cookie is `Secure` by default. Set `KANBAN_SESSION_COOKIE_SECURE=false` only for plain HTTP
localhost development, as in `.env.example`; omit it or keep it `true` behind HTTPS.

The `change-me-locally` value is only an example placeholder; replace it with a local password you choose (and
the same one you pass to `./scripts/dev-db.sh`). Never commit `.env` or real credentials. `.env` is ignored by git.

## Database

The current machine has `kanban_db`, `kanban_test`, and the `kanban_user` role; Flyway applies the migrations
through `V9` on startup and in tests. The `change-me-locally` line above is only an example; pick any local
password and use the same value when you run `./scripts/dev-db.sh`. To make the setup reproducible on a new
machine:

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

Current schema history (`V1`–`V9`):

| Migration | Purpose |
| --- | --- |
| `V1__create_projects_and_tasks.sql` | Creates legacy `projects` and `tasks` (initial FK/checks and global state column) |
| `V2__create_users.sql` | Creates `users` with unique username, role check, and encoded password groundwork (ADR-0014) |
| `V3__add_project_owner.sql` | Adds required `projects.owner_id` FK to `users` and owner index (ADR-0015) |
| `V4__add_project_prefix_and_ticket_numbers.sql` | Adds unique immutable project prefixes, ticket counters, and per-project ticket numbers (ADR-0020) |
| `V5__add_workflow_states_and_task_state_id.sql` | Creates per-project `workflow_states`, seeds seven defaults, adds `tasks.state_id` FK/index (ADR-0019) |
| `V6__drop_legacy_task_state.sql` | Drops the legacy global `tasks.state` column and its check constraint (ADR-0019) |
| `V7__add_ticket_metadata.sql` | Adds `type`, `story_points`, `assignee_id`, `reporter_id`, `tester_id`, backfills reporter from project owner, adds checks/FKs/indexes (ADR-0021) |
| `V8__add_user_accounts_and_email.sql` | Adds required `users.email` (backfilled with `user-<uuid>@legacy.invalid`), disables legacy `'!'` password rows, and adds case-insensitive unique indexes on username/email (ADR-0024, ADR-0025) |
| `V9__add_project_manager_role_and_project_members.sql` | Widens `users.role` to `USER`/`PROJECT_MANAGER`/`ADMIN` and creates `project_members` with unique `(project_id, user_id)` and user index (ADR-0027) |

## Run

The database credentials must be present in the process that launches the app. A new IDE run configuration
does not inherit your shell (`.bashrc`) or exported variables, so an IDE Play button can fail with
`password authentication failed for user "kanban_user"` even when your terminal works.

### Terminal (quick start)

```bash
pg_isready

export KANBAN_DB_USERNAME=kanban_user
export KANBAN_DB_PASSWORD='choose-a-locally-chosen-password'
export KANBAN_SESSION_COOKIE_SECURE=false  # plain HTTP localhost only
./scripts/dev-db.sh

./gradlew bootRun
```

Then check it is up (unauthenticated `/api/**` requests return `401`; sign in at `/login` or via `curl` below
to see `200` and `[]` on a clean DB).
`scripts/dev-db.sh` is idempotent, needs a superuser, and prints the exports to use. With peer/sudo auth
(e.g. stock Ubuntu) you can run the equivalent SQL as the postgres OS user:

```bash
sudo -u postgres psql -c "CREATE ROLE kanban_user LOGIN PASSWORD 'choose-a-locally-chosen-password';"
sudo -u postgres createdb -O kanban_user kanban_db
sudo -u postgres createdb -O kanban_user kanban_test
```

or with a known superuser password:

```bash
PGSUPERUSER=postgres PGPASSWORD='<postgres-password>' ./scripts/dev-db.sh
```

The script accepts `PGSUPERPASSWORD` as well as `PGPASSWORD`, and falls back to the `postgres` role or `sudo`
when no superuser credentials are supplied. It updates the role password on every run, so re-running it with
the same `KANBAN_DB_PASSWORD` also repairs a mismatched app credential.

### IDE run button (the Play button)

1. Run → Edit Configurations → select the Spring Boot / `bootRun` configuration.
2. Environment variables → add `KANBAN_DB_USERNAME=kanban_user`, `KANBAN_DB_PASSWORD=<your local password>`, and
   `KANBAN_SESSION_COOKIE_SECURE=false` for plain HTTP localhost (the default is `true`).
3. Apply, then run. Open `/login` and sign in, or check `curl -i http://localhost:8080/api/v1/projects` for `401`
   while signed out.
4. If it still fails, confirm the app actually received the value (e.g. temporarily check the datasource log)
   and that the role password matches: re-run `./scripts/dev-db.sh` with the same `KANBAN_DB_PASSWORD`.

`application.yaml` hardcodes `jdbc:postgresql://localhost:5432/kanban_db` and only reads username/password
from the environment; there is no `KANBAN_DB_HOST`/`KANBAN_DB_PORT`/app-name override. `KANBAN_TEST_DB_NAME`
is used only by the `test` profile.

- Public UI: <http://localhost:8080/login> and <http://localhost:8080/register>.
- Authenticated UI: <http://localhost:8080/projects> (Thymeleaf; custom `kb-*` CSS, vendored Bootstrap supplies
  modal behaviour only, no CDN), account page `/account`, admin page `/admin/users` (for `ADMIN` accounts only).
- Project board: `http://localhost:8080/projects/{projectId}/board`.
- API base: <http://localhost:8080/api/v1/projects> (requires a session cookie).
- Board JSON: `http://localhost:8080/api/v1/projects/{projectId}/board`.
- User directory: `http://localhost:8080/api/v1/users` (read-only `id`/`username`).
- Config: `src/main/resources/application.yaml`.
- Hikari connects to `kanban_db`; Flyway applies `V1`–`V9` on startup.
- `InitialAdminBootstrap` provisions the first `ADMIN` from `KANBAN_ADMIN_*` when no `ADMIN` exists. Missing
  or invalid configuration then fails startup; when an `ADMIN` already exists the runner is a no-op. The test
  profile disables it and seeds accounts through fixtures (ADR-0025).
- Architecture: `docs/architecture/README.md`; schema diagram: `docs/architecture/ERD.md`.

Key behavior to know when trying the app:

- Registration (`/register`) creates an enabled `USER` account with a BCrypt-hashed password; sign in with
  username **or** email at `/login`. Passwords are never logged or returned.
- Access is role-based and membership-scoped (ADR-0027). `UserRole` is `USER`, `PROJECT_MANAGER`, or `ADMIN`.
  Only `ADMIN` and `PROJECT_MANAGER` create, update, or delete projects; a `PROJECT_MANAGER` must own or be a
  member of a project to manage it. A project is accessible to its owner, explicit `project_members`, and
  global `ADMIN`; inaccessible project/board/task/member ids return `404`. An accessible project on which the
  caller may not act returns `403`. `ADMIN` and `PROJECT_MANAGER` may modify any ticket in an accessible
  project; a `USER` may modify (update/delete/move/reorder) only tickets they reported (otherwise `403`).
- Assignment targets (`assigneeId`, `testerId`) must be existing active accounts. Regular members can choose
  only accounts that already have project access (owner, explicit members, global `ADMIN`); targeting an
  outsider is a `400` field validation error. `ADMIN` and `PROJECT_MANAGER` accounts may choose any active
  account; assigning or testing with an outsider automatically adds one explicit project membership row unless
  the account already has access. Unassigning (`null`) clears ticket references only and never removes
  membership. The task modal picker is filtered accordingly and shows the auto-membership hint only to
  `ADMIN`/`PROJECT_MANAGER`.
- Project members are managed from the board's **Members** modal (or `/api/v1/projects/{p}/members`): the
  owner, `ADMIN`, and accessible `PROJECT_MANAGER` accounts can add existing active accounts or remove members;
  regular members can view the list but not change it. Member removal remains allowed even when project tickets
  reference the account as reporter, assignee, or tester; those references remain intact and the Members modal
  warns with the referenced-ticket count. Member JSON exposes only `id`, `projectId`, `userId`, `username`, and
  `createdAt`.
- Self-service `/account` updates email and password. Changing the password verifies the current password,
  revokes all sessions for the account, and redirects to `/login?passwordChanged`.
- Admin `/admin/users` can enable/disable accounts and change roles, but cannot disable/change their own
  account, disable/demote the last active admin, set passwords, or hard-delete accounts. Status, role, and
  password changes revoke the target's sessions.
- CSRF protection is on for all mutations. HTML forms carry a hidden `_csrf` token; API clients echo the
  `XSRF-TOKEN` cookie in the `X-XSRF-TOKEN` header. `POST /logout` (not GET) invalidates the session.
- New projects require a unique uppercase-normalizable prefix (2–10 letters/digits starting with a letter) and
  start with the seven default workflow states unless the request supplies an ordered state list. The prefix is
  immutable and appears in every ticket key (`PREFIX-N`).
- Project create/edit modals scroll internally with a fixed header and footer so every workflow state remains
  reachable; validation failures keep the modal open with entered values. Project edit can rename/reorder
  existing states, add states, and remove task-free states. A state that still contains tasks cannot be removed
  (`409` on the API, field error on the page). The prefix stays read-only and immutable.
- The board is viewport-pinned (`100dvh`): its horizontal scrollbar stays at the bottom of the screen while
  columns scroll vertically. **Edit workflow** opens the shared project edit modal in place and posts to
  `/projects/{projectId}/board/edit`, redirecting back to the board (ADR-0023).
- Board columns are ordered by workflow-state `position`; cards are ordered by `position` within each column.
  The board shows **Edit workflow** only to `ADMIN`/`PROJECT_MANAGER`; task cards are read-only with no
  drag/move/reorder/edit/delete controls when the current account may not modify that ticket (a `USER` looking
  at someone else's ticket).
  Moving a task sends the destination `stateId`, appends to that column, and is a no-op on the same state.
  Within a column, drag-and-drop or the Move up/down buttons post the zero-based final `position` to
  `/projects/{projectId}/tasks/{taskId}/position`; the column is normalized to `0..n-1`, an out-of-range
  position is `400`, and a same-index reorder does not change `updatedAt`. Create, move, and reorder lock the
  project row (`PESSIMISTIC_WRITE`) so concurrent position changes serialize per project. Drag-and-drop is a
  progressive enhancement over the forms; select + Move and Move up/down are the accessible fallbacks
  (ADR-0023).
- Task types are `EPIC`, `STORY`, `TASK`, `BUG`, `ENHANCEMENT`, `SUB_TASK` (default `TASK`); priorities are
  `LOW`, `MEDIUM`, `HIGH`, `URGENT` (default `MEDIUM`). Story points are optional and non-negative.
- Assignee and tester are optional active user ids from the read-only user directory; regular members see
  only project-accessible accounts, while `ADMIN`/`PROJECT_MANAGER` see all active accounts and auto-add an
  outside assignee/tester as a member. The reporter is resolved from the signed-in user on creation and cannot
  be changed through request bodies.

## Manual smoke test

With the app running and `KANBAN_ADMIN_*` configured (or an existing `ADMIN` account):

### Authentication and account management

1. Open `/projects` while signed out; confirm you are redirected to `/login`.
2. Open `/register`, create a `USER` account, and confirm the redirect to `/login?registered`; sign in with
   the username, then sign out via the navbar POST button and sign back in using the email address.
3. As the new user, create a project/task; sign in as the admin (or a second user) and confirm the first user's
   project and board URLs return `404`. Confirm `/admin/users` is inaccessible (403) to non-admins.
4. Open `/account`: update the email, then change the password (current password required); confirm all
   sessions are revoked and the redirect to `/login?passwordChanged`; sign back in with the new password.
5. As `ADMIN`, open `/admin/users`: toggle an account's status and role, confirm the target's sessions are
   revoked; confirm you cannot disable yourself, change your own role, or disable/demote the last active admin.
6. Confirm every mutation form includes a hidden `_csrf` token and `POST /logout` (not GET) signs you out.
7. Submit an invalid registration/password change; confirm field errors and preserved values are rendered.

### Pages

1. Open `/projects`, create a project with a unique prefix, name, optional description, and the default or
   customized workflow states (reorder/add/remove rows in the state builder). With a long state list, confirm
   the modal scrolls internally while its header/footer stay fixed.
2. Open its board; create tasks with different types, priorities, optional story points, and optional
   assignee/tester. Confirm the ticket key appears as `PREFIX-1`, `PREFIX-2`, ...
3. Move a task between the project's configured columns with select + Move and confirm it appends to the target
   column. Drag a card to another column and confirm it appends there too.
4. Add several tasks to one column; reorder them with Move up/down and by dragging within the column. Confirm
   the new order survives a refresh. Confirm the board's horizontal scrollbar stays at the bottom of the
   viewport while columns scroll vertically.
5. Submit an empty task title; confirm the form re-renders with the field error and values preserved. Try a
   negative story point value and confirm the field error.
6. Open a second project and confirm its board, workflow columns, and ticket numbering are independent.
7. From the board, open **Edit workflow**: rename/reorder/add a state, confirm the prefix is read-only, attempt
   to remove a state that contains tasks (expect a field error with the modal still open), then remove an empty
   state successfully and confirm the redirect back to the board.
8. Edit and delete a task from the board.
9. Delete the first project; confirm the task count in the dialog and that `/projects` no longer lists it.
10. Open a task URL with the wrong project id; expect the 404 page.

### API

```bash
BASE=http://localhost:8080
JAR=/tmp/kanban-cookies.txt
rm -f "$JAR"

# 0. Unauthenticated API call -> 401 application/problem+json
curl -i "$BASE/api/v1/projects"

# 1. Sign in with the bootstrap admin (GET /login issues XSRF-TOKEN; POST /login uses it)
curl -s -c "$JAR" "$BASE/login" >/dev/null
CSRF=$(awk '$6 == "XSRF-TOKEN" { print $7 }' "$JAR")
curl -s -b "$JAR" -c "$JAR" -X POST "$BASE/login" \
  -H "X-XSRF-TOKEN: $CSRF" \
  --data-urlencode 'username=root' \
  --data-urlencode 'password=change-this-admin-password' >/dev/null
CSRF=$(awk '$6 == "XSRF-TOKEN" { print $7 }' "$JAR")
API="$BASE/api/v1"

# 2. Lists -> 200 (empty on a fresh DB)
curl -s -b "$JAR" "$API/projects"
curl -s -b "$JAR" "$API/users"

# 3. Create a project -> 201 + Location (mutations need X-XSRF-TOKEN)
curl -i -b "$JAR" -X POST "$API/projects" \
  -H "X-XSRF-TOKEN: $CSRF" \
  -H 'Content-Type: application/json' \
  -d '{"projectPrefix":"DEMO","name":"Demo","description":"First board","workflowStates":["Backlog","In Progress","Done"]}'

PROJECT_ID=<id from the response>

# 4. Read the project (workflow state ids) and board -> 200
curl -s -b "$JAR" "$API/projects/$PROJECT_ID"
curl -s -b "$JAR" "$API/projects/$PROJECT_ID/board"

# 4b. Membership: add/remove a member, list members (owner/ADMIN/PROJECT_MANAGER manages)
curl -i -b "$JAR" -X POST "$API/projects/$PROJECT_ID/members" \
  -H "X-XSRF-TOKEN: $CSRF" \
  -H 'Content-Type: application/json' \
  -d "{\"userId\":\"<member-user-id>\"}"
curl -s -b "$JAR" "$API/projects/$PROJECT_ID/members"
curl -i -b "$JAR" -X DELETE "$API/projects/$PROJECT_ID/members/<member-user-id>" \
  -H "X-XSRF-TOKEN: $CSRF"

STATE_ID=<the stateId of the target board column from the board response>

# 5. Create a task -> 201 + Location
curl -i -b "$JAR" -X POST "$API/projects/$PROJECT_ID/tasks" \
  -H "X-XSRF-TOKEN: $CSRF" \
  -H 'Content-Type: application/json' \
  -d '{"title":"Write the API","priority":"HIGH","type":"STORY","storyPoints":3}'

TASK_ID=<id from the response>

# 6. Read the board and the task list -> 200
curl -s -b "$JAR" "$API/projects/$PROJECT_ID/board"
curl -s -b "$JAR" "$API/projects/$PROJECT_ID/tasks"

# 7. Move the task -> 200 with the updated task (append-to-end)
curl -i -b "$JAR" -X PUT "$API/projects/$PROJECT_ID/tasks/$TASK_ID/state" \
  -H "X-XSRF-TOKEN: $CSRF" \
  -H 'Content-Type: application/json' \
  -d "{\"stateId\":\"$STATE_ID\"}"

# 8. Reorder within the current column (zero-based final index) -> 200
curl -i -b "$JAR" -X PUT "$API/projects/$PROJECT_ID/tasks/$TASK_ID/position" \
  -H "X-XSRF-TOKEN: $CSRF" \
  -H 'Content-Type: application/json' \
  -d '{"position":0}'

# 9. Update title/description/priority/type/story points -> 200
curl -i -b "$JAR" -X PUT "$API/projects/$PROJECT_ID/tasks/$TASK_ID" \
  -H "X-XSRF-TOKEN: $CSRF" \
  -H 'Content-Type: application/json' \
  -d '{"title":"Write the REST API","description":"Done","priority":"URGENT","type":"BUG","storyPoints":5}'

# 10. Second project: its board, states, and ticket numbers are independent
curl -i -b "$JAR" -X POST "$API/projects" \
  -H "X-XSRF-TOKEN: $CSRF" \
  -H 'Content-Type: application/json' \
  -d '{"projectPrefix":"SECOND","name":"Second"}'

# 11. Cross-project task id -> 404; another user's project id -> 404
curl -i -b "$JAR" "$API/projects/<other-project-id>/tasks/$TASK_ID"

# 12. Duplicate prefix -> 409; invalid body -> 400 application/problem+json
curl -i -b "$JAR" -X POST "$API/projects" \
  -H "X-XSRF-TOKEN: $CSRF" \
  -H 'Content-Type: application/json' \
  -d '{"projectPrefix":"DEMO","name":"Duplicate"}'
curl -i -b "$JAR" -X POST "$API/projects" \
  -H "X-XSRF-TOKEN: $CSRF" \
  -H 'Content-Type: application/json' \
  -d '{"name":"   "}'

# 13. Delete the task, then the project -> 204, then GET -> 404
curl -i -b "$JAR" -X DELETE "$API/projects/$PROJECT_ID/tasks/$TASK_ID" -H "X-XSRF-TOKEN: $CSRF"
curl -i -b "$JAR" -X DELETE "$API/projects/$PROJECT_ID" -H "X-XSRF-TOKEN: $CSRF"
curl -i -b "$JAR" "$API/projects/$PROJECT_ID"
```

RBAC smoke checks: a `USER` account gets `403` on `POST /api/v1/projects`, on `PUT`/`DELETE` of an
accessible project, and on `PUT`/`DELETE`/`position`/`state` of another user's ticket; an inaccessible
project or member route returns `404`. An `ADMIN` can list and manage any project, board, ticket, and member
list; a `PROJECT_MANAGER` can manage only projects they own or were added to as a member.

The move request (`PUT .../state`) replaces the task's state sub-resource with the target workflow state's
project-scoped `stateId`; moving to the task's current state is a no-op and cross-column moves append to the
destination. The position request (`PUT .../position`) takes the zero-based final index after removing the task
from its current column, normalizes the column to `0..n-1`, rejects indexes outside `0..size-1` with `400`, and
leaves `updatedAt` unchanged for a same-index request (ADR-0023). Create, move, and reorder lock the
accessible project row (`PESSIMISTIC_WRITE`) so concurrent position operations serialize per project.
Request DTOs never accept `ownerId`, `reporterId`, roles, or project `prefix` on update. API mutations without a
valid CSRF token return `403`.

## Test

```bash
./gradlew test              # unit + local integration tests (no Docker; needs KANBAN_DB_PASSWORD and kanban_test)
./gradlew check             # test + static checks
./scripts/verify-architecture.sh
./gradlew integrationTest   # Testcontainers; requires Docker
```

Test levels and conventions: `.opencode/skills/testing/SKILL.md`.
Persistence tests use `kanban_test` through `src/test/resources/application-test.yaml`. Testcontainers tests
are tagged `testcontainers` and excluded from `test`. The test profile disables initial-admin bootstrap; tests
seed BCrypt-hashed accounts through `AccountFixture` and use `TestCsrf.csrf()` in full-context MockMvc tests.

## Build

```bash
./gradlew clean build
```

Output: `build/libs/kanban-board-0.0.1-SNAPSHOT.jar`.

## Layout

```
src/main/java/com/example/kanban
├── KanbanBoardApplication
├── config                       # SecurityConfig, CurrentUserProvider, session revocation, admin bootstrap, Clock
├── controller                   # @Controller pages/auth/account/admin + @RestController /api/v1 + advices + CurrentUserAdvice
├── dto                          # request/response records, account DTOs, and page forms
├── exception                    # application exceptions (missing/conflict/validation/forbidden/duplicate account)
├── model                        # Project, WorkflowState, Task, User; Priority, TaskType, UserRole
├── repository                   # accessible/project-scoped repositories, account-capable UserRepository
└── service                      # ProjectService, TaskService, UserService, AccountService, CurrentUserProvider, ...

src/main/resources
├── application.yaml
├── db/migration                 # Flyway V1–V9
├── static                       # css, js, vendored Bootstrap
└── templates                    # login, register, account, admin-users, projects, board, fragments, error
src/test/java/com/example/kanban
src/test/resources               # application-test.yaml (kanban_test)
```

Each layer package keeps a `package-info.java`. Production code uses constructor injection only; do not add
`@Autowired` in `src/main` (ADR-0013).

## Troubleshooting

| Symptom | Likely cause | Fix |
| --- | --- | --- |
| `password authentication failed for user "kanban_user"` | Env vars not exported **in the process that launches the app**, or the role password differs (IDE run configs do not inherit `.bashrc`/exported shell vars) | Export the vars in the launching shell, or set them in the IDE Run Configuration → Environment variables; re-run `./scripts/dev-db.sh` with the same `KANBAN_DB_PASSWORD` (it updates the role password) |
| IDE Play button fails with `password authentication failed` | Launch process lacks `KANBAN_DB_PASSWORD` | Set it (and `KANBAN_DB_USERNAME`) in the IDE run configuration's Environment variables, or run from a terminal; see the "IDE run button" section above |
| `Connection refused` on 5432 | PostgreSQL not running | `pg_isready`; start the service |
| `password authentication failed for user "postgres"` in `dev-db.sh` | The superuser uses peer auth, not a password | `sudo -u postgres psql -c "CREATE DATABASE kanban_test OWNER kanban_user;"` |
| Tests fail connecting to `kanban_test` | Test database missing or `KANBAN_DB_PASSWORD` not exported | `createdb -O kanban_user kanban_test` (or `sudo -u postgres createdb -O kanban_user kanban_test`) and export the password before running tests |
| `Schema-validation: missing table "tasks"` | Entity added before the migration ran | Check `flyway_schema_history`; apply migrations before mapping the entity |
| Flyway checksum mismatch | An applied migration was edited | Revert it; add a new `V9__...` file |
| Flyway history exists but schema is wrong (local only) | Manual changes | Drop and recreate `kanban_db` locally, then restart |
| Startup fails with missing/invalid `KANBAN_ADMIN_*` | No `ADMIN` exists yet and bootstrap values are absent/invalid | Export valid `KANBAN_ADMIN_USERNAME`, `KANBAN_ADMIN_EMAIL`, `KANBAN_ADMIN_PASSWORD` (or sign in with an existing admin) |
| A newly provisioned admin does not own legacy projects | Legacy local-user projects are transferred to the first admin only when legacy `'!'` password rows exist | Check `users.password_hash = '!'` legacy rows and startup logs |
| Login fails with valid-looking credentials | Wrong username/email, disabled account, wrong password, or `Secure` session cookie over plain HTTP | Check the account status and credentials (passwords are case-sensitive); over plain HTTP localhost, set `KANBAN_SESSION_COOKIE_SECURE=false` |
| `403` on a page form POST | Missing/invalid `_csrf` hidden input or session cookie | Ensure the form is rendered by Thymeleaf with CSRF support and the session is valid |
| `403` on an API mutation | CSRF cookie/header missing or mismatched | Send the `XSRF-TOKEN` cookie value in `X-XSRF-TOKEN` along with the session cookie |
| `401` on `/api/v1/**` | Not signed in | Sign in first and reuse the `JSESSIONID` cookie |
| Admin page returns `403` / `error/403` | Signed-in account is not an active `ADMIN` | Use the provisioned admin account |
| `409 Conflict` on project create | Project prefix already used | Choose another 2–10 character prefix (letters/digits, starting with a letter) |
| `409 Conflict` on project update | Tried to remove a workflow state that still contains tasks | Move or delete those tasks first |
| `400` on move request | Missing/invalid `stateId` UUID, or state id belongs to another project (404) | Send a `stateId` from the project's board/`ProjectResponse` |
| `400` on position request | Missing/negative position or index outside the current column (`0..size-1`) | Send the zero-based final index after removing the task from its current column |
| `404` on position request | Task does not exist in this project or is outside its current column | Use the project-scoped task id; reorder only within the task's current column |
| `400` on `priority`, `type`, or `state` | Value is not an accepted enum name / legacy field used | Use `LOW/MEDIUM/HIGH/URGENT`, `EPIC/STORY/TASK/BUG/ENHANCEMENT/SUB_TASK`, or `stateId`; workflow states are row data, not enum names |
| Project or task endpoint returns `404` for a valid own id | Resource belongs to another project or an inaccessible project | Expected access isolation; add the account as a project member if collaboration is intended |
| Project delete fails with an FK violation | Tasks or workflow states were not deleted first, or deletion is outside the service transaction | Use `ProjectService.deleteProject`; never delete projects directly in SQL |
| Tasks leak into another project | Unscoped task/state query or missing `projectId` predicate | Scope by `projectId` in the repository method and JPQL |
| Ticket numbers collide under concurrent creates | Project row not locked for allocation | Create task uses `ProjectAccessPolicy.lockAccessibleProject`; unique `(project_id, ticket_number)` is the safety net |
| Concurrent moves share a position or reorders overwrite each other | Move/reorder did not lock the project row | Use `ProjectAccessPolicy.lockAccessibleProject` in `moveTask` and `reorderTask`, as in `createTask` |
| `415 Unsupported Media Type` | Missing or wrong `Content-Type` | Send `Content-Type: application/json` |
| Response is HTML or a redirect on `/api/v1` | A page controller is mapped under `/api/v1`, or a view name is returned | Keep `@RestController` classes on `/api/v1`; no `ModelAndView` |
| API errors are not `application/problem+json` | Exception escaped the scoped REST advice | Scope `@RestControllerAdvice` with `assignableTypes` (including `UserController`) and map every application exception |
| Browser shows a JSON error for a page | `@RestControllerAdvice` is unscoped and captured a page controller | Scope it with `assignableTypes`; render error views from the page advice |
| `@Autowired` appears in a service | Field/setter injection habit | Use constructor injection with `final` fields; the architecture guard fails otherwise |
| `TemplateInputException` / template not found | View name and file disagree, or `templates/` is missing | View name is the path under `templates/` without `.html` |
| Page changes not visible after restart | Thymeleaf cache on | Keep `spring.thymeleaf.cache: false` in dev |
| `405` on a page form submit | Form method/action does not match the route | Page mutations are `POST` (including logout); check the `th:action` and `method` |
| `th:field` binding error on a record form | Form record is not the `th:object` model attribute | Add the form with `@ModelAttribute` and keep `th:object="${...}"` aligned |
| Cross-project task URL returns 404 | Expected scoping behavior | Do not "fix"; the task is invisible outside its project |
| Project/board/task/member URL returns 404 | Caller is not the owner, a member, or `ADMIN` | Expected access isolation; add the account as a project member if they should collaborate |
| Accessible project or someone else's ticket returns 403 | Caller has access but not the role/ownership required | `USER` cannot update/delete projects or modify another reporter's ticket; use an `ADMIN`/`PROJECT_MANAGER` or the ticket's reporter |
| `400` on adding a project member | Missing `userId`, owner, unknown/disabled user, or duplicate membership | Send an existing active non-owner account id that is not already a member |
| `400` on `assigneeId`/`testerId` | Missing/disabled account, or a regular member chose an account outside the project | Use an active project-accessible account; `ADMIN`/`PROJECT_MANAGER` may assign an outsider to auto-add membership |
| Member removal warning in Members modal | Project tickets still reference the member as reporter, assignee, or tester | Expected; removal stays allowed and keeps ticket references intact — unassign or reassign tickets separately |
| `404` on removing a project member | No membership row for that project/user | List members first; remove by `userId` |
| `integrationTest` cannot find Docker | Docker/Podman absent | Keep using the local profile; run integration tests in CI |
| IntelliJ uses wrong JDK | IDE JDK not set | Set project SDK/toolchain to 25 |

## IDE

| IDE | Import as a Gradle project; let IntelliJ use the Gradle wrapper. Set the project SDK and Gradle JVM to 25. Enable annotation processing is **not** needed (no Lombok, no MapStruct). Run configuration: Spring Boot → `KanbanBoardApplication`. |
| IDE run config | Set `KANBAN_DB_USERNAME`/`KANBAN_DB_PASSWORD` in the Run Configuration → Environment variables (the IDE does not inherit `.bashrc`); see the "IDE run button" section above. |
| For coding agents | Use the terminal quick start: export the vars, `./scripts/dev-db.sh`, `./gradlew bootRun`, then `curl -i http://localhost:8080/api/v1/projects` and report the status/body. Do not hardcode secrets, do not edit `application.yaml` defaults to bypass auth, and do not add a `.env` loader/helper script without discussion. If the IDE "Run" button is used, set the env vars in that run configuration first. |

## Rules

The binding rules are in `AGENTS.md`; the architecture detail is in `docs/architecture/README.md`. When in
doubt, load the relevant skill or ask the `architect` subagent before writing code.
