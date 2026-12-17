# ADR-0018: Version the JSON API in the URL

- **Status:** superseded by [ADR-0022](ADR-0022-pre-release-api-evolution.md) for the pre-release window only
- **Date:** 2026-12-10
- **Deciders:** project author

## Context

The JSON surface shipped unversioned under `/api`, and `PLAN.md` recorded versioning as deferred: "`/api` is
the MVP contract for now", with "API versioning" listed as out of scope. A review of the REST API pull request
asked for a versioned base path such as `/api/v1` on every endpoint.

The forces are asymmetric. Adding a prefix before any client exists costs a mechanical rename. Adding it after
clients depend on `/api` costs either a breaking rollout or a compatibility alias that has to be maintained
forever. The project also promises additive evolution: the board, tasks, and projects will keep growing
(security-phase owner scoping, phase 5 documentation), and at least one of those changes is likely to break the
response shape eventually.

## Decision

We will serve the JSON API under `/api/v1`. Thymeleaf page routes stay unversioned. Additive changes (new
fields, new endpoints) are made inside `v1`; a breaking change introduces `/api/v2` and both versions are served
side by side until `v1` is retired. Versioning is carried in the URL only — never in a header, query parameter,
or content type.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Keep `/api` and rely on additive-only changes forever | Cheapest today, but the first unavoidable breaking change would force a breaking rollout or an after-the-fact alias |
| Media-type versioning (`Accept: application/vnd.kanban.v2+json`) | Invisible in logs, curl, and browser history; needs custom routing and hurts caching for a single-client MVP |
| Query-parameter versioning (`?version=1`) | Pollutes resource identity and cache keys, and is less resource-oriented than a path segment |
| Version the Thymeleaf pages too | Pages are HTML rendered for people, not a client contract; they can change without a version bump, and versioning them adds routing noise with no benefit |
| Introduce the prefix only when `v2` ships | Same retrofit cost, delayed; the prefix is free now and makes the first breaking change additive |

## Consequences

**Positive**

- The first breaking change becomes additive: `/api/v2` can live beside `/api/v1`.
- `Location` headers and `ProblemDetail.instance` already derive from the request URI, so they carry the version
  without extra code.
- Tests, docs, and the phase 5 OpenAPI spec all pin a contract that can evolve without ambiguity.

**Negative / costs**

- Every route, MockMvc path, curl example, and doc reference carries the prefix.
- There is no "latest" alias; clients must name a version, which is deliberate.
- The historical text in ADR-0011/0012 and the phase notes that describe `/api` becomes dated; those files are
  left as records of their time.

**Neutral / follow-up**

- `PLAN.md` §9 gains a versioning decision row and §12 drops "API versioning" from the out-of-scope list.
- `AGENTS.md`, the architecture overview, the development guide, the definition of done, and the rest-api,
  project-board, testing, spring-boot, thymeleaf, and layered-architecture skills are aligned to `/api/v1`.
- Phase 5 (`docs/api/openapi.yaml`) documents `v1` only.

## Compliance

- The three `@RestController` mappings are `/api/v1/...`; MockMvc slice and full-path tests assert `/api/v1`
  paths, `Location` values, and `instance` values.
- A review check: `grep -rn '/api'` over `src/` and the live docs/skills must only hit `/api/v1`; this ADR and the
  accepted ADRs that predate it are exempt because they describe the previous contract.
- The architecture guard needs no change; it does not inspect request paths.

## Superseded for the pre-release window (2026-12-15)

[ADR-0022](ADR-0022-pre-release-api-evolution.md) relaxes one clause of this record: while no release exists,
breaking changes may be made to `/api/v1` in place. Everything else still stands — the `/api/v1` base path, URL
(not header) versioning, and the strict "add `/api/v2` for a breaking change" rule from the first release
onward.

