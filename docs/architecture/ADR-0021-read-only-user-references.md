# ADR-0021: Read-only user references for assignee, reporter, and tester

- **Status:** accepted (amended by [ADR-0024](ADR-0024-spring-security-authentication.md) for accounts and [ADR-0027](ADR-0027-role-based-access-control.md) for RBAC)
- **Date:** 2026-12-15
- **Deciders:** project author

## Context

[ADR-0014](ADR-0014-users-table-ahead-of-spring-security.md) created the `users` table as Spring Security
groundwork and deliberately shipped no `User` entity, repository, service, or CRUD. [ADR-0016](ADR-0016-single-local-user.md)
went further: one configured local user supplies project ownership through `CurrentUserProvider`, and a
production deployment is expected to disable the bootstrap.

Issue #5 asks for tickets to record three people: who reported the ticket, who is assigned to it, and who
verifies it. That requires real user rows to reference, a way for the UI to list candidate users, and a way for
the API to expose them. It does not require login, authorization, account creation, password management, or
role administration; those stay out of the MVP and belong to the security phase.

Two modeling questions follow. First, whether "reporter", "assignee", and "tester" are user types stored on
`users`, or roles a task has toward a user. Second, how much of a user may be written by the application while
there is no authenticated principal to authorize those writes.

## Decision

We will treat the three ticket roles as task relationships to a read-only `User`, not as user classifications:

- `model.User` maps the existing `users` table with its columns unchanged: `id`, `username`, `password_hash`,
  `role`, `enabled`, `created_at`, `updated_at`. `UserRole` is an account role (originally `USER`/`ADMIN`, extended
  to `USER`/`PROJECT_MANAGER`/`ADMIN` by ADR-0027).
- `UserRepository` and `UserService` expose read-only operations: `findById`, `findAllOrderedByUsername`, and
  `existsById`. There is no create, update, delete, or password operation in this project phase.
- `Task` stores `assigneeId`, `reporterId`, and `testerId` as `UUID` columns that reference `users(id)` with
  `ON DELETE RESTRICT`. They are UUID columns, not `@ManyToOne` associations, consistent with `projectId` and
  `stateId`.
- `reporterId` is `NOT NULL` and is resolved from `CurrentUserProvider` when the task is created; request DTOs
  never carry it, and it is immutable afterwards.
- `assigneeId` and `testerId` are nullable and may be set, changed, or cleared through the normal update path.
- One user can report one ticket, be assigned another, and test a third. The role lives on the task row.
- A missing user id is a validation failure (`400`), not a silently dropped value. A user id is not
  project-scoped: the directory is global, so a valid user is accepted on any project.
- `UserSummaryResponse(id, username)` is the only user shape crossing the HTTP boundary. `password_hash` never
  leaves the model/persistence layer and never appears in a DTO, page model, or JSON body.
- `GET /api/v1/users` lists the directory ordered by `LOWER(username), username`, for pickers and API clients.

Account creation, authentication, authorization, owner-scoped queries, and cross-owner 404 behavior remain
security-phase work under [ADR-0014](ADR-0014-users-table-ahead-of-spring-security.md) and
[ADR-0015](ADR-0015-project-ownership.md).

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Add a `user_type`/`persona` column (`DEVELOPER`, `TESTER`) | Cannot express one person being reporter on one ticket and tester on another; role belongs to the relationship |
| Three separate join tables (`task_reporters`, `task_assignees`, `task_testers`) | Each is at most one row per task; three tables add joins for no cardinality benefit |
| `@ManyToOne User` associations on `Task` | Entities would leave the service layer, and lazy loading would leak into controllers and templates; UUID columns keep the boundary |
| Store the user's name on the task | Duplicates mutable data, drifts on rename, and gives no way to filter by user id |
| Build user CRUD so testers can be created from the UI | User management is out of MVP scope and needs an ADR; the local user and any existing rows are enough for the feature |
| Add Spring Security now to authorize assignee changes | Out of scope; the ticket roles do not require authentication, only a directory to reference |
| Skip the directory endpoint and accept raw UUIDs only | Makes the page UI unusable without hard-coded ids and forces every client to guess |

## Consequences

**Positive**

- Tickets can record reporter, assignee, and tester without changing the `users` schema or widening account
  roles.
- The model matches reality: one user plays different roles on different tickets.
- `password_hash` stays inside the persistence layer because the only outward shape is `UserSummaryResponse`.
- Adding authentication later changes who the current user is, not the ticket columns or the service methods.
- The directory endpoint also makes the local-user fixture visible, which simplifies manual testing.

**Negative / costs**

- The application can list users but cannot create them; testers must exist as rows already. The local-user
  bootstrap seeds exactly one, so the MVP has a one-person directory.
- `reporterId` immutability is a service rule, not a database trigger; a direct SQL update could change it.
- Reading `users` means the `User` entity must stay mapped to the existing table; a security-phase schema
  change must keep the read model valid.
- Three nullable/not-null foreign keys add referential constraints to task deletion and user deletion; deleting
  a user with tickets is blocked by `ON DELETE RESTRICT`.

**Neutral / follow-up**

- This record amends, and does not supersede, ADR-0014 (the table is now mapped, still no login) and ADR-0016
  (the local user becomes the default reporter as well as the project owner).
- The security phase replaces `LocalCurrentUserProvider`; `reporterId` then records the authenticated principal.
- A future user-management feature needs its own ADR and must decide whether disabled users stay assignable.

## Compliance

- Migration `V7__add_ticket_metadata.sql` adds `assignee_id`, `reporter_id`, and `tester_id` with
  `ON DELETE RESTRICT` and indexes on the three columns.
- `model.User`, `repository.UserRepository`, and `service.UserService` are read-only; the architecture guard
  still forbids entities outside `model`/`repository`/`service`.
- `UserSummaryResponse` contains only `id` and `username`; a test asserts that no controller or DTO references
  `password_hash`.
- Service tests cover a missing assignee/tester id (`400`), reporter resolution from `CurrentUserProvider`,
  reporter immutability, and clearing an optional user.
- REST tests assert `GET /api/v1/users` ordering and shape, and that `password_hash` never appears.

## Implementation note (2026-12-18)

[ADR-0024](ADR-0024-spring-security-authentication.md) amends the read-only clauses for user accounts: the
table now has a required `email` (`V8`), credentials are unique case-insensitively, and `AccountService`
handles initial-admin provisioning in #9 and will manage registration, self-service email/password changes,
and admin enable/disable/role changes in follow-up #10 (with `User` writable through `UserRepository`).
Ticket references and the `GET /api/v1/users` directory remain as decided here: task DTOs still carry only
UUID user references, `UserSummaryResponse(id, username)` is the only user shape on public HTTP, password
hashes are read only through `UserRepository.UserCredentials`, and `CurrentUserProvider` now returns the
authenticated principal id. Account management is page-only in `v1`; in #9 accounts come from the
initial-admin bootstrap or test fixtures, and #10 registration owns user self-creation.
