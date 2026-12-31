# ADR-0026: Strict owner isolation for projects, boards, and tasks

- **Status:** accepted; amended by [ADR-0027](ADR-0027-role-based-access-control.md)
- **Date:** 2026-12-18
- **Deciders:** project author
- **Supersedes:** ownership deferral in [ADR-0015](ADR-0015-project-ownership.md)

> **Amendment (ADR-0027, 2026-12-23):** The strict owner-only isolation described below was replaced by
> role-based access with explicit project membership. A project is now accessible to its owner, its explicit
> `project_members`, and global `ADMIN` accounts; `PROJECT_MANAGER` accounts manage accessible projects;
> `USER` accounts may modify only tickets they reported. Inaccessible resources still behave as missing (404),
> accessible-but-forbidden actions return 403, and ticket/state lookups remain project-scoped. This ADR remains
> as the record of issue #6 isolation semantics.

## Context

[ADR-0015](ADR-0015-project-ownership.md) recorded `projects.owner_id NOT NULL` but explicitly deferred
owner scoping until Spring Security arrived: the unauthenticated MVP listed all projects and treated
`projects.owner_id` as schema-only. [ADR-0024](ADR-0024-spring-security-authentication.md) now supplies an
authenticated account id through `CurrentUserProvider` and introduces admin account management.

Issue #6 requires that authenticated users only see and modify their own projects/boards/tasks, that
cross-owner ids behave as missing, and that `ADMIN` accounts manage accounts only rather than gaining access
to other users' boards. That turns ownership into a routing and query contract across the repository and
service layers, not just a column.

## Decision

We will enforce strict owner isolation for every project, board, and task operation:

- `ProjectService` resolves the current account id from `CurrentUserProvider.currentUserId()` and only uses
  owner-scoped repository methods:
  `ProjectRepository.findOrderedByOwner(ownerId)`, `findByOwnerIdAndId(ownerId, projectId)`, and
  `findByIdAndOwnerIdForUpdate(projectId, ownerId)` for ticket-number allocation. A project owned by another
  account behaves exactly like a missing project (`ProjectNotFoundException` → 404).
- `TaskService` first resolves the project through the same owner-scoped lookup, then uses project-scoped
  task/state methods (`findByProjectIdAndId`, `findAllForProject`, `findAllForProjectState`,
  `nextPosition`, etc.). A task, state, or board belonging to another owner's project is indistinguishable
  from a missing one → 404. There is no global task/state lookup and no path around the project check.
- Project list counts use `TaskRepository.countByProjectForOwner(ownerId)`; `listProjects` returns only the
  current user's projects. `GET /api/v1/projects`, `GET /api/v1/projects/{p}`,
  `GET /api/v1/projects/{p}/board`, all task routes, and every page route are owner-scoped; deletion is
  owner-scoped too (tasks, workflow states, then project inside one transaction).
- Tasks inherit ownership through their project and have no `owner_id`. `ownerId` never appears in a request
  DTO and cannot be changed through the API or pages. `projects.owner_id` is immutable to users; only the
  one-time legacy-account adoption in the initial-admin bootstrap (ADR-0025) reassigns it.
- `ADMIN` is an account-management role, not a data super-user. `/admin/users` manages account listing,
  status, and role; admin controllers/services never call project or task services for another account.
  Admin board access is subject to the same owner scoping. `/api/v1/users` remains a global read-only
  `{id, username}` directory for ticket pickers and exposes no credentials or account mutation.
- Project prefix uniqueness remains global across all projects (the prefix is immutable and part of every
  ticket key), so creation checks `existsByProjectPrefix` before saving; owner isolation does not hide a
  duplicate-prefix conflict.
- The legacy local-user projects are transferred to the first admin during initial-admin provisioning
  (`ProjectRepository.reassignOwner`) so no UI/API path can reassign ownership afterwards.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Leave listing global and filter only detail routes | Leaks other users' project names/counts and violates "only see their own projects" |
| Return `403 Forbidden` for cross-owner ids | Reveals that another account owns the id; requirement and ADR-0015 specify missing/404 semantics |
| Give `ADMIN` access to all boards for support | Issue #6 scopes admins to account management; support access would need an audited feature and decision |
| Add `owner_id` to tasks too | Duplicates ownership and risks drift from the project; tasks inherit through `projectId` |
| Scope task lookups by owner id directly in JPQL | Still requires project scoping for workflow-state and board correctness; resolving the owner-scoped project first keeps one rule |
| Hide duplicate project prefixes per owner (owner-local prefixes) | Changes the existing global ticket-key uniqueness contract; out of scope for issue #6 |
| Keep `ProjectRepository.findById` for services | Easy to accidentally call in a new method and leaks cross-owner rows; remove unscoped service-facing methods |

## Consequences

**Positive**

- Every service path for projects, boards, tasks, and workflow states is owner-scoped; cross-owner access is
  consistently 404 on both pages and API.
- Admin privileges cannot be used to browse or alter another user's board.
- Ownership remains a single `projects.owner_id` column; tasks inherit it with no schema duplication.
- Repository and service tests can prove isolation with two account fixtures; existing project-scoped task
  rules ([ADR-0007](ADR-0007-project-owns-board.md), [ADR-0019](ADR-0019-per-project-workflow-states.md))
  compose naturally.

**Negative / costs**

- All project queries and tests must supply an owner id; `ProjectRepository` no longer exposes a simple
  unscoped `findById` to services, making some administrative/manual queries harder (intentionally).
- Page tests and service tests need an authenticated principal/current user mock; MockMvc slices disable
  security filters and full-stack tests authenticate with real accounts.
- Prefix uniqueness remains global, so one user choosing a prefix blocks another user's choice; this is a
  deliberate existing contract, not a leak of project data beyond the 409 conflict.
- Legacy projects owned by a disabled `'!'` account are unreachable unless adopted by the first admin
  (ADR-0025) or manually reassigned by an operator.

**Neutral / follow-up**

- [ADR-0015](ADR-0015-project-ownership.md)'s ownership deferral is now implemented; update its
  implementation note and [ADR-0016](ADR-0016-single-local-user.md) is superseded by ADR-0024.
- `PLAN.md`, `AGENTS.md`, architecture docs, ERD, development guide, and skills state owner scoping and
  admin scope.
- Cross-owner behavior is covered by service tests, MockMvc/full-path REST tests, and page tests.

## Compliance

- `ProjectRepository` exposes owner-scoped reads/locks; `TaskRepository.countByProjectForOwner` supports the
  owner-scoped list; `ProjectService`/`TaskService` resolve `CurrentUserProvider`.
- `RestApiIntegrationTest` and `SecurityIntegrationTest` prove a second account sees 404 for another owner's
  project/task/board routes; service tests assert owner-scoped repository calls and missing/cross-owner
  exceptions; page tests assert 404 error views.
- Review rejects request DTO fields for `ownerId`, unscoped project/task lookups in services, or admin board
  bypasses; `./scripts/verify-architecture.sh` and `./gradlew test`/`check` are green.
