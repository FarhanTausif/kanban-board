# Kanban Board — Agent Guide

Multi-project Kanban board with a server-rendered Thymeleaf UI and a JSON REST API: every project has its own
board with four workflow states (Backlog, In Progress, Review, Done). Built as a Spring Boot Layered
Architecture application.

**Stack:** Java 25 LTS · Spring Boot 4.0.10 · Gradle 9.9.2 · PostgreSQL 18 · Spring Data JPA / Hibernate 7 ·
JPQL · Flyway · Spring MVC (Thymeleaf + REST/JSON) · Bootstrap 5 · RFC 9457 `ProblemDetail` · JUnit 5 ·
Mockito · Testcontainers (optional, Docker required).

## Status

| Phase | State | Notes |
| --- | --- | --- |
| 0 — Environment | ✅ done | Java 25.0.5.1, Gradle 9.9.2, Boot 4.0.10, PostgreSQL 18.6, Flyway history created |
| 1 — Foundation & architecture | ✅ done | PR #1: build, datasource, layered packages, ADR-0012/0013/0014/0015/0016, ERD, V1–V3 schema, architecture guard |
| 2 — Backend | ✅ done | `Project`/`Task` model, repositories + JPQL, services, DTOs, local user provider, tests |
| 3 — Web UI | ✅ done | Thymeleaf page controllers, form DTOs, templates + fragments, vendored Bootstrap 5.3.9, scoped page `@ControllerAdvice`, 24 MockMvc page tests |
| 4 — REST API | ✅ done | `/api/v1` JSON controllers, 4 request DTOs, scoped `RestExceptionHandler`, 24 slice tests + 2 full-path tests; shipped before phase 3 |
| 5 — API contract | ⬜ not started | OpenAPI spec, example payloads, error catalog |
| 6 — Quality | ⬜ not started | Full test pyramid, ADRs, docs |

## Commands

| Task | Command |
| --- | --- |
| Run tests | `./gradlew test` |
| Full check | `./gradlew check` |
| Run the app | `./gradlew bootRun` |
| Create local DB/role | `./scripts/dev-db.sh` |
| Guard the dependency rule | `./scripts/verify-architecture.sh` |
| Testcontainers tests (Docker) | `./gradlew integrationTest` |

There is no Docker/Podman on this machine right now. Testcontainers tests are tagged `testcontainers` and are
excluded from `./gradlew test`.

## Architecture law (Layered)

Spring Boot layered packages under `com.example.kanban`:

```
controller ──> service ──> repository ──> model ──> database
     │             │            │
     └──> dto <────┘            └──> model
config ──> wiring for every layer (Clock, etc.)
exception <── thrown by services, mapped by controllers
```

`controller`, `service`, `repository`, `model`, `dto`, `exception`, and `config` are the only layers.
The board is a projection of a project's tasks; there is no `board` table or entity.

Dependencies point inward. Forbidden cells are marked:

| From \ To | Model | Repository | Service | DTO | Exception | Controller | Config |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Model | — | forbidden | forbidden | forbidden | forbidden | forbidden | forbidden |
| Repository | allowed | — | forbidden | forbidden | forbidden | forbidden | forbidden |
| Service | allowed | allowed | — | allowed | allowed | forbidden | forbidden |
| DTO | allowed (enums) | forbidden | forbidden | — | forbidden | forbidden | forbidden |
| Exception | forbidden | forbidden | forbidden | forbidden | — | forbidden | forbidden |
| Controller | allowed (enums) | forbidden | allowed | allowed | allowed | — | forbidden |
| Config | allowed | allowed | allowed | allowed | allowed | allowed | — |

Rules:

1. Controllers never call repositories directly; they go through services.
2. Services never import Spring MVC, Jackson, Thymeleaf, or controller classes.
3. Model (JPA entities) never contain Spring MVC/Thymeleaf annotations; only JPA/Jakarta annotations.
4. DTOs never become entities. Services map entities ↔ DTOs; entities never leave the service layer.
5. Persistence mapping happens only in `repository` and `model`.
6. Every business operation is a service method; controllers delegate to services.
7. All database access goes through Spring Data repositories.
8. Source dependencies must point inward; `scripts/verify-architecture.sh` enforces the mechanical part.
9. Every project belongs to exactly one user (`projects.owner_id`); a user may own zero or many projects.
   Tasks inherit ownership through their project and have no `owner_id`.
10. Every task belongs to exactly one project; task access is project-scoped, never global.
11. A task from another project is reported as missing (404), never fetched or modified.
12. Positions are scoped to `(project, state)`; priority never participates in ordering.
13. Page controllers and REST controllers live in the same `controller` package; they share services and DTOs
    but never import each other. Error advices are scoped with `assignableTypes`, not `basePackages`, because
    both controller styles share the package.

## Non-negotiables

- **Base package:** `com.example.kanban`.
- **Layered packages:** `config`, `controller`, `dto`, `exception`, `model`, `repository`, `service`.
  Each package keeps its `package-info.java`.
- **Model (JPA entities):** `@Entity`, `@Table`, `@Id`, `@Column`, `@Enumerated(EnumType.STRING)` are allowed
  only in `model`. Entities contain no business logic; they are data carriers.
- **No Lombok anywhere;** use records for DTOs and explicit code for entity classes.
- **Services:** `@Service` with constructor injection. **Do not use `@Autowired` in `src/main`** on fields,
  setters, or constructors — rely on Spring's constructor-based dependency injection (a single constructor is
  autowired by default). Test classes may use `@Autowired` only for MockMvc, or constructor injection with
  `@TestConstructor`.
- **Transactions:** `@Transactional` on service methods that mutate or perform more than one repository read;
  use `readOnly = true` for multi-read queries. A single repository read (`findById`, `findAll`, scoped
  lookups) needs no service annotation because Spring Data's repository method is already read-only
  transactional. No `TransactionTemplate` decorators, no transactions on controllers.
- **DTO boundary:** services accept request DTOs and return response DTOs. Controllers never import or return
  JPA entities; page model attributes and JSON bodies contain DTOs only.
- **Schema:** Flyway only. `ddl-auto: validate`; never `create`, `create-drop`, or `update`. Never edit an
  applied migration — add a new one.
- **Users:** the `users` table exists in V2 as Spring Security groundwork (ADR-0014). Do not add Spring
  Security, login, or user CRUD without a superseding ADR; the MVP stays single-user. Never store plaintext
  passwords; `password_hash` holds encoded values only.
- **Ownership:** every project has exactly one owner via `projects.owner_id` (V3, ADR-0015); a user may own
  zero or many projects. Tasks inherit ownership through their project and get no `owner_id`. Owner-scoped
  queries and cross-owner 404 behavior are security-phase work; never take `owner_id` from a request DTO.
  The service resolves the owner through `CurrentUserProvider`.
- **Local user:** until Spring Security, `LocalCurrentUserProvider` supplies one configured user
  (`kanban.local-user.id`) and `LocalUserBootstrap` seeds it outside the test profile with an unusable
  `'!'` password marker. No production seed migration; disable the bootstrap in any real deployment
  (ADR-0016).
- **IDs:** UUIDs are assigned by Hibernate through `@GeneratedValue(strategy = GenerationType.UUID)` on the
  `@Id` field. Services never generate or accept ids (ADR-0017).
- **Time:** entities own their timestamps. Constructors set `createdAt` and `updatedAt` from `Instant.now()`;
  `touch()` refreshes `updatedAt` on mutation. `java.time.Clock` is injected only where non-entity time is
  needed, such as `LocalUserBootstrap` (ADR-0017).
- **States:** persisted as enum names (`EnumType.STRING`), never ordinals. The DB `CHECK` constraint and the
  enum must change together.
- **Projects own boards.** One implicit board per project; there is no board table or board entity.
- **Scoping:** every task operation takes a `projectId`; scoped repository methods only. Cross-project access
  is 404.
- **Priority:** required enum `LOW/MEDIUM/HIGH/URGENT`, default `MEDIUM`, persisted as a string. Never use it
  for ordering or filtering in the MVP.
- **Project deletion:** explicit application-level cascade (tasks first, then project) in one `@Transactional`
  service method; the FK is `ON DELETE RESTRICT`; the UI confirms with the task count, and the API exposes it
  on the list.
- **Positions:** 0-based per `(project, state)`, append-to-end on create/move, gaps tolerated. A move reads
  `nextPosition` before changing the task's state, because a JPQL read auto-flushes pending changes. Reordering
  is post-MVP.
- **Controllers:** two styles in `controller`. `@Controller` renders Thymeleaf pages; `@RestController` serves
  JSON under `/api/v1`. Both call services only.
- **Web:** POST-redirect-GET for mutations, form DTOs validated with `BindingResult`, `th:text` only for user
  content, no business rules in templates.
- **API:** resource-oriented paths under `/api/v1`; no verbs in paths; task resources always nest under their
  project.
- **Status codes:** `200` for reads/updates, `201` + `Location` for create, `204` for delete, `400` for
  validation, `404` for missing or cross-project resources, `415` for an unsupported media type.
- **Errors:** two advices in `controller`, each scoped with `assignableTypes` and ordered first
  (`@Order(Ordered.HIGHEST_PRECEDENCE)`): the page advice renders `error/400`/`error/404`, the REST advice
  returns RFC 9457 `ProblemDetail`. Ordering matters for both, because Boot's general
  `ProblemDetailsExceptionHandler` also maps binding and type-mismatch failures; framework failures neither
  advice declares fall through to Boot and still use `application/problem+json`. Neither advice leaks stack
  traces or SQL.
- **Validation:** `@Valid` form and request DTOs. The service maps request DTOs to entities and entities to
  response DTOs; controllers map HTTP input to DTOs and DTOs to page models.

## Learning goals (Spring internals)

This project is also a Spring learning vehicle. Prefer explicit, idiomatic Spring over magic:

- **Constructor injection.** Dependencies are `private final`, set once in the constructor, and easy to pass
  as mocks in unit tests. With one constructor, Spring injects it without `@Autowired`.
- **Component scanning.** `@SpringBootApplication` enables it; `@Service`, `@Repository`, `@Controller`, and
  `@RestController` become beans. Plain classes do not.
- **Proxy-based transactions.** `@Transactional` works when the call enters the bean from outside. A
  self-invocation (`this.otherMethod()`) bypasses the proxy; keep public service methods as transaction entry
  points.
- **MVC handler mapping.** `DispatcherServlet` maps requests to controller methods. `@Controller` returns view
  names; `@RestController` writes JSON. Advice scoping decides which error representation wins.
- **Singleton, stateless services.** Request state belongs in DTOs and form objects, never in service fields.

## Out of scope for the MVP

Authentication/authorization enforcement, user management, and owner-scoped queries/cross-owner 404 behavior
(the `users` table and `projects.owner_id` are groundwork), multiple boards per project, per-board workflow
states, drag-and-drop, priority ordering/filtering, due dates, labels, comments, activity history,
notifications, pagination, CORS, project name uniqueness, archiving, soft delete. API versioning is no longer
out of scope: the JSON API lives under `/api/v1` (ADR-0018). Design so the remaining items can be added, but do
not build them.

## Harness

- Plan: `PLAN.md` at the repository root (roadmap, status, decisions, DoD).
- Architecture: `docs/architecture/README.md`; decisions in `docs/architecture/ADR-*.md`; ERD in
  `docs/architecture/ERD.md`.
- Skills: `.opencode/skills/<id>/SKILL.md` (layered-architecture, spring-boot, persistence, thymeleaf,
  rest-api, testing, project-board, adr).
- Commands: `/phase <n>`, `/verify`, `/adr`.
- Read-only subagents: `architect`, `reviewer`.
- Layout notes: `.opencode/README.md`.

## Working agreement

1. Read this plan; pick one phase; read the layer skill.
2. Write tests with the code, never later.
3. Run the gate; do not start the next phase in the same change set.
4. Update the status table only after the gate passes.
5. If code and plan disagree, stop and record the decision in an ADR.
6. Keep this file, `PLAN.md`, and the skills consistent; stale instructions are bugs.
7. Never commit, amend, or rewrite history unless the user explicitly asks for it in that turn. Leave changes
   in the working tree (staged or unstaged) for the user to review and commit themselves.
8. Keep commits focused and small when you do commit. Split a change into the smallest commits that each build
   on their own; never mix unrelated concerns (feature, refactor, docs) in one commit, and do not let a single
   commit grow past a reviewable size. A pull request may contain several commits — one large commit is a
   review problem, not a packaging convenience.
