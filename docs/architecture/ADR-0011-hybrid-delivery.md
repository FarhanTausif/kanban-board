# ADR-0011: Thymeleaf UI plus JSON REST API over one core

- **Status:** accepted
- **Date:** 2026-12-01
- **Deciders:** project author

## Context

ADR-0010 removed the Thymeleaf UI on the assumption that the MVP should be API-first. That premise was wrong:
the server-rendered board is the primary product, and the goal of the earlier change was REST-shaped routes and
standard HTTP semantics, not the removal of the UI.

Two delivery surfaces are now required:

- a server-rendered HTML UI for people using the board;
- a JSON REST API for programmatic clients and future front ends.

The domain and application layers are independent of the delivery mechanism, and both surfaces need exactly the
same business operations. The question is how to add the API without duplicating the core.

Spring MVC supports both controller types in one application: `@RestController` is `@Controller` plus
`@ResponseBody`, and both are handler beans in the same `DispatcherServlet`. Coexistence is a framework
non-issue; the real risks are duplicated logic, ambiguous error handling, and boundary drift.

## Decision

We will keep the Thymeleaf UI and add a JSON REST API beside it, both calling the same 12 inbound ports:

- `adapter/in/web` — `@Controller` classes, form DTOs, `WebMapper`, `PageExceptionHandler`, templates and
  static assets. Mutations use POST-redirect-GET because HTML forms cannot send `PUT` or `DELETE`.
- `adapter/in/rest` — `@RestController` classes under `/api`, request/response DTOs, `RestMapper`,
  `RestExceptionHandler`. Full HTTP verb set, `201` + `Location`, `204`, RFC 9457 `ProblemDetail`.

The adapters never import each other. Each advice is scoped to its own controllers (`assignableTypes` for pages,
`basePackages` for the API) so a browser never receives `application/problem+json` and an API client never
receives an HTML error page.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Thymeleaf only, resource-shaped URLs | Simplest, but drops the machine-readable contract; HTML forms cannot express `PUT`/`DELETE`, so it is not REST |
| REST only, no UI | Contradicts the product requirement; the board is the primary interface |
| One `@Controller` set with `@ResponseBody` on selected methods | Mixes representations and error paths inside one adapter; hard to review and test |
| Separate Gradle modules per adapter | Stronger boundary, but premature for one small app; ArchUnit and the shell guard cover it |
| SPA calling `/api` | More moving parts; the MVP wants server-rendered pages |

## Consequences

**Positive**

- People get the board; clients get a documented JSON contract.
- Business logic exists once, in the application layer; both adapters are thin.
- Each surface has one obvious error path and its own test slice.
- The API can gain a SPA or mobile client later without touching the core.

**Negative / costs**

- Two route surfaces and two sets of web tests to maintain.
- Two mappings from the same application views: page models and response DTOs.
- Page mutations are POST (PRG), so only `/api` is a genuine REST contract; the docs must say so.
- A misconfigured advice can leak the wrong media type to the wrong client.

**Neutral / follow-up**

- `UpdateProject`, `UpdateTask`, and `MoveTask` return views so the API can answer `200`; the pages ignore it.
- The page surface has no CSRF protection because Spring Security is out of scope; revisit when auth is added.
- OpenAPI documentation covers `/api` only.
- CORS remains unconfigured because the pages are same-origin.

## Compliance

- `build.gradle` keeps both the Thymeleaf and webmvc starters; `templates/` and `static/` hold the UI.
- `adapter/in/web` contains only `@Controller` classes; `adapter/in/rest` contains only `@RestController` classes.
- `scripts/verify-architecture.sh` checks both adapters for persistence/outbound-port imports and forbids
  web↔rest imports.
- Tests cover page rendering and redirects separately from JSON status codes and `ProblemDetail`.
- Reviewers reject controllers that reach repositories, mix view names with `@ResponseBody`, or share DTOs
  between the two adapters.

## Implementation note (2026-12-02)

The decision is unchanged after [ADR-0012](ADR-0012-layered-architecture.md). Package names are now
`controller` for both surfaces (`@Controller` and `@RestController`); there are no `adapter/in/*` packages.
Because both controller styles share one package, each advice is scoped with `assignableTypes` rather than
`basePackages`.
