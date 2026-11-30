---
name: Spring Boot 4 Wiring
description: Spring Boot 4.0 conventions for this project - modular starters, explicit use-case wiring, transaction decorators, Clock/config beans, error handling, and profiles.
---

# Spring Boot 4 Wiring

## Versions and starters

- Spring Boot 4.0.10, Java 25 toolchain, Gradle 9.9.2 wrapper.
- Boot 4 renamed/split starters. The project uses:
  `spring-boot-starter-webmvc`, `spring-boot-starter-thymeleaf`, `spring-boot-starter-validation`,
  `spring-boot-starter-data-jpa`, `spring-boot-starter-flyway`.
- Test slice starters (`*-test`) pull `spring-boot-starter-test` transitively, which brings JUnit 5, AssertJ,
  Mockito, and `mockito-junit-jupiter`. Do not add them again.
- Do not downgrade to Boot 3 artifact names (`spring-boot-starter-web`, `org.testcontainers:postgresql`).
- The dependency block in `build.gradle` is the source of truth. Change versions only with a reason.

## Boot 4 notes that matter here

- Jakarta namespaces (`jakarta.persistence`, `jakarta.validation`, `jakarta.servlet`). Never `javax.*`.
- Hibernate 7.2.x is managed; do not pin Hibernate independently.
- `spring-boot-starter-flyway` needs `org.flywaydb:flyway-database-postgresql` at runtime (already present).
- Keep `spring.jpa.hibernate.ddl-auto: validate`. Never switch to `update` for convenience.
- Java 25 is the toolchain; do not use preview features.

## Composition root

All bean wiring lives in `infrastructure/config`. Use `@Configuration(proxyBeanMethods = false)`.

```java
@Configuration(proxyBeanMethods = false)
public class UseCaseConfig {

    @Bean
    CreateTaskUseCase createTaskUseCase(TaskRepository repository, Clock clock) {
        return new CreateTaskService(repository, clock);
    }

    @Bean
    GetBoardUseCase getBoardUseCase(TaskRepository repository, PlatformTransactionManager tm) {
        var tx = new TransactionTemplate(tm);
        tx.setReadOnly(true);
        return new TransactionalGetBoardUseCase(tx, new GetBoardService(repository));
    }
}
```

Rules:

- Services have **no** `@Service`, `@Component`, or `@Transactional`.
- One `@Bean` per use case; wrap write use cases with a transaction decorator.
- `Clock` bean:

```java
@Bean
Clock clock() {
    return Clock.systemUTC();
}
```

- Register the web adapter's `@Controller`s and persistence's Spring Data interface by component scan; they may
  use `@Controller` / `@Repository`. That is adapter-level, not application-level.

## Transaction boundaries

- One transaction per use-case execution.
- Write operation: load → mutate domain → save, inside `executeWithoutResult`.
- Query operation: `TransactionTemplate` with `readOnly = true`.
- Never rely on Open-Session-In-View to lazy-load in templates. Map to DTOs inside the transaction.
- Do not add `@Transactional` to controllers; they call use cases.
- If a transaction must not start for validation failures, validate the command before entering the template.

## Configuration

`src/main/resources/application.yaml`:

- Datasource from `KANBAN_DB_USERNAME` (default `kanban_user`) and required `KANBAN_DB_PASSWORD`.
- `ddl-auto: validate`, Flyway enabled, Thymeleaf cache disabled for dev.
- Do not put passwords in the file. No default password.

Profiles:

- `application-test.yaml` under `src/test/resources` points at `kanban_test`.
- Production-like settings can come later; do not invent profiles now.
- For UTC consistency add `spring.jpa.properties.hibernate.jdbc.time_zone: UTC` when persistence tests are
  added (Instant ↔ `timestamptz`).

## Web conventions

- `@Controller`, constructor injection of inbound ports only.
- `@ModelAttribute` + `@Valid` for forms; `BindingResult` immediately after the validated argument.
- Successful POST returns `redirect:/board` (POST-redirect-GET).
- Validation errors re-render the board with the modal open and field errors; do not redirect.
- One `@ControllerAdvice` maps `TaskNotFoundException` → 404 view and `InvalidTaskException` → 400 view.
- No `@RestController`, no JSON API in the MVP. A future REST adapter reuses the same use cases.
- CSRF is out of scope until Spring Security is added; do not half-enable it.

## Testing the wiring

- `@SpringBootTest` with `MockMvc` for the full path.
- `@WebMvcTest(TaskController.class)` with `@MockitoBean` (Boot 4 replacement for `@MockBean`) for inbound
  ports; verify redirects and validation errors without a database.
- Never start a full context in domain/application unit tests.

## Common failures

| Symptom | Cause | Fix |
| --- | --- | --- |
| `Schema-validation: missing table` | Entity exists before V1 migration | Add/apply migration before startup |
| `No qualifying bean of type Clock` | Missing `Clock` bean | Add it to infrastructure config |
| Transaction not applied | `@Transactional` on a manually constructed service | Use the `TransactionTemplate` decorator |
| LazyInitializationException in template | Entity/DTO crossing transaction boundary | Map to a DTO inside the use case |
| Duplicate test dependence on `@MockBean` | Boot 4 renamed it | Use `@MockitoBean` |
