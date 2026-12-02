---
name: Testing Strategy
description: Five test levels for projects and tasks, model/repository/service tests, project isolation, priority coverage, Thymeleaf rendering tests, REST status/JSON/error tests, local PostgreSQL profile, and tagged Testcontainers tests.
---

# Testing Strategy

## Levels

| Level | Scope | Spring? | Tooling |
| --- | --- | --- | --- |
| 1. Model | JPA entities, enums, field mapping | No | JUnit 5 + AssertJ |
| 2. Service | `ProjectService`, `TaskService` with mocked repositories | No | JUnit 5 + Mockito |
| 3. Persistence | entities, repositories, JPQL, constraints, per-project positions | Yes, minimal | `kanban_test` profile or tagged Testcontainers |
| 4. Web | page routes, view names, model attributes, redirects, validation re-render | Yes | `@WebMvcTest` + MockMvc + Thymeleaf |
| 5. REST | routes, status codes, JSON, errors, validation | Yes | `@WebMvcTest` + MockMvc, plus one full-path test |

Levels 1–2 must run without a Spring context. A Spring import in a model or service test means the design
leaked.

## Level 1 — model

Project entity:

- field mapping (id, name, description, createdAt, updatedAt)
- getters/setters work
- `equals`/`hashCode` by id

Task entity:

- field mapping (id, projectId, title, description, state, priority, position, timestamps)
- `projectId` is immutable in spirit (no business logic in entity)
- enum values map to string names

Enums:

- `WorkflowState` values: `BACKLOG`, `IN_PROGRESS`, `REVIEW`, `DONE`
- `Priority` values: `LOW`, `MEDIUM`, `HIGH`, `URGENT`

Use fixed `Instant` values. Never assert against wall-clock time.

## Level 2 — service

Mock only `ProjectRepository` and `TaskRepository`. No Spring, no database.

Project service methods:

- `createProject` saves and returns the id
- `getProject` returns the response; missing project → `ProjectNotFoundException`
- `updateProject` loads, mutates, saves, and returns the updated response; missing project → not found
- `deleteProject` verifies existence, deletes tasks **before** the project
- `listProjects` joins projects with counts from `countByProject()` and keeps name order

Task service methods:

- `createTask` checks `existsById(projectId)` before saving; missing project → `ProjectNotFoundException`
- `createTask` uses `nextPosition(projectId, BACKLOG)`
- `getTask` loads through `findByProjectIdAndId`; missing/cross-project → `TaskNotFoundException`
- `listTasks` returns the project's tasks ordered by position
- `updateTask` loads through `findByProjectIdAndId`; never an unscoped lookup
- `updateTask` changes title/description/priority, not state/position, and returns the updated response
- `moveTask` loads scoped, no-ops on same state, uses `nextPosition(projectId, targetState)`, returns the updated response
- `deleteTask` loads scoped, then deletes
- cross-project id → `TaskNotFoundException`, and `save`/`delete` are never called
- `getBoard` groups by state, keeps enum column order, and orders cards by position

Use `Clock.fixed(...)`.

## Level 3 — persistence

Docker is **not installed** here. Two modes:

### Default: local `kanban_test`

`src/test/resources/application-test.yaml`:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/${KANBAN_TEST_DB_NAME:kanban_test}
    username: ${KANBAN_DB_USERNAME:kanban_user}
    password: ${KANBAN_DB_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        jdbc:
          time_zone: UTC
  flyway:
    enabled: true
```

- Annotate with `@ActiveProfiles("test")`.
- Never point tests at `kanban_db`.
- Clean up with repository deletes/`@Sql`; never `flyway clean`.
- Run the same state+position assertions for two projects to prove isolation.

### Optional: Testcontainers

- Tag classes `@Tag("testcontainers")`; use `@Testcontainers` + `PostgreSQLContainer`.
- Excluded from `./gradlew test`; run with `./gradlew integrationTest` when Docker exists.

`build.gradle` split:

```groovy
tasks.named('test') {
    useJUnitPlatform { excludeTags 'testcontainers' }
}

tasks.register('integrationTest', Test) {
    description = 'Runs Testcontainers-backed tests (requires Docker)'
    group = 'verification'
    testClassesDirs = sourceSets.test.output.classesDirs
    classpath = sourceSets.test.runtimeClasspath
    useJUnitPlatform { includeTags 'testcontainers' }
    shouldRunAfter tasks.named('test')
}
```

Do not make `check` depend on `integrationTest` until CI has Docker.

Persistence assertions:

- project and task round trips, field mapping preserved
- `projectId` persisted as a UUID; unknown project FK rejected
- state and priority constraints accept every enum value and reject unknown strings
- `nextPosition` returns 0 for a new project+state, then `max + 1`
- two projects can both have `position = 0` in `BACKLOG`
- board query orders by position; project list orders by lower(name)
- grouped counts match per-project task counts
- project delete removes tasks (service path), while raw project delete is blocked by RESTRICT
- negative position rejected by the check constraint

## Level 4 — web

Use `@WebMvcTest` with `@MockitoBean` for services. Thymeleaf auto-configuration is included, so view names
resolve and templates render in-process; no browser or server is needed.

Test classes may use `@Autowired` for the `MockMvc` fixture (or constructor injection with `@TestConstructor`);
this is test wiring, not production dependency injection. Production code uses constructor injection only
(ADR-0013).

- `GET /projects` → `200`, view `projects`, project list in the model, empty state when there are none.
- `POST /projects` → `3xx` with `redirectedUrl("/projects")`.
- Invalid `POST /projects` → `200`, view `projects`,
  `model().attributeHasFieldErrors("createProjectForm", "name")`.
- `GET /projects/{p}/board` → `200`, view `board`, four columns in enum order.
- `POST /projects/{p}/tasks` → `3xx` to the board; omitted priority defaults to `MEDIUM`.
- `POST /projects/{p}/tasks/{t}` → `3xx`; state and position unchanged.
- `POST /projects/{p}/tasks/{t}/state` → `3xx`; same state still redirects.
- `POST /projects/{p}/tasks/{t}/delete` and `/projects/{p}/delete` → `3xx`.
- Unknown project/task → `404` with view `error/404`, proving the page advice is scoped.
- A title containing `<script>` renders as text, not markup.
- No page controller returns JSON; no REST controller returns a view name.

```java
@WebMvcTest(ProjectPageController.class)
class ProjectPageControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean ProjectService projectService;

    @Test
    void should_render_projects_page() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of(
                new ProjectSummaryResponse(id, "Demo", "desc", 2, Instant.parse("2026-12-01T10:00:00Z"))));

        mvc.perform(get("/projects"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects"))
                .andExpect(model().attributeExists("projects"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("Demo")));
    }
}
```

## Level 5 — REST

Use `@WebMvcTest` with `@MockitoBean` for services and MockMvc. Assert status, headers, content type, and JSON.

- `GET /api/projects` → `200`, `application/json`, array with counts.
- `POST /api/projects` → `201`, `Location: /api/projects/{id}`, body `{"id": ...}`.
- `GET /api/projects/{p}` → `200`; unknown → `404`.
- `PUT /api/projects/{p}` → `200` with the updated body; invalid name → `400`.
- `DELETE /api/projects/{p}` → `204`; unknown → `404`.
- `GET /api/projects/{p}/board` → `200` with four columns and task JSON.
- `GET /api/projects/{p}/tasks` → `200` ordered by position.
- `POST /api/projects/{p}/tasks` → `201`, `Location`, body `{"id": ...}`, default priority `MEDIUM` when omitted.
- `GET /api/projects/{p}/tasks/{t}` → `200`; cross-project id → `404`.
- `PUT /api/projects/{p}/tasks/{t}` → `200`; state/position unchanged.
- `PUT /api/projects/{p}/tasks/{t}/state` → `200`; same state is a no-op.
- `DELETE /api/projects/{p}/tasks/{t}` → `204`.
- Invalid body → `400 application/problem+json` with field errors.
- Missing `Content-Type` → `415`.
- Unknown enum name → `400`.
- No response is HTML and no `3xx` redirect is returned.
- One `@SpringBootTest` + `MockMvc` with the test profile proves full wiring.

```java
@WebMvcTest(ProjectController.class)
class ProjectControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean ProjectService projectService;

    @Test
    void should_return_projects_as_json() throws Exception {
        when(projectService.listProjects()).thenReturn(List.of(
                new ProjectSummaryResponse(id, "Demo", "desc", 2, Instant.parse("2026-12-01T10:00:00Z"))));

        mvc.perform(get("/api/projects"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].name").value("Demo"))
                .andExpect(jsonPath("$[0].taskCount").value(2));
    }
}
```

Boot 4: use `@MockitoBean`, not `@MockBean`.

## Conventions

- Names: `should_<expected>_when_<condition>` or `should<Behavior>`.
- One behavior per test; no `Thread.sleep`, no wall-clock assertions.
- Object mothers for sample projects/tasks; test scope only.
- Coverage is not a gate; behavior and boundary tests are.
- JSON assertions use `jsonPath`, not string equality on the whole body.
- Page assertions use `view().name(...)`, `model().attribute(...)`, and `redirectedUrl(...)`; use
  `content().string(...)` only for escaping or a specific fragment.

## Gate

```bash
./gradlew test
./gradlew check
./scripts/verify-architecture.sh
# only with Docker:
./gradlew integrationTest
```

If a level cannot run in this environment, say so explicitly instead of silently skipping it.
