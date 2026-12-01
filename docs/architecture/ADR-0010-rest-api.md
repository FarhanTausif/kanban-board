# ADR-0010: JSON REST API replaces the server-rendered UI

- **Status:** superseded by [ADR-0011](ADR-0011-hybrid-delivery.md)
- **Date:** 2026-12-01
- **Deciders:** project author

## Context

The original plan exposed the board through Thymeleaf templates and POST-redirect-GET form routes. The refined
MVP is API-first: clients should consume projects, boards, and tasks as resources with standard HTTP semantics.
Keeping HTML controllers would bake presentation into the inbound adapter and force form-specific routes such as
`/projects/{id}/update` and `/projects/{id}/tasks/{id}/move`.

The domain, application, and persistence layers are independent of the delivery mechanism, so the inbound
adapter can be replaced without touching them.

## Decision

We will expose the MVP as a JSON REST API under `/api`, implemented by `@RestController` classes in
`adapter/in/rest`. Routes are resource-oriented, create returns `201` with `Location`, delete returns `204`,
and errors are RFC 9457 `ProblemDetail` (`application/problem+json`). There is no Thymeleaf, no templates, no
static UI, no redirects, and no form posts in the MVP.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Keep the Thymeleaf UI | Contradicts the API-first requirement; keeps form routes and HTML in the adapter |
| Add a REST API beside the UI | Two inbound adapters, duplicated routes, and double the web tests for the same MVP |
| Thymeleaf + HTMX | Still server-rendered HTML; not a JSON contract for other clients |
| GraphQL | More moving parts than the resource model needs; harder to map to the existing use cases |
| RPC-style JSON (`/move`, `/update`) | Verbs in URLs; ignores HTTP semantics and status codes |

## Consequences

**Positive**

- One inbound adapter with a clear, client-agnostic contract.
- Standard status codes and error media type make the API predictable.
- The web layer no longer depends on Thymeleaf or template rendering.
- Any future UI (server-rendered, SPA, mobile) consumes the same endpoints.
- `@WebMvcTest` + MockMvc can assert JSON and status codes without a browser.

**Negative / costs**

- The MVP ships no human-facing UI; a client must be built separately.
- CORS, authentication, and API versioning become explicit future work.
- JSON payloads are less accessible out of the box than server-rendered pages.
- The API contract must be documented and kept in sync (OpenAPI in Phase 6).

**Neutral / follow-up**

- `/api` is the contract for now; versioning is deferred.
- CORS is not configured until a browser client exists.
- A future server-rendered or SPA adapter can be added without changing the core.

## Compliance

- `build.gradle` has no Thymeleaf starter; `src/main/resources/templates` and `static` stay empty or absent.
- Controllers are `@RestController` and return DTOs or `ResponseEntity`, never view names.
- Create returns `201` with `Location`; delete returns `204`; errors use `ProblemDetail`.
- Tests assert status codes, JSON bodies, and `application/problem+json`; no rendering tests.
- Reviewers reject redirects, HTML responses, and verb-based paths.
