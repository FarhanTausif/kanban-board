# ADR-0015: Projects belong to a user

- **Status:** accepted
- **Date:** 2026-12-03
- **Deciders:** project author

## Context

[ADR-0014](ADR-0014-users-table-ahead-of-spring-security.md) added the `users` table but deliberately left it
unlinked, deferring project/task ownership. That leaves the schema unable to answer the basic product
question: whose board is this? In a Kanban board, one user can have zero, one, or many projects, and a project
is not shared between users.

The project had no application code when this decision was written, so no `projects` rows exist. This is the
cheapest moment to model ownership; adding a nullable column now and tightening it later would require a
back-fill and a second migration. Spring Security is still out of MVP scope, so only the schema relationship
is decided here, not authentication or authorization behavior.

## Decision

We will model a one-to-many ownership relationship from users to projects:

- `projects.owner_id UUID NOT NULL` references `users(id)` with `ON DELETE RESTRICT`.
- Add `idx_projects_owner_id` for owner-scoped lookups.
- A user may own zero or many projects; every project has exactly one owner.
- Tasks inherit ownership through their project. `tasks` gets **no** `owner_id`, so task and project
  ownership cannot drift apart.
- Ownership is recorded by the schema now; authorization behavior is deferred. Until Spring Security is
  wired, the API and UI still operate on all projects, and the single-user MVP is unchanged.
- When security lands, the authenticated principal supplies the owner on project creation, project list/get
  operations become owner-scoped, and another user's project is reported as missing (404). The service layer,
  not the request DTO, resolves the owner; a client can never set `owner_id` in a request body.
- `ON DELETE RESTRICT` is deliberate: a user with projects cannot be deleted until those projects are
  explicitly deleted or reassigned.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Keep `owner_id` nullable until security lands | The relationship would be optional and ambiguous; enabling auth then needs a back-fill plus `SET NOT NULL` |
| Add `owner_id` to both projects and tasks | Duplicates the same fact in two rows; the task owner could disagree with its project owner |
| A `project_members` join table | Supports shared boards, which the product does not have; more schema and scoping complexity |
| `ON DELETE CASCADE` from users to projects | Deleting a user would silently delete every project and task; unacceptable for a board product |
| Enforce owner scoping in this change set | Requires Spring Security, authentication, and a security phase that is not in the MVP; the schema decision must not smuggle in behavior |

## Consequences

**Positive**

- The ERD and database now express the real cardinality: a user owns zero or many projects.
- Ownership is enforced at the lowest layer, so an unowned project cannot be inserted.
- Tasks stay single-parented; deleting a project still deletes its tasks explicitly in the service.
- No back-fill migration is needed later because the table starts empty.

**Negative / costs**

- A project cannot be created until an owner user exists; local development will need one user row before the
  first project is created (a dev seed can be added with the project-creation code).
- Deleting a user is blocked while they own projects; the future user-management flow must delete or reassign.
- The MVP still shows all projects until security lands, so the schema is stricter than the running app.

**Neutral / follow-up**

- The security phase must define: owner scoping for `listProjects`/`getProject`/`getBoard`, cross-owner 404,
  owner assignment on create, and whether users can be reassigned projects.
- A dev seed migration or local bootstrap user is needed before the first project can be created in a fresh
  database.
- Update ADR-0014's ownership deferral; the rest of that ADR (the `users` columns) still stands.

## Compliance

- Schema: `src/main/resources/db/migration/V3__add_project_owner.sql`; `V1` and `V2` are never edited.
- `docs/architecture/ERD.md` shows `USERS ||--o{ PROJECTS` and `projects.owner_id`.
- Persistence tests must create a user before creating a project; service tests mock the repositories.
- Review rejects `owner_id` on `tasks`, nullable project owners, or request DTOs that accept an owner id.

## Implementation note (2026-12-15)

[ADR-0021](ADR-0021-read-only-user-references.md) adds three `users` references on `tasks` for ticket roles:
`reporter_id` (`NOT NULL`), `assignee_id`, and `tester_id`, all `ON DELETE RESTRICT`. These are task-to-user
relationships, not a second ownership path: `projects.owner_id` remains the only ownership column, tasks still
inherit ownership through their project, and owner-scoped queries stay security-phase work.

## Implementation note (2026-12-18)

The ownership deferral is implemented by [ADR-0026](ADR-0026-strict-owner-isolation.md): every project,
board, task, and workflow-state operation is owner-scoped through `CurrentUserProvider`, and cross-owner ids
behave as missing (404) on pages and API. `ADMIN` is reserved for account management (#10) and does not
bypass board isolation.
[ADR-0024](ADR-0024-spring-security-authentication.md) supplies the authenticated principal (superseding
[ADR-0016](ADR-0016-single-local-user.md)), and [ADR-0025](ADR-0025-initial-admin-bootstrap.md) transfers
legacy local-account projects to the first admin once during initial provisioning.

