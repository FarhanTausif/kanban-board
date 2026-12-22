# ADR-0022: Evolve `/api/v1` in place before the first release

- **Status:** accepted
- **Date:** 2026-12-15
- **Deciders:** project author

## Context

[ADR-0018](ADR-0018-api-url-versioning.md) adopted URL versioning and committed to a strict rule: additive
changes stay in `v1`, and any breaking change introduces `/api/v2` beside `/api/v1`. That rule is right for a
published contract. It is expensive for a contract that has never shipped.

Issue #5 changes the JSON surface in ways ADR-0018 would call breaking:

- `TaskResponse.state` (an enum name) becomes `stateId` plus `stateName`, and the `state` move payload becomes a
  state id.
- `BoardResponse.columns` changes from an object keyed by enum name to an ordered list of columns, because
  columns are now per-project rows with names and positions.
- `ProjectResponse` gains `projectPrefix` and an ordered `workflowStates` collection.
- New endpoints appear: `GET /api/v1/users`, and state management through project create/update.

There is no released client, no published OpenAPI document (phase 5 has not started), and no external consumer.
The only clients are the MockMvc tests, the Thymeleaf pages, and the development `curl` script in the
development guide. Maintaining `/api/v1` and a parallel `/api/v2` today would mean supporting an old shape that
nothing consumes, for as long as the MVP lasts.

## Decision

We will evolve `/api/v1` in place until the first release, and apply the strict ADR-0018 rule from that release
onward:

- Before the first release, a breaking change may modify `/api/v1` directly. The change set must still document
  the new contract, update every test and doc reference in the same phase, and record the change in this ADR
  list or a follow-up note.
- From the first release onward, ADR-0018 applies unchanged: additive changes stay in `v1`; a breaking change
  adds `/api/v2` beside it and both are served until `v1` is retired.
- The first release is defined as the first tagged version that is published for use outside this repository
  (the MVP release), not any internal demo or local run.
- Page routes remain unversioned and are unaffected.
- The HTTP error surface gains a documented `409 Conflict` for "state still contains tasks" and for other
  in-use conflicts, alongside the existing `400`/`404`/`415`; it is part of the `v1` error catalog.
- New endpoints in this phase (`GET /api/v1/users`, workflow state management through the project resource) are
  additive and would be allowed under ADR-0018 anyway.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Create `/api/v2` now for the state and board changes | Doubles routes, DTOs, tests, and docs for a contract no client has ever used; the old shape would need maintainers |
| Keep `state` as a string and add `stateId` beside it | Two sources of truth, ambiguous on rename, and the board still needs an ordered column list; it is a compatibility adapter with no consumer |
| Make the change additive by adding a new board endpoint and keeping the old one | Same duplication problem with a longer name; the old endpoint is only called by tests |
| Publish the current contract as `v1` and start a `v2` immediately | Ceremony; there is nothing to protect yet |
| Keep ADR-0018 verbatim and treat this phase as a breaking release | Would block the feature on a release process the project does not have yet |

## Consequences

**Positive**

- The MVP keeps one honest contract instead of two half-used ones.
- Tests, docs, and the future OpenAPI document describe exactly the running API.
- The project still gets the benefit of ADR-0018 from the first release onward, when compatibility actually
  costs something.
- `409` gives clients a real signal for in-use states instead of a misleading `400` or `404`.

**Negative / costs**

- Anyone who copied `curl` output from an earlier commit sees a different body; the repository has no such
  external consumer, but the historical docs are now dated.
- The pre-release rule depends on discipline: a breaking change must be recorded and every surface updated in
  the same phase. Nothing mechanical enforces "before first release".
- A future contributor may over-apply the exception after the first release; the definition of "first release"
  must be checked, not assumed.

**Neutral / follow-up**

- This record supersedes [ADR-0018](ADR-0018-api-url-versioning.md) only for the pre-release window; the
  versioned-path decision, the `/api/v1` base path, and the "URL only, never a header" rule all remain.
- `PLAN.md` §9 and §6, `AGENTS.md`, the rest-api skill, and the development guide record the `409` catalog entry
  and the state-id contract.
- Phase 5 (`docs/api/openapi.yaml`) documents the post-change `v1` contract and the `409` response.

## Compliance

- Review check: every controller, MockMvc test, and development-guide `curl` example uses the new `v1` shapes in
  the same phase as the behavior change; `grep` for `state` in `docs/api` must not describe the enum contract.
- `RestExceptionHandler` gains a `409` mapping for the in-use-state conflict, with a `ProblemDetail` `type` of
  `https://kanban.example/errors/conflict`.
- ADR-0018 is marked superseded by this record with a note that only the pre-release clause changed.
- The release checklist (future) verifies that ADR-0018's strict rule is back in force after tagging.

## Implementation note (2026-12-18)

[ADR-0024](ADR-0024-spring-security-authentication.md) and
[ADR-0026](ADR-0026-strict-owner-isolation.md) change `v1` behavior in place before the first release: every
`/api/v1/**` route now requires an authenticated session (unauthenticated → `401 application/problem+json`),
denied/CSRF-invalid requests → `403`, and projects/tasks/boards are owner-scoped (cross-owner ids → `404`).
Mutating API calls require the `XSRF-TOKEN` cookie echoed as `X-XSRF-TOKEN`. Account management is out of
scope for `/api/v1` (page-only when delivered in #10); `GET /api/v1/users` is unchanged as the read-only
`{id, username}` directory.
The error catalog now includes the security `401`/`403` ProblemDetail responses alongside the existing
`400`/`404`/`409`/`415` entries.
