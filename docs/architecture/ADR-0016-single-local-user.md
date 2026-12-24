# ADR-0016: One local user until Spring Security

- **Status:** superseded by [ADR-0024](ADR-0024-spring-security-authentication.md)
- **Date:** 2026-12-03
- **Deciders:** project author

## Context

[ADR-0015](ADR-0015-project-ownership.md) made `projects.owner_id` `NOT NULL` and referencing `users(id)`.
The MVP is still single-user and unauthenticated: there is no login, no user management, and no `User` entity.
That leaves a gap — project creation needs an owner, but nothing in the running application supplies one, and
`V3` has no back-fill because the `projects` table was empty when it was applied.

The repository also has no development or test data. A fresh developer database therefore cannot create its
first project, and every persistence test that inserts a project needs a user row first. Introducing Spring
Security now would contradict the MVP scope; making `owner_id` nullable would undo ADR-0015 and require a
second migration later.

## Decision

We will run the MVP with exactly one configured local user until Spring Security is wired:

- `service.CurrentUserProvider` is the port: `UUID currentUserId()`.
- `config.LocalCurrentUserProvider` implements it from configuration and is exposed as a bean by
  `config.AppConfig`. Nothing in `service` depends on `config`.
- The local user is identified by a fixed UUID configured as `kanban.local-user.id`. The default is
  `00000000-0000-0000-0000-000000000001`, overridable with `KANBAN_LOCAL_USER_ID`.
- `config.LocalUserBootstrap` is an `ApplicationRunner` enabled by `kanban.local-user.enabled` (default
  `true`; disabled in the test profile). It inserts the user if it is absent, using
  `INSERT ... ON CONFLICT DO NOTHING` through `JdbcTemplate`.
- The bootstrap row uses `username = local-user`, `role = USER`, `enabled = TRUE`, and
  `password_hash = '!'`. `'!'` is an unusable-credentials marker, not a plaintext password: no login flow
  exists and account creation is not implemented.
- `ProjectService.createProject` asks the provider for the owner. Request DTOs never carry `owner_id`, and the
  controller cannot set it.
- There is no production Flyway seed and no new migration. `V1`–`V3` are unchanged. The local user is
  application data, not schema, and a production deployment with real accounts must not inherit it.
- There is still no `User` entity, repository, user CRUD, or Spring Security dependency.

When Spring Security lands, `SecurityCurrentUserProvider` replaces `LocalCurrentUserProvider`, the bootstrap is
removed or disabled, and a data migration decides whether the local user's projects are reassigned to the
authenticated account or deleted. Owner-scoped queries and cross-owner 404 behavior remain security-phase work
(ADR-0015).

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Make `projects.owner_id` nullable and tighten it later | Reverses ADR-0015, needs a V4 now and a back-fill plus V5 later; the schema would be weaker than the model |
| Add a production Flyway migration that inserts a user | Production would inherit a fake account and password hash; schema migrations must not create application data |
| Build a minimal user CRUD now | User management is out of MVP scope and would grow into authentication work without an ADR |
| Generate an owner UUID per project without a `users` row | Violates the foreign key and makes every project unowned |
| Add Spring Security now | Out of scope; the MVP is explicitly single-user and unauthenticated |

## Consequences

**Positive**

- The MVP can create its first project without login or user management.
- Ownership stays enforced by the database and is resolved in one place, so the security phase swaps one bean.
- No schema change and no back-fill; `V1`–`V3` stay applied and untouched.
- Persistence tests have a deterministic owner UUID.

**Negative / costs**

- Until security lands, every project belongs to the same local user and the application lists all projects.
- A deployment that enables the bootstrap would create a local account; production configuration must disable
  it (`kanban.local-user.enabled: false`) or replace the provider.
- `'!'` is a placeholder that cannot authenticate; a future login flow must not treat it as a usable hash.

**Neutral / follow-up**

- The security phase must delete or reassign the local user's projects and remove the bootstrap.
- Test fixtures must insert the same local user before inserting projects; the test profile disables the
  bootstrap so tests never write configuration data implicitly.

## Compliance

- Code: `service/CurrentUserProvider`, `config/LocalCurrentUserProvider`, `config/LocalUserBootstrap`,
  `config/AppConfig`.
- Configuration: `kanban.local-user.{enabled,id,username}` in `application.yaml`; disabled in
  `application-test.yaml`.
- Schema: no migration; `V1`–`V3` unchanged.
- Review rejects `owner_id` on a request DTO, a second assumed user, or a production seed migration.

## Implementation note (2026-12-15)

[ADR-0021](ADR-0021-read-only-user-references.md) reuses the same provider as the default ticket reporter:
`TaskService.createTask` resolves `reporterId` from `CurrentUserProvider`, so the configured local user owns
new projects and reports new tickets. Request DTOs still never carry `owner_id` or `reporter_id`. The
bootstrap, the `'!'` password marker, and the "no `User` entity" clause change only in that a read-only
`model.User` now maps the table; there is still no login.

## Implementation note (2026-12-18)

Superseded by [ADR-0024](ADR-0024-spring-security-authentication.md). `LocalCurrentUserProvider`,
`LocalUserProperties`, and `LocalUserBootstrap` are removed; `SecurityCurrentUserProvider` supplies the
authenticated account id, and `InitialAdminBootstrap` ([ADR-0025](ADR-0025-initial-admin-bootstrap.md))
provisions the first admin from `KANBAN_ADMIN_*` environment variables only when no admin exists. `V8`
disables legacy rows carrying the `'!'` marker; the first-admin bootstrap adopts legacy local-account projects
through `ProjectRepository.reassignOwner`. There is still no production seed migration. Current-user tests
now seed accounts through `AccountFixture` and use Authenticated principals rather than a configured local
user id.

