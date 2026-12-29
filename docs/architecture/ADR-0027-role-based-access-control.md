# ADR-0027: Role-based access control and project membership

- **Status:** accepted
- **Date:** 2026-12-23
- **Deciders:** project author
- **Amends:** [ADR-0021](ADR-0021-read-only-user-references.md),
  [ADR-0024](ADR-0024-spring-security-authentication.md),
  [ADR-0026](ADR-0026-strict-owner-isolation.md)

## Context

Issue #7 introduces role-based access control across projects, boards, tickets, and membership. Until now
every project was private to its owner ([ADR-0026](ADR-0026-strict-owner-isolation.md)), `ADMIN` managed
accounts only, and `UserRole` had two values (`USER`, `ADMIN`). The new requirements are:

- Three roles: `ADMIN`, `PROJECT_MANAGER`, and `USER`.
- Only `ADMIN` and `PROJECT_MANAGER` may create, update, or delete projects.
- Regular users can work with projects that are accessible to them but cannot modify or delete those projects.
- Users can create, update, and delete their own tickets; a `USER` cannot update, delete, move, or reorder
  tickets created by others (`403`).
- Authorization is enforced at the service layer regardless of what the UI renders.
- Inaccessible projects and tickets behave as missing (`404`); accessible resources on which the caller may not
  act return `403`.

The existing schema has no way to share a project with another account besides ownership, and services resolve
projects only through owner-scoped repository methods. Roles also need to supply a third `users.role` value,
and the last-active-admin guardrail must continue to count only `ADMIN` accounts.

## Decision

We will add the `PROJECT_MANAGER` role and explicit project membership, and centralize the authorization
rules in a package-private `ProjectAccessPolicy` used by every project, ticket, and membership service:

- **Roles.** `UserRole` becomes `USER`, `PROJECT_MANAGER`, `ADMIN`; `V9` widens the `users.role` check
  constraint to include `'PROJECT_MANAGER'`. `CurrentUserProvider` exposes `currentUserRole()`. Registration
  still creates enabled `USER` accounts; admins can change roles between the three values through
  `/admin/users` (page-only). The self/last-active-`ADMIN` guardrails continue to key off `ADMIN`.
- **Project access.** A project is accessible to its owner (`projects.owner_id`), its explicit members in
  the new `project_members` table, and global `ADMIN` accounts. Ownership stays required and immutable;
  membership adds access for non-owners without changing ownership or ticket relationships.
- **Membership storage.** `V9` creates `project_members(id UUID PK, project_id UUID NOT NULL FK projects,
  user_id UUID NOT NULL FK users, created_at TIMESTAMPTZ NOT NULL)` with a unique `(project_id, user_id)`
  constraint and an index on `user_id`. `model.ProjectMember` maps it; `ProjectMemberRepository` exposes
  project-scoped lookups, existence checks, ordered listing, and `deleteByProjectId`. Project deletion deletes
  tasks, workflow states, project members, then the project in one transaction; the foreign keys remain
  `ON DELETE RESTRICT`.
- **Central access policy.** `ProjectAccessPolicy` holds:
  - `requireCanCreateProject` — `ADMIN` or `PROJECT_MANAGER`, otherwise `ForbiddenOperationException` (403).
  - `requireCanManageProject` — `ADMIN` or `PROJECT_MANAGER` on an accessible project, otherwise 403; a
    `PROJECT_MANAGER` must still be the owner or an explicit member to manage a project.
  - `requireAccessibleProject` / `lockAccessibleProject` — `ADMIN` uses the global `findById` /
    `findByIdForUpdate`; every other account uses `findAccessibleByUser` /
    `findAccessibleByUserForUpdate`, which match the owner or an explicit membership row. A missing or
    inaccessible project throws `ProjectNotFoundException` (404) and is never locked.
  - `requireCanModifyTicket` — `ADMIN` and `PROJECT_MANAGER` may modify any ticket in an accessible project;
    a `USER` may modify only tickets whose `reporterId` equals the current account, otherwise
    `ForbiddenOperationException` (403). This applies to update, delete, move, and reorder.
  - `canManageMembers` / `requireCanManageMembers` — the project owner (regardless of role), any `ADMIN`, and
    any `PROJECT_MANAGER` with project access may add/remove members. Regular members may not (403).
- **Project rules.** `ProjectService.createProject` is role-gated. `getProject`, `updateProject`,
  `deleteProject` resolve through the access policy: inaccessible → 404; a `USER` with access to an existing
  project gets 403 for update/delete. `listProjects` returns every project for `ADMIN`, otherwise only
  accessible projects (owned or member), ordered by `LOWER(name), name`; task counts use one
  `TaskRepository.countByProjectIds(projectIds)` grouped query.
- **Ticket rules.** Every task read/update/delete/move/reorder/create resolves the accessible project first
  (404 if inaccessible), locks the accessible project row for create/move/reorder, and applies
  `requireCanModifyTicket` for mutations. Any account with access to a project (owner, member, admin, project
  manager) may create, read, list, and view tickets. Ticket reporter stays resolved from
  `CurrentUserProvider` and immutable; `USER` ticket mutations require the current account to be the
  reporter, while `ADMIN`/`PROJECT_MANAGER` may modify any ticket in a project they can access.
- **Membership service and API.** `ProjectMemberService` implements list (accessible project), can-manage flag,
  addable-user listing (active directory accounts excluding the owner and current members; manager-only),
  add, and remove. Membership routes are nested under the accessible project:
  - `GET /api/v1/projects/{p}/members` → `ProjectMemberResponse[]` (accessible project).
  - `POST /api/v1/projects/{p}/members` with `{ "userId": "<uuid>" }` → `201` + `Location`
    `/api/v1/projects/{p}/members/{userId}` + `{ "id": "<memberRowId>" }`. Adding the owner, a duplicate
    member, a missing user, or a non-member user is validation failure `400`.
  - `DELETE /api/v1/projects/{p}/members/{userId}` → `204`; missing membership row →
    `ProjectMemberNotFoundException` → 404.
  - `ProjectMemberResponse(id, projectId, userId, username, createdAt)` is the only member JSON shape; it
    exposes only the account id and username, never credentials.
- **Page rules.** The board shows a Members modal when the signed-in account can access the project; Add and
  Remove controls appear only for callers who can manage members. Create/edit/delete project controls and
  the board's in-place **Edit workflow** action render only for `ADMIN` and `PROJECT_MANAGER`. Task
  move/reorder/edit/delete controls and drag handles render only when the ticket is modifiable by the current
  account (`ADMIN`/`PROJECT_MANAGER`, or the ticket's reporter); non-modifiable cards render read-only with a
  notice and `draggable="false"`. These visibility rules are presentation only; the service layer enforces the
  same rules.
- **Errors.** `ForbiddenOperationException` maps to `403` `ProblemDetail`
  (`https://kanban.example/errors/forbidden`) on `/api/v1` and to `error/403` on page routes.
  `ProjectMemberNotFoundException` and inaccessible projects map to `404` (`.../not-found`); a missing or
  inaccessible project on membership routes never reveals its existence.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Treat `owner_id` as the only access grant and make admins the only other role | Does not satisfy "regular users work on accessible projects" or project managers; no way to share a board |
| Give every `ADMIN`/`PROJECT_MANAGER` global access including project managers | Project managers should manage projects they own or are members of, not every board; only `ADMIN` receives global access |
| Implicit project access for all users | Leaks boards and tickets across accounts; membership must be an explicit grant |
| Use a `project_members.role` column (OWNER/MANAGER/MEMBER) | Requirements distinguish global account roles and ticket reporter ownership; membership is a grant, not a per-project role hierarchy |
| Authorize in controllers/templates only | Requirement explicitly mandates service-layer enforcement; templates hide controls as a UX aid, not as security |
| Return `403` for inaccessible projects | Reveals existence of another account's project; requirement and ADR-0026 specify missing/404 semantics |
| Let `USER` members delete tickets they did not report | Requirement says tickets are owned by their creator; only admins/project managers act on others' tickets |
| Add an `owner_id` column to `project_members` | Duplicates ownership already in `projects.owner_id`; owner access is derived, not a membership row |
| Soft-remove or cascade-delete membership with the user | Accounts are never hard-deleted; membership rows are deleted explicitly with the project or through remove-member |

## Consequences

**Positive**

- Authorization for projects, tickets, and membership is centralized in one policy shared by all services;
  controllers and templates cannot drift from the rules.
- Regular users can collaborate on explicitly shared projects while remaining unable to alter project
  structure or other users' tickets.
- Inaccessible resources remain indistinguishable from missing ones on both pages and API, while forbidden
  actions on accessible resources are consistently `403`.
- `ADMIN` gains global project/ticket/member access as a support role while still managing accounts through
  page-only `/admin/users`.
- Membership is a small, project-scoped table with referential integrity and a uniqueness guarantee.

**Negative / costs**

- `V9` alters the `users.role` check constraint and adds a fourth entity/table; existing local databases must
  migrate and any role checks must use the three values.
- Every project-scoped service call now consults the access policy (owner/member/subquery or admin branch),
  adding a repository read or subquery to each operation; counts use a new grouped query for accessible
  project sets.
- `ADMIN` is no longer restricted to account management; this deliberately amends ADR-0026 and must be
  reflected in docs, tests, and support expectations.
- Page tests and full-context tests need role-aware principals and seeded `PROJECT_MANAGER` accounts for
  project lifecycle scenarios.
- Project deletion must remove `project_members` rows before the project; cross-owner/access tests need
  membership fixtures.

**Neutral / follow-up**

- `docs/architecture/ADR-0026-strict-owner-isolation.md`, `AGENTS.md`, `PLAN.md`, architecture README, ERD,
  development/DoD guides, and skills describe the role/membership model.
- No REST account/admin endpoints are added; member management is the only new `/api/v1` resource family.
- Role/membership behavior is covered by `ProjectServiceTest`, `TaskServiceTest`, `ProjectMemberServiceTest`,
  controller slice tests, `RestApiIntegrationTest`, `SecurityIntegrationTest`, and repository tests including
  `V9` constraints.

## Compliance

- `ProjectAccessPolicy` is the only place project/ticket/membership authorization decisions are made;
  services call it and never read roles or `SecurityContextHolder` directly.
- `V9__add_project_manager_role_and_project_members.sql` and `model.ProjectMember`,
  `ProjectMemberRepository`, and `ProjectMemberService` implement membership; Flyway `validate` passes and
  schema tests cover unique/FK constraints.
- Service tests cover role gates, accessible/inaccessible resolution, admin global access, owner/member
  checks, and reporter ownership; full-context/REST tests cover 403 vs 404, member add/remove, and ticket
  ownership; page tests cover role-gated controls, read-only cards, and the members modal.
- Review rejects request DTO fields for roles/owner/reporter, controller-side authorization, unscoped
  project/task lookups, or UI-only gating; `./scripts/verify-architecture.sh` and `./gradlew check` are green.
