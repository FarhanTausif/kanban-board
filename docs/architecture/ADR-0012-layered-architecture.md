# ADR-0012: Spring Boot Layered Architecture

- **Status:** accepted
- **Date:** 2026-12-02
- **Deciders:** project author
- **Supersedes:** ADR-0001, ADR-0004, ADR-0005

## Context

The project started as a Clean Architecture / Ports & Adapters exercise (ADR-0001). That shape added inbound
ports, outbound ports, commands, view models, persistence entities, mappers, decorators, and a composition
root. For a small single-user Kanban board with one database and one HTTP framework, the indirection cost
outweighed its benefit, and it hid the Spring mechanisms the project is meant to teach: component scanning,
constructor injection, proxy-based transactions, MVC handler mapping, and Spring Data repository proxies.

The project is a learning vehicle. The next step is to learn standard Spring Boot idioms by building the same
feature set with fewer layers, while keeping the useful boundary rules: controllers do not touch repositories,
services own transactions, entities do not leak to HTTP, and every task operation is project-scoped.

## Decision

Organize the code into seven packages under `com.example.kanban`:

| Package | Responsibility |
| --- | --- |
| `model` | JPA entities and enums (`Project`, `Task`, `Priority`, `WorkflowState`); no business logic |
| `repository` | Spring Data JPA interfaces and JPQL; the only code that queries the database |
| `service` | Business operations (`ProjectService`, `TaskService`), transaction boundaries, entity ↔ DTO mapping |
| `dto` | Request/response records and page form records; the HTTP boundary vocabulary |
| `controller` | `@Controller` pages, `@RestController` JSON, and the two scoped exception advices |
| `exception` | Expected application exceptions (`ProjectNotFoundException`, `TaskNotFoundException`) |
| `config` | Bean wiring that is not a stereotype (the `Clock` bean) |

Dependencies point inward:

```
config → model, repository, service, dto, exception, controller
controller → service, dto, exception
service → model, repository, dto, exception
repository → model
dto → model (enums only)
exception → (nothing)
model → (nothing)
```

Specific rules:

- **JPA entities are the model.** There is no separate domain entity or persistence mapper.
- **Services own the transaction boundary.** Mutations use `@Transactional`; queries use
  `@Transactional(readOnly = true)`. Controllers are never transactional.
- **Services accept request DTOs and return response DTOs.** Entities never leave the service layer, so
  controllers cannot trigger lazy loading and the HTTP contract stays explicit.
- **Controllers are thin.** They bind and validate HTTP input, call one service method, then render a view or
  a JSON body. They never import repositories or JPA entities.
- **Two controller styles share `controller`.** `@Controller` renders Thymeleaf pages with POST-redirect-GET;
  `@RestController` serves JSON under `/api`.
- **Advices are scoped with `assignableTypes`.** Because both controller styles share a package, `basePackages`
  cannot distinguish them; the page advice returns error views and the REST advice returns `ProblemDetail`.
- **Constructor injection only.** See ADR-0013.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Keep Clean Architecture / Ports & Adapters | More indirection than this CRUD/board domain needs; obscures the Spring internals the project is learning |
| Rich domain entities with business methods | JPA entities become hard to test and mix persistence state with workflow rules; services keep the rules explicit |
| Separate JPA entity + domain model | Duplicate fields and mappers for no second persistence target (supersedes ADR-0004) |
| Package by feature | Hides the layer contract this project is explicitly teaching; revisit if the feature set grows |
| Controllers return entities | Leaks persistence state, risks lazy-loading errors, and couples the JSON contract to the schema |

## Consequences

**Positive**

- Fewer types and less mapping boilerplate; the request flow is easy to follow in one direction.
- Standard Spring Boot idioms: stereotype annotations, constructor injection, `@Transactional` services,
  Spring Data repositories, MVC advices.
- Entities stay inside `model`/`repository`/`service`; controllers work with DTOs.
- The architecture guard can mechanically enforce most of the dependency rule.

**Negative / costs**

- The service layer depends on Spring Data repository interfaces and Spring's transaction annotations.
- The model is coupled to JPA/Jakarta annotations; it is not a framework-free domain.
- A service method that returns a DTO must map inside the transaction; forgetting this can still cause lazy
  loading problems if an association is added later.
- Package boundaries are conventions enforced by a shell guard and review, not by the compiler.

**Neutral / follow-up**

- Optimistic locking remains deferred; add a `version` column and an ADR if concurrency becomes real.
- If a second delivery surface (SPA, mobile) or a second database appears, revisit the layer contract before
  adding abstraction.
- Keep `scripts/verify-architecture.sh` and the layered-architecture skill in sync with this ADR.

## Compliance

- `scripts/verify-architecture.sh` checks forbidden imports for every layer, `@Autowired` in `src/main`,
  JPA annotations outside `model`, `@Transactional` outside `service`/`repository`, `th:utext`, and unsafe
  `ddl-auto` values.
- `AGENTS.md`, `PLAN.md`, `docs/architecture/README.md`, and `.opencode/skills/layered-architecture/SKILL.md`
  describe the same package map and dependency matrix.
- Review rejects controllers that import repositories or entities, services that import MVC/Jackson/Thymeleaf,
  and any unscoped task lookup.
