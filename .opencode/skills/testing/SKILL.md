---
name: Testing Strategy
description: Four test levels, framework-free domain/application tests, local PostgreSQL test profile, tagged Testcontainers tests, Mockito, and MockMvc conventions.
---

# Testing Strategy

## Levels

| Level | Scope | Spring? | Tooling |
| --- | --- | --- | --- |
| 1. Domain | `Task`, `WorkflowState`, invariants | No | JUnit 5 + AssertJ |
| 2. Application | services + ports | No | JUnit 5 + Mockito |
| 3. Persistence | adapter, JPA mapping, JPQL, constraints | Yes, minimal | `@DataJpaTest`-style or dedicated `@SpringBootTest` + real PostgreSQL |
| 4. Web | controllers, forms, redirects, errors | Yes | `@WebMvcTest` + MockMvc, plus one full-path test |

The key rule: levels 1–2 must run without a Spring context. If a domain test imports `org.springframework`,
the design has leaked.

## Level 1 — domain

Test behavior, not getters:

- create with blank/whitespace title → `InvalidTaskException`
- create normalizes/trims title and rejects null state
- negative position → `InvalidTaskException`
- `moveTo` changes state and updates `updatedAt` from the supplied `Instant`
- moving to the same state is either a no-op or updates the timestamp — pick one and test it
- description is optional and preserved

Use a fixed `Instant` passed into the factory/method. Never assert against wall-clock time.

## Level 2 — application

Mock only the outbound port. No Spring, no database.

- create: builds a task with `nextPosition`, saves it, returns the id
- update: loads, applies changes, saves; missing id → `TaskNotFoundException`
- move: loads, moves, appends to destination position, saves
- delete: delegates to the port; missing id behavior is explicit
- get task/board: groups by state in enum order

```java
@ExtendWith(MockitoExtension.class)
class MoveTaskServiceTest {
    @Mock TaskRepository repository;
    @InjectMocks MoveTaskService service;

    @Test
    void should_throw_when_task_missing() {
        when(repository.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.execute(id, REVIEW))
                .isInstanceOf(TaskNotFoundException.class);
        verify(repository, never()).save(any());
    }
}
```

Use `Clock.fixed(...)` for the service clock. Prefer `assertThat` (AssertJ) over bare JUnit assertions.

## Level 3 — persistence

Docker is **not installed** here. Two modes, both documented:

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
- Tests share the database: clean up with `@Sql`/repository deletes, not `flyway clean`.
- `scripts/dev-db.sh` creates both databases.

### Optional: Testcontainers

- Tag those classes `@Tag("testcontainers")` and use `@Testcontainers` + `PostgreSQLContainer`.
- They are excluded from the default test task so `./gradlew test` works without Docker.

`build.gradle` split (add in Phase 1):

```groovy
tasks.named('test') {
    useJUnitPlatform {
        excludeTags 'testcontainers'
    }
}

tasks.register('integrationTest', Test) {
    description = 'Runs Testcontainers-backed tests (requires Docker)'
    group = 'verification'
    useJUnitPlatform {
        includeTags 'testcontainers'
    }
    shouldRunAfter tasks.named('test')
}
```

Do not make `check` depend on `integrationTest` until CI has Docker.

## Level 4 — web

- `@WebMvcTest(BoardController.class)` + `@MockitoBean` for inbound ports: rendering, model contents,
  redirect on create, validation errors re-render with status 200, unknown task → 404.
- One `@SpringBootTest` + `MockMvc` (and the test profile) proves the full wiring.
- `@WebMvcTest` does not start JPA; do not expect persistence there.
- Boot 4 replaced `@MockBean` with `@MockitoBean`; use the new annotation.

## Conventions

- Test names: `should_<expected_behavior>_when_<condition>` or `should<Behavior>`; be specific.
- One behavioral assertion group per test; avoid asserting five unrelated things.
- No `Thread.sleep`, no wall-clock assertions, no network calls.
- Builders/object mothers for sample tasks, kept in test scope.
- Coverage is not a gate; behavior and boundary tests are.

## Gate

```bash
./gradlew test
./gradlew check
./scripts/verify-architecture.sh
# only with Docker:
./gradlew integrationTest
```

When a test level cannot run in the current environment, say so explicitly instead of silently skipping it.
