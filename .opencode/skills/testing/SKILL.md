---
name: Testing Strategy
description: Four test levels for projects and tasks, framework-free domain/application tests, project isolation, priority coverage, local PostgreSQL test profile, and tagged Testcontainers tests.
---

# Testing Strategy

## Levels

| Level | Scope | Spring? | Tooling |
| --- | --- | --- | --- |
| 1. Domain | `Project`, `Task`, `Priority`, `WorkflowState`, invariants | No | JUnit 5 + AssertJ |
| 2. Application | 10 use cases + ports, project scoping, cascade | No | JUnit 5 + Mockito |
| 3. Persistence | entities, adapters, JPQL, constraints, per-project positions | Yes, minimal | `kanban_test` profile or tagged Testcontainers |
| 4. Web | projects page, board, scoped routes, forms, errors | Yes | `@WebMvcTest` + MockMvc, plus one full-path test |

Levels 1–2 must run without a Spring context. A Spring import in a domain test means the design leaked.

## Level 1 — domain

Project:

- blank/whitespace name rejected; name trimmed; max length enforced
- optional description preserved
- update changes name/description and `updatedAt` from the supplied `Instant`
- ids are UUIDs; no database involvement

Task:

- blank title rejected; title trimmed
- null priority rejected; defaulting is a command-level concern
- negative position rejected
- `projectId` is set at creation and cannot change
- `moveTo` changes state/position and updates `updatedAt` from the supplied `Instant`
- same-state move is a no-op: state, position, and `updatedAt` unchanged
- description optional

Use fixed `Instant` values. Never assert against wall-clock time.

## Level 2 — application

Mock only outbound ports. No Spring, no database.

Project use cases:

- create saves and returns the id
- update loads, mutates, saves; missing project → `ProjectNotFoundException`
- delete verifies existence, deletes tasks **before** the project
- list joins projects with counts from `countByProject()` and keeps name order

Task use cases:

- create checks `existsById(projectId)` before saving; missing project → `ProjectNotFoundException`
- create uses `nextPosition(projectId, BACKLOG)`
- update loads through `findByProjectIdAndId`; never an unscoped lookup
- update changes title/description/priority, not state/position
- move loads scoped, no-ops on same state, uses `nextPosition(projectId, targetState)`
- delete loads scoped, then deletes
- cross-project id → `TaskNotFoundException`, and `save`/`delete` are never called
- get board groups by state, keeps enum column order, and orders cards by position

```java
@ExtendWith(MockitoExtension.class)
class MoveTaskServiceTest {
    @Mock TaskRepository tasks;
    @InjectMocks MoveTaskService service;

    @Test
    void should_not_save_when_task_belongs_to_another_project() {
        when(tasks.findByProjectIdAndId(projectId, taskId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.execute(projectId, taskId, REVIEW))
                .isInstanceOf(TaskNotFoundException.class);
        verify(tasks, never()).save(any());
    }
}
```

Use `Clock.fixed(...)`.

## Level 3 — persistence

Docker is **not installed** here. Two modes:

### Default: local `kanban_test`

`src/test/resources/application-test.yaml`:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/kanban_test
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

`build.gradle` split (Phase 1):

```groovy
tasks.named('test') {
    useJUnitPlatform { excludeTags 'testcontainers' }
}

tasks.register('integrationTest', Test) {
    description = 'Runs Testcontainers-backed tests (requires Docker)'
    group = 'verification'
    useJUnitPlatform { includeTags 'testcontainers' }
    shouldRunAfter tasks.named('test')
}
```

Do not make `check` depend on `integrationTest` until CI has Docker.

Persistence assertions:

- project and task round trips, mappers preserve every field
- `projectId` persisted as a UUID; unknown project FK rejected
- state and priority constraints accept every enum value and reject unknown strings
- `nextPosition` returns 0 for a new project+state, then `max + 1`
- two projects can both have `position = 0` in `BACKLOG`
- board query orders by position; project list orders by lower(name)
- grouped counts match per-project task counts
- project delete removes tasks (application path), while raw project delete is blocked by RESTRICT
- negative position rejected by the check constraint

## Level 4 — web

- `/projects` renders cards with counts and empty state.
- `POST /projects` redirects to `/projects`; invalid name re-renders with errors.
- `POST /projects/{p}/delete` redirects; unknown project → 404.
- `/projects/{p}/board` renders the four columns and priority badges; unknown project → 404.
- Task create/update/move/delete redirect to the project board.
- Cross-project task id → 404, even when the task exists elsewhere.
- Invalid task form (blank title, missing priority) re-renders with errors.
- One `@SpringBootTest` + `MockMvc` with the test profile proves full wiring.

Boot 4: use `@MockitoBean`, not `@MockBean`.

## Conventions

- Names: `should_<expected>_when_<condition>` or `should<Behavior>`.
- One behavior per test; no `Thread.sleep`, no wall-clock assertions.
- Object mothers for sample projects/tasks; test scope only.
- Coverage is not a gate; behavior and boundary tests are.

## Gate

```bash
./gradlew test
./gradlew check
./scripts/verify-architecture.sh
# only with Docker:
./gradlew integrationTest
```

If a level cannot run in this environment, say so explicitly instead of silently skipping it.
