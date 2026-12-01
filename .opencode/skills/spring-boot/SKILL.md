---
name: Spring Boot 4 Wiring
description: Spring Boot 4.0 conventions for this project - modular starters, explicit use-case wiring, transaction decorators, project-aware controllers, Clock/config beans, and error handling.
---

# Spring Boot 4 Wiring

## Versions and starters

- Spring Boot 4.0.10, Java 25 toolchain, Gradle 9.9.2 wrapper.
- Project starters: `spring-boot-starter-webmvc`, `spring-boot-starter-thymeleaf`,
  `spring-boot-starter-validation`, `spring-boot-starter-data-jpa`, `spring-boot-starter-flyway`.
- Test slice starters (`*-test`) pull `spring-boot-starter-test` transitively (JUnit 5, AssertJ, Mockito,
  `mockito-junit-jupiter`). Do not add it again.
- Do not use Boot 3 artifact names (`spring-boot-starter-web`, `org.testcontainers:postgresql`).
- `build.gradle` is the source of truth; change versions only with a reason.

## Boot 4 notes

- Jakarta namespaces (`jakarta.persistence`, `jakarta.validation`, `jakarta.servlet`). Never `javax.*`.
- Hibernate 7.2.x is managed; do not pin it independently.
- `spring-boot-starter-flyway` needs `org.flywaydb:flyway-database-postgresql` at runtime (present).
- Keep `spring.jpa.hibernate.ddl-auto: validate`.
- Java 25 toolchain; no preview features.

## Composition root

All bean wiring lives in `infrastructure/config`, with `@Configuration(proxyBeanMethods = false)`.

```java
@Configuration(proxyBeanMethods = false)
public class UseCaseConfig {

    @Bean CreateProjectUseCase createProjectUseCase(ProjectRepository projects, Clock clock) {
        return new TransactionalCreateProjectUseCase(transactionTemplate(), new CreateProjectService(projects, clock));
    }

    @Bean CreateTaskUseCase createTaskUseCase(ProjectRepository projects, TaskRepository tasks, Clock clock) {
        return new TransactionalCreateTaskUseCase(transactionTemplate(),
                new CreateTaskService(projects, tasks, clock));
    }

    @Bean GetBoardUseCase getBoardUseCase(ProjectRepository projects, TaskRepository tasks) {
        var tx = transactionTemplate();
        tx.setReadOnly(true);
        return new TransactionalGetBoardUseCase(tx, new GetBoardService(projects, tasks));
    }
}
```

Rules:

- Services have no `@Service`, `@Component`, or `@Transactional`.
- One `@Bean` per use case; write use cases get a transaction decorator; read use cases get a read-only one.
- `@Controller` and `@Repository` annotations are allowed **only** in adapters.
- `DeleteProjectUseCase` gets a write transaction: tasks are deleted before the project.

`Clock` bean:

```java
@Bean
Clock clock() {
    return Clock.systemUTC();
}
```

## Transaction boundaries

- One transaction per use-case execution.
- Write: load → mutate domain → save, inside `executeWithoutResult`.
- Read: `readOnly = true`; map entities to views inside the transaction, never rely on Open-Session-In-View.
- Project deletion: one transaction for `deleteByProjectId` + `deleteById`.
- Do not put `@Transactional` on controllers or manually constructed services.
- Validate commands before entering the transaction where possible.
- Avoid nested transaction decorators.

## Configuration

`src/main/resources/application.yaml`:

- Datasource from `KANBAN_DB_USERNAME` (default `kanban_user`) and required `KANBAN_DB_PASSWORD`.
- `ddl-auto: validate`, Flyway enabled, Thymeleaf cache disabled for dev.
- Do not put passwords in the file; no default password.

Profiles:

- `application-test.yaml` under `src/test/resources` targets `kanban_test`.
- Add `spring.jpa.properties.hibernate.jdbc.time_zone: UTC` when persistence tests exist.
- Do not invent production profiles yet.

## Web layer

Three controllers, all in `adapter/in/web`:

| Controller | Routes |
| --- | --- |
| `ProjectController` | `/projects`, `/projects/{p}/update`, `/projects/{p}/delete` |
| `BoardController` | `/`, `/projects/{p}/board` |
| `TaskController` | `/projects/{p}/tasks...`, detail/update/move/delete |

Conventions:

- Constructor-inject inbound ports only.
- `@ModelAttribute` + `@Valid`; `BindingResult` immediately after the validated argument.
- Success: `redirect:/projects` or `redirect:/projects/{p}/board` (POST-redirect-GET).
- Validation failure: re-render the page with the modal open and field errors; no redirect.
- Unknown project/task: `@ControllerAdvice` maps `ProjectNotFoundException` / `TaskNotFoundException` → 404.
  `InvalidProjectException` / `InvalidTaskException` → 400.
- Cross-project task access is the same 404 as a missing task. Never return a distinct "wrong project" message.
- No `@RestController`, no JSON API in the MVP.
- CSRF is out of scope until Spring Security is added; do not half-enable it.
- Project delete confirmation lives in the UI; the backend must not assume the confirmation happened.

## Testing the wiring

- `@WebMvcTest(ProjectController.class)` with `@MockitoBean` for inbound ports: list rendering, create redirect,
  delete redirect, validation errors.
- `@SpringBootTest` + `MockMvc` with the `test` profile for the full path.
- `@WebMvcTest` does not start JPA; do not expect persistence there.
- Boot 4 replaced `@MockBean` with `@MockitoBean`.

## Common failures

| Symptom | Cause | Fix |
| --- | --- | --- |
| `Schema-validation: missing table "projects"` | Entity before V1 | Add/apply the migration first |
| `No qualifying bean of type Clock` | Missing bean | Add it to infrastructure config |
| Transaction not applied | `@Transactional` on a manually constructed service | Use the `TransactionTemplate` decorator |
| Task updated through another project | Unscoped port lookup | Use `findByProjectIdAndId` and return 404 |
| `LazyInitializationException` in template | Entity crossing the transaction boundary | Map to a view inside the use case |
| Delete project fails with FK violation | Tasks deleted after the project or outside the transaction | Delete tasks first in one transaction |
| `@MockBean` compile error | Boot 4 rename | Use `@MockitoBean` |
