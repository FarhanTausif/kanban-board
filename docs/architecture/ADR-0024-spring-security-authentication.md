# ADR-0024: Spring Security authentication, sessions, BCrypt, and account management

- **Status:** accepted; security foundation implemented in sub-issue #9, account management follows in #10
- **Date:** 2026-12-18
- **Deciders:** project author
- **Supersedes:** [ADR-0016](ADR-0016-single-local-user.md)

## Context

Issues #1–#5 deliberately shipped a single-user, unauthenticated board: [ADR-0014](ADR-0014-users-table-ahead-of-spring-security.md)
created the `users` table, [ADR-0015](ADR-0015-project-ownership.md) added `projects.owner_id`, [ADR-0016](ADR-0016-single-local-user.md)
supplied one configured local user, and [ADR-0021](ADR-0021-read-only-user-references.md) mapped the table
read-only for ticket references. [ADR-0015](ADR-0015-project-ownership.md) deferred owner-scoped queries and
cross-owner 404 behavior to a security phase.

Issue #6 asks for real authentication and account management: registration with username, email, password,
and status; secure login/logout with username or email; BCrypt-only password storage; protected pages and
endpoints redirecting unauthenticated browsers to login; showing the signed-in profile and logout action;
CSRF protection; session invalidation on logout and account changes; an initial admin provisioned from
configuration; self-service email/password changes; and admin account listing, enable/disable, and role
management.

The schema already has `username`, `password_hash`, `role`, and `enabled`, but no `email`, usernames are
case-sensitively unique, and legacy rows carry the unusable `'!'` password marker. The project has no login
page, filter chain, password encoder, session registry, or account UI. Adding authentication changes every
route, test, and owner lookup, so the session, CSRF, credential, and account-management policies need one
explicit decision.

Issue #6 is split into two sequential sub-issues: sub-issue #9 delivers the security foundation (session
login/logout, BCrypt, CSRF, API 401/403 responses, initial-admin bootstrap, strict owner isolation), and
sub-issue #10 delivers self-registration, self-service `/account`, page-only admin `/admin/users`, and their
service methods, DTOs, templates, navbar links, and tests. This ADR records the full security and account
policy; implementation notes below identify what is present in #9.

## Decision

We will integrate Spring Security 7 (Boot starter `spring-boot-starter-security`) with server-side sessions,
custom form login, BCrypt hashing, cookie-based CSRF for the API, and self-service/admin account pages:

- **Principal and current user.** `UserDetailsService` looks up `UserRepository.findCredentialsByLogin`
  case-insensitively by username or email and yields `KanbanUserDetails` (account id, username, email,
  encoded hash, role, enabled). `SecurityCurrentUserProvider` implements `CurrentUserProvider` from the
  authenticated principal; services never read `SecurityContextHolder` directly. `LocalCurrentUserProvider`
  and `LocalUserBootstrap` are removed.
- **Credentials.** `BCryptPasswordEncoder` is the only encoder. Raw passwords exist only in form/request
  records and `AccountService` calls the encoder immediately before persistence; they are never logged or
  returned. `User` has no `getPasswordHash()`; `UserRepository.UserCredentials` is the only projection that
  reads `password_hash`, and it stays inside repository and authentication code (and password-change code in
  #10).
- **Account rules.** Usernames are trimmed, 3–30 characters of `[A-Za-z0-9._-]` (no `@`), and unique
  case-insensitively; emails are trimmed, lowercased, bounded at 254 characters, and unique
  case-insensitively; passwords are at least 15 characters, at most 72 UTF-8 bytes, and rejected when they
  match the common-password denylist (`src/main/resources/common-passwords.txt`). In #9 these rules are
  enforced for the initial-admin bootstrap; new registrations (`GET/POST /register`, creating enabled `USER`
  accounts and redirecting to `/login?registered`) arrive with #10.
- **Self-service profile (sub-issue #10).** `GET /account` shows the current `AccountResponse`;
  `POST /account/email` updates the normalized email (duplicate → field error); `POST /account/password`
  verifies the current password, hashes the new one, revokes every session of the account through
  `SessionRevocation`, invalidates the current `HttpSession`, and redirects to `/login?passwordChanged`.
  Optional fields are never returned as credentials; `AccountResponse` carries id, username, email, role,
  enabled, createdAt.
- **Admin account management (sub-issue #10).** `/admin/users` is restricted to `ROLE_ADMIN` in the filter
  chain and checked again in `AccountService`. Admins can list accounts and post status
  (`/admin/users/{id}/status`) or role (`/admin/users/{id}/role`) changes. Guardrails: an admin cannot disable
  or change their own role/status, the last active `ADMIN` cannot be disabled or demoted, accounts are never
  hard-deleted, and admins cannot set another user's password. Disabling, role changes, and password changes
  call `SessionRevocation` to expire all registered sessions (`SessionRegistry`) for that account.
- **Account management is page-only in `v1`.** No REST endpoints create, list, enable, disable, change role,
  or change passwords; `GET /api/v1/users` remains the read-only `{id, username}` directory for ticket
  pickers. A future REST account API requires its own decision and contract.
- **Access rules.** Public: `/login`, static assets (`/css/**`, `/js/**`, `/vendor/**`, `/favicon.ico`), and
  `/error` (`/register` is reserved in the filter chain for #10). Every other page requires authentication
  and redirects to `/login`; `/admin/**` requires `ROLE_ADMIN` (403 page otherwise). `/api/**` returns RFC 9457 `application/problem+json` with
  `401` when unauthenticated and `403` when denied/CSRF-invalid, via `ApiAuthenticationEntryPoint` and
  `ApiAccessDeniedHandler`, while non-API requests keep the login redirect / `AccessDeniedHandlerImpl`
  (`error/403`). Spring Security 7 `formLogin` handles `POST /login` (`/login?error` on failure,
  redirect to `/projects` on success); `logout` handles `POST /logout`, invalidates the session, clears
  authentication, deletes `JSESSIONID` and `XSRF-TOKEN`, and redirects to `/login?logout`.
- **Sessions.** `IF_REQUIRED`, `changeSessionId` session-fixation protection, `SessionRegistry` and
  `HttpSessionEventPublisher`, `maximumSessions(-1)` with expired sessions redirected to `/login?expired`.
  Session timeout is `${KANBAN_SESSION_TIMEOUT:30m}`; session cookie is HTTP-only, `SameSite=Lax`, and
  `Secure` by default (`${KANBAN_SESSION_COOKIE_SECURE:true}`; set `false` only for plain HTTP local
  development).
- **CSRF.** `csrf.spa()` uses `CookieCsrfTokenRepository.withHttpOnlyFalse()`: the response writes
  `XSRF-TOKEN` (readable by the browser) and mutating requests must send it back in `X-XSRF-TOKEN` for the
  API or hidden `_csrf` on HTML forms. `CsrfCookieFilter` materializes the deferred token so the cookie is
  written. Missing/invalid tokens fail with 403 (API ProblemDetail, or 403 page). The logout form is a POST
  carrying the hidden token; GET logout is not accepted.
- **Schema `V8`.** Adds `users.email VARCHAR(254) NOT NULL` with non-blank check; back-fills legacy rows with
  `user-<uuid>@legacy.invalid`; disables rows whose `password_hash = '!'`; adds unique indexes on
  `lower(username)` and `lower(email)`. No production seed migration and no plaintext passwords.
- **Initial admin.** [ADR-0025](ADR-0025-initial-admin-bootstrap.md) adds startup provisioning from
  `KANBAN_ADMIN_*` variables; the test profile disables it and tests seed accounts through `AccountFixture`.
- **Owner isolation.** [ADR-0026](ADR-0026-strict-owner-isolation.md) enforces owner-scoped project and task
  access and cross-owner 404 behavior; `ADMIN` is reserved for account management (#10) and does not bypass board isolation.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| JWT or stateless bearer tokens | Needs token issuance/refresh/storage and complicates server-rendered Thymeleaf pages; server sessions plus `SessionRegistry` directly support login/logout and immediate revocation |
| Keep the local user bean and add login users beside it | Two current-user mechanisms; legacy owner and reporter resolution would diverge and tests would not exercise real principals |
| Store passwords as plaintext or reversible encryption | Explicitly forbidden; BCrypt is the required one-way hash and hides the hash behind a projection |
| Read `password_hash` through `User` accessors or put a hash field in DTOs | Risks leaking credentials to pages/JSON and undoes the narrow projection boundary |
| REST JSON account/admin endpoints | Issue #6 requires page account management and the admin UI (#10); adding a JSON CRUD contract now would expand `v1` beyond the requested surface and need its own API design |
| Role/status changes leave existing sessions alive | A disabled or demoted user would retain old privileges until session expiry; revoking through `SessionRegistry` closes that window |
| HTTP Basic or a separate login endpoint returning JSON | Browser pages need a form login and login redirect; form login is the idiomatic Spring Security fit |
| In-memory user store or `JdbcUserDetailsManager` with its default schema | The project already owns `users` and a service layer; `UserDetailsService` over `UserRepository` keeps one model and entity path |
| Email-only or username-only login | Original venue is a username; requirement says accept either identifier; both are unique case-insensitively |
| Admin bootstrap as a Flyway seed | Production would inherit a fixed credential; startup provisioning from environment variables only applies when no admin exists (ADR-0025) |

## Consequences

**Positive**

- Pages and API are protected by one Spring Security filter chain; session fixation, logout invalidation,
  CSRF, and password hashing use framework mechanisms instead of ad-hoc code.
- Credentials stay out of entities' public API, DTOs, templates, and JSON; only `UserRepository` exposes a
  narrow credential projection to authentication code (and password-change code in #10).
- Session revocation infrastructure is wired so #10 self-service and admin status/role changes take effect
  immediately for existing sessions.
- Account management UI (#10) can stay small, accessible, and server-rendered with the same PRG/validation
  patterns as the board; tests can assert it with MockMvc.
- Owner isolation ([ADR-0026](ADR-0026-strict-owner-isolation.md)) becomes enforceable because every request
  has an authenticated principal id.

**Negative / costs**

- Every page and API test needs authentication and CSRF setup; `@WebMvcTest` slices disable security filters
  (`@AutoConfigureMockMvc(addFilters = false)`) and full-stack tests use `TestCsrf`/real login flows.
- `AccountService` imports Spring Security's `PasswordEncoder` interface (a narrow framework dependency in
  `service`); the filter chain and security adapters remain in `config`. A future port could invert this.
- Account management (#10) exists only on the page surface; API clients can read the user directory but
  cannot register or administer accounts through `/api/v1`.
- `users.username` retains its original case-sensitive unique constraint while case-insensitive uniqueness
  is enforced by the new `lower(username)` index and service checks; SQL case variants are rejected by the
  index, and existing unique constraint remains as a safety net.
- Password changes (#10) sign the user out of every session (`SessionRegistry` is in-memory, so multi-instance
  deployments would need a shared registry or sticky sessions).
- CSRF requires clients to read `XSRF-TOKEN` and send `X-XSRF-TOKEN`; scripts that ignore cookies fail with
  403.
- Legacy `'!'` accounts are disabled by `V8`; the initial admin bootstrap adopts their projects where
  possible (ADR-0025), otherwise those projects remain inaccessible until explicitly reassigned.

**Neutral / follow-up**

- `PLAN.md`, `AGENTS.md`, `docs/architecture/README.md`, `docs/architecture/ERD.md`,
  `docs/development.md`, `README.md`, and the skills are updated with the #9 auth surface, CSRF headers,
  BCrypt, `V8`, and initial-admin bootstrap; #10 updates them again for registration, account, and admin
  routes.
- `AccountService`, `InitialAdminBootstrap`, `SecurityConfig`, and `SecurityIntegrationTest` cover the #9
  behavior; `TestCsrf` exists because Spring Security Test's `.with(csrf())` mutates the shared filter
  repository in full-context tests.
- `UserRepository` now extends `JpaRepository` (writes are needed for the bootstrap account) but no
  controller ever imports it; #10 service methods enforce role/self/last-admin guardrails.
- A future OAuth2/LDAP or REST account API needs a new ADR; do not add controllers under `/api/v1` that write
  accounts without one.

## Compliance

- `SecurityConfig` wires form login, logout, CSRF `/` cookie + header, session fixation/registry, `/api/**`
  entry points, and public asset rules; `SecurityIntegrationTest` exercises real login by username and email
  (case-insensitive), bad/disabled/unknown login, missing/invalid CSRF, logout invalidation, API 401/403,
  admin route guard, and owner-isolation 404s.
- `AccountServiceTest` and `InitialAdminBootstrapTest` cover initial-admin validation (minimum length and
  common-password rejection), BCrypt hashing (`BCryptPasswordEncoder.matches` and hash ≠ raw password),
  bootstrap edge cases, and legacy project reassignment. Registration, profile changes, and admin
  account-management tests land with #10.
- `scripts/verify-architecture.sh` keeps credentials out of controllers/DTOs; review checks that
  `password_hash`/`UserCredentials` stays in repository/config/AccountService and never appears in templates or
  JSON.
- `V8__add_user_accounts_and_email.sql` is immutable; `flyway_schema_history` has V1–V8; `./gradlew test` and
  `./scripts/verify-architecture.sh` are green.
