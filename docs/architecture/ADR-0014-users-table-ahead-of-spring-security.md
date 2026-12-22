# ADR-0014: Introduce the `users` table ahead of Spring Security

- **Status:** accepted
- **Date:** 2026-12-03
- **Deciders:** project author, PR reviewer

## Context

The MVP is single-user and has no authentication or authorization; `PLAN.md` lists both as out of scope.
During review of the architecture PR, the reviewer asked to reserve a `users` table now so that adding Spring
Security later is a schema addition rather than a disruptive migration on already-populated tables.

Spring Security's `UserDetailsService` contract needs a stable login identifier, an encoded password, a role or
authority, and an enabled flag. The project also stores `TIMESTAMPTZ` timestamps and UUID identifiers
everywhere else, and it never generates schema with Hibernate.

The open question is how much of the future security model to commit to today, without building behavior that
is out of scope.

## Decision

We will add a `users` table in `V2__create_users.sql` as schema groundwork only:

- Table name `users` (plural). `user` is a reserved keyword in PostgreSQL and would need quoting everywhere.
- `id UUID PRIMARY KEY`, supplied by the local-user bootstrap for the configured user (ADR-0016). A future
  `User` entity will use the same `@GeneratedValue` strategy as `projects` and `tasks` (ADR-0017).
- `username VARCHAR(120) NOT NULL`, unique and case-sensitive; the future auth service normalizes input.
- `password_hash VARCHAR(255) NOT NULL`, sized for BCrypt/Argon2 output. Plaintext passwords are never stored.
- `role VARCHAR(30) NOT NULL DEFAULT 'USER'` with `CHECK (role IN ('USER', 'ADMIN'))`; Spring Security maps
  this to `ROLE_USER` / `ROLE_ADMIN`.
- `enabled BOOLEAN NOT NULL DEFAULT TRUE`, for `UserDetails.isEnabled()`.
- `created_at` / `updated_at TIMESTAMPTZ NOT NULL`, set by the local-user bootstrap from the `Clock` bean;
  entity-owned timestamps arrive with a future `User` entity (ADR-0017).
- Blank username and password hash are rejected by check constraints.

Deliberately **not** part of this decision:

- No `spring-boot-starter-security` dependency, login page, filter chain, password encoder, or user CRUD.
- No `User` JPA entity, repository, service, or DTO yet; Hibernate `validate` ignores the unmapped table.
- No `owner_id` on `projects` or `tasks`. Multi-user ownership changes every route and query, so it needs its
  own ADR and migration once the ownership model is defined.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Wait until a security phase and create `users` then | Adds a migration and back-fill to a populated schema; the reviewer explicitly wants the groundwork now |
| Build full Spring Security in this change set | Authentication is out of MVP scope, and it would force login UX, CSRF, and test changes unrelated to the architecture PR |
| Name the table `user` and quote it | Reserved keyword; every query and tool would need quoting, and mistakes surface late |
| Separate `roles` / `authorities` tables | More faithful to fine-grained authorization, but premature for one role per user; a later ADR can split it |
| Add `owner_id` to `projects` now | Ownership is a routing and scoping redesign, not a column addition; half-implemented multi-tenancy is worse than none |
| Store the password in a generic `password` column | `password_hash` states the invariant: only encoded values are stored |

## Consequences

**Positive**

- Enabling Spring Security later is additive: create the entity/repository/service and wire the filter chain.
- The schema already reflects `UserDetails` needs (username, encoded password, role, enabled).
- No behavior changes for the current single-user MVP; existing endpoints and tests are untouched.
- The migration is small and reversible with a follow-up migration if the model changes.

**Negative / costs**

- The table is unused until the security work starts; an empty table is mild schema noise.
- `role` as a single column cannot express multiple authorities; splitting it later needs a migration.
- Username uniqueness is case-sensitive, so the future auth service must normalize consistently.

**Neutral / follow-up**

- A security phase must add an ADR covering password encoding, session/CSRF policy, and login/logout routes.
- Multi-user ownership needs a separate ADR and migration (`owner_id`, scoping rules, 404 semantics).
- Seed or bootstrap users are out of scope; no default credentials are shipped.
- Persistence tests should assert V2 applies, the unique username constraint holds, and the role check
  rejects unknown values once a `User` entity exists.

## Compliance

- Schema: `src/main/resources/db/migration/V2__create_users.sql`; `V1` is never edited.
- `ddl-auto` stays `validate`; Hibernate still owns no schema.
- `docs/architecture/ERD.md` documents `users`, its indexes, and the absence of ownership foreign keys.
- Review rejects a Spring Security dependency, login flow, or `owner_id` column without a superseding ADR.

## Implementation note (2026-12-03)

The ownership deferral in this ADR is superseded by [ADR-0015](ADR-0015-project-ownership.md):
`projects.owner_id` is now `NOT NULL` and references `users(id)`. The rest of this record stands — there is
still no Spring Security wiring, login flow, or user management.

## Implementation note (2026-12-15)

[ADR-0021](ADR-0021-read-only-user-references.md) maps the existing table with a read-only `model.User` entity,
`UserRepository`, and `UserService`, so tasks can reference users as reporter, assignee, and tester. The table
columns are unchanged, `password_hash` never leaves the persistence layer, and there is still no login, user
CRUD, or authorization.

## Implementation note (2026-12-18)

[ADR-0024](ADR-0024-spring-security-authentication.md) completes the security groundwork: Spring Security
form authentication, BCrypt hashing, session management, and CSRF are wired in sub-issue #9, with
self-service/admin account management following in #10. [ADR-0025](ADR-0025-initial-admin-bootstrap.md) provisions the first `ADMIN` from configurable
environment variables, and [ADR-0026](ADR-0026-strict-owner-isolation.md) enforces the deferred ownership
scoping and cross-owner 404 behavior. `V8` adds the required `email` column, back-fills legacy rows with
non-deliverable `@legacy.invalid` addresses, disables `'!'` marker accounts, and adds case-insensitive unique
indexes on username and email. In #9 `User` is written only by the initial-admin bootstrap through
`AccountService` (#10 adds account-management writes); credentials remain excluded from entities' public API
and all DTOs except the narrow repository credential projection.

