# ADR-0025: Initial administrator provisioned from startup configuration

- **Status:** accepted; provisioning implemented in sub-issue #9
- **Date:** 2026-12-18
- **Deciders:** project author

## Context

[ADR-0024](ADR-0024-spring-security-authentication.md) defines registration and admin account management
(delivered across sub-issues #9 and #10), but a fresh installation has no accounts. Registration (#10) only
creates `USER` accounts, and there is no public path to create the first `ADMIN`. The project also has no
production seed migration and must never commit a
default password. Issue #6 explicitly asks for an initial admin account provisioned from configurable
environment variables during startup, only if no admin account already exists.

The existing development `LocalUserBootstrap` (ADR-0016) inserted a configured local user with an unusable
`'!'` password marker. That account cannot log in and is not an admin. Upgrading a development database
leaves `V8` disabling those legacy rows, so their projects would become unreachable unless the first admin
adopts them or an operator manually reassigns them.

## Decision

We will provision the first `ADMIN` at startup from configuration only when no `ADMIN` exists:

- `InitialAdminBootstrap` is an `ApplicationRunner` (`config`) calling
  `AccountService.provisionInitialAdmin(new InitialAdminRequest(...))`.
- Configuration uses `kanban.admin.*` backed by environment variables:
  - `KANBAN_ADMIN_BOOTSTRAP_ENABLED` → `kanban.admin.enabled` (default `true`);
  - `KANBAN_ADMIN_USERNAME` → `kanban.admin.username`;
  - `KANBAN_ADMIN_EMAIL` → `kanban.admin.email`;
  - `KANBAN_ADMIN_PASSWORD` → `kanban.admin.password`.
- `AccountService.provisionInitialAdmin` first checks `UserRepository.existsByRole(UserRole.ADMIN)`.
  If an admin already exists it returns `false` without validating the environment variables, so a running
  installation can safely leave the variables blank after first boot.
- When no admin exists and the bootstrap is enabled, all three values are required and validated with the
  same username, email, and password validation rules later shared with registration (#10). Blank/malformed
  values fail startup (`IllegalArgumentException`), and a username/email already used by a non-admin fails
  startup
  (`IllegalStateException`); the bootstrap never promotes an existing non-admin account.
- A valid request creates an enabled `ADMIN` with a BCrypt-hashed password and a Hibernate-generated id.
  Password hashes are never logged or returned.
- If legacy local accounts exist (`UserRepository.findLegacyLocalAccountIds`, rows with
  `password_hash = '!'`), `ProjectRepository.reassignOwner` transfers their projects to the new admin in the
  same transaction so existing development boards remain reachable under strict owner isolation
  ([ADR-0026](ADR-0026-strict-owner-isolation.md)).
- The test profile sets `kanban.admin.enabled: false`; tests create accounts explicitly with
  `AccountFixture` (BCrypt hashes) instead of depending on environment variables.
- There is no Flyway seed migration and no default credential in `application.yaml`; values are supplied by
  the environment. An operator who disables the bootstrap or creates no admin intentionally accepts that no
  admin exists; with the default enabled setting, missing variables fail startup as required.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Seed a fixed admin in a Flyway migration | Commits a known/default password and makes every deployment identical; schema migrations must not create application credentials |
| Promote the first registered user to admin | Any anonymous visitor could race to become admin; role escalation must be explicit |
| Leave admin creation to manual SQL | Error-prone and undocumented; issue #6 asks for startup provisioning from environment variables |
| Fail startup whenever admin variables are missing, even if an admin already exists | Breaks restart/config rotation after the first boot; the requirement is "only if no admin already exists" |
| Overwrite or promote an existing non-admin with the configured username/email | Silently changes another user's role and credentials; failing startup surfaces the conflict for an operator to resolve |
| Delete legacy local-user projects instead of reassigning them | Destroys development boards during the upgrade; reassigning them to the first admin preserves access without weakening owner isolation |
| Keep the standalone `LocalUserBootstrap` beside the admin bootstrap | Two bootstrap mechanisms and two ownership paths; the legacy rows are disabled by `V8` and adopted or abandoned explicitly |

## Consequences

**Positive**

- A fresh database gets a working admin on first start with credentials only in the environment; no secret
  is stored in the repository or schema.
- Restarts with an existing admin are no-ops even when admin env vars are blank.
- Invalid or conflicting configuration fails fast instead of starting an installation with no way to manage
  accounts.
- Legacy development projects are adopted by the first admin instead of becoming orphaned.

**Negative / costs**

- The admin password is present in the process environment; operators must restrict access to environment
  variables and rotate it after first login via `/account/password` (there is no separate admin reset; the
  self-service page arrives in #10).
- Once #10 adds account management, its guardrails prevent disabling/demoting the last active admin; direct
  SQL edits or deleting the last admin could still require fixing the configuration or DB manually.
- Disabling the bootstrap on a fresh database produces an installation with no admin and no self-service way
  to create one; this is an explicit operator choice, not a supported default.
- Changing an already-created admin's username/email/password through env vars has no effect; profile changes
  happen through `/account` in #10.

**Neutral / follow-up**

- Environment variables are documented in `README.md`, `docs/development.md`, and `.env.example`.
- `InitialAdminBootstrapTest` covers disabled bootstrap, existing-admin no-op, request mapping, and error
  propagation; `AccountServiceTest` covers validation, create, and legacy-project adoption.

## Compliance

- `config/InitialAdminBootstrap`, `config/AdminBootstrapProperties`, and `service/AccountService.provisionInitialAdmin`
  (the only method in `AccountService` in #9) implement the policy; `application.yaml` maps the environment
  variables; `application-test.yaml` disables the bootstrap.
- Tests assert startup failure for missing/invalid/conflicting values when no admin exists, no validation
  when an admin exists, enabled `ADMIN` creation with BCrypt hash, and legacy project reassignment.
- Review rejects a Flyway migration that inserts a user, a default password in YAML, or promotion of an
  existing non-admin account.
