---
name: Spring Boot 4 Wiring
description: Spring Boot 4.0 conventions for this project - modular starters, explicit use-case wiring, transaction decorators, Thymeleaf pages, REST controllers, ProblemDetail errors, Clock/config beans, and MockMvc tests.
---

# Spring Boot 4 Wiring

## Versions and starters

- Spring Boot 4.0.10, Java 25 toolchain, Gradle 9.9.2 wrapper.
- Project starters: `spring-boot-starter-webmvc`, `spring-boot-starter-thymeleaf`,
  `spring-boot-starter-validation`, `spring-boot-starter-data-jpa`, `spring-boot-starter-flyway`.
- The app has two inbound surfaces: Thymeleaf pages and a JSON REST API. Both use the same `webmvc` starter.
- Test slice starters (`*-test`) pull `spring-boot-starter-test` transitively (JUnit 5, AssertJ, Mockito,
  `mockito-junit-jupiter`). Do not add it again.
- Do not use Boot 3 artifact names (`spring-boot-starter-web`, `org.testcontainers:postgresql`).
- `build.gradle` is the source of truth; change versions only with a reason.

## Boot 4 notes

- Jakarta namespaces (`jakarta.persistence`, `jakarta.validation`, `jakarta.servlet`). Never `javax.*`.
- Hibernate 7.2.x is managed; do not pin it independently.
- `spring-boot-starter-flyway` needs `org.flywaydb:flyway-database-postgresql` at runtime (present).
- Keep `spring.jpa.hibernate.ddl-auto: validate`.
- Jackson is the default JSON mapper; `Instant` serializes as ISO-8601 when Java time support is on the
  classpath (Boot default). Do not add a custom `ObjectMapper` unless a real need appears.
- `ProblemDetail` is built in (RFC 9457); enable framework problem details with
  `spring.mvc.problemdetails.enabled: true`.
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
- `@Controller`, `@RestController`, and `@Repository` annotations are allowed **only** in adapters.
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
- Write: load → mutate domain → save, inside `execute`/`executeWithoutResult`.
- Read: `readOnly = true`; map entities to views inside the transaction, never rely on Open-Session-In-View.
- Project deletion: one transaction for `deleteByProjectId` + `deleteById`.
- Do not put `@Transactional` on controllers or manually constructed services.
- Validate commands before entering the transaction where possible.
- Avoid nested transaction decorators.

## Configuration

`src/main/resources/application.yaml`:

- Datasource from `KANBAN_DB_USERNAME` (default `kanban_user`) and required `KANBAN_DB_PASSWORD`.
- `ddl-auto: validate`, Flyway enabled.
- `spring.mvc.problemdetails.enabled: true` for the API.
- `spring.thymeleaf.cache: false` in development.
- Jackson: ISO-8601 timestamps, no null suppression unless the contract says so.
- Do not put passwords in the file; no default password.

Profiles:

- `application-test.yaml` under `src/test/resources` targets `kanban_test`.
- Add `spring.jpa.properties.hibernate.jdbc.time_zone: UTC` when persistence tests exist.
- Do not invent production profiles yet.

## Web layer

Two controllers in `adapter/in/web`:

| Controller | Routes |
| --- | --- |
| `ProjectPageController` | `GET /`, `GET/POST /projects`, `POST /projects/{p}`, `POST /projects/{p}/delete` |
| `BoardPageController` | `GET /projects/{p}/board`, `POST /projects/{p}/tasks`, `POST .../{t}`, `POST .../{t}/state`, `POST .../{t}/delete` |

Conventions:

- `@Controller` + view names; never `@RestController` here and never `@ResponseBody`.
- `@Valid @ModelAttribute` plus `BindingResult`; on errors re-render the same view with the modal flag set.
- Bank form objects in the model before rendering, or `th:object` fails after a validation error.
- Success returns `"redirect:/..."`. Use `RedirectAttributes` for flash messages.
- No `PUT`/`DELETE` page routes: browsers cannot submit them without JavaScript.
- Page advice is scoped with `@ControllerAdvice(assignableTypes = ...)`; it returns view names, never
  `ProblemDetail`.
- No repository, `EntityManager`, `RestMapper`, or `adapter.in.rest` import.

## REST layer

Three controllers, all in `adapter/in/rest`:

| Controller | Routes |
| --- | --- |
| `ProjectController` | `GET/POST /api/projects`, `GET/PUT/DELETE /api/projects/{p}` |
| `BoardController` | `GET /api/projects/{p}/board` |
| `TaskController` | `GET/POST /api/projects/{p}/tasks`, `GET/PUT/DELETE /api/projects/{p}/tasks/{t}`, `PUT .../{t}/state` |

Conventions:

- Constructor-inject inbound ports only.
- `@RestController` + `@RequestMapping`; no `@Controller`, no view names, no `ModelAndView`.
- `@Valid @RequestBody` for request DTOs; `BindingResult` only when you need custom handling.
- Create: `ResponseEntity.created(URI.create(...)).body(new CreatedResponse(id))` → `201` + `Location`.
- Update/move: return `200` with the updated response DTO.
- Delete: `ResponseEntity.noContent().build()` → `204`.
- Unknown project/task: the scoped `@RestControllerAdvice` maps `ProjectNotFoundException` /
  `TaskNotFoundException` → 404 `ProblemDetail`. `InvalidProjectException` / `InvalidTaskException` and
  validation failures → 400.
- Cross-project task access is the same 404 as a missing task. Never return a distinct "wrong project" message.
- No `@RestController` returning entities; map views to response DTOs in `RestMapper`.
- No CSRF, cookies, sessions, or CORS in the MVP.
- Project delete confirmation is a client concern; the API exposes task counts.

## Error handling

Two advices, each scoped to its own surface:

```java
@RestControllerAdvice(basePackages = "com.example.kanban.adapter.in.rest")
public final class RestExceptionHandler { /* ProblemDetail */ }

@ControllerAdvice(assignableTypes = {ProjectPageController.class, BoardPageController.class})
public final class PageExceptionHandler { /* returns "error/404", "error/400" */ }
```

An unscoped `@RestControllerAdvice` would answer a browser request with `application/problem+json`; the
`basePackages`/`assignableTypes` scoping is mandatory.

```java
@RestControllerAdvice(basePackages = "com.example.kanban.adapter.in.rest")
public final class RestExceptionHandler {

    @ExceptionHandler(TaskNotFoundException.class)
    ProblemDetail taskNotFound(TaskNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Not Found");
        problem.setType(URI.create("https://kanban.example/errors/not-found"));
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalidBody(MethodArgumentNotValidException ex) {
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("Validation Failed");
        problem.setType(URI.create("https://kanban.example/errors/validation"));
        problem.setProperty("errors", ex.getBindingResult().getFieldErrors().stream()
                .map(error -> Map.of("field", error.getField(), "message", error.getDefaultMessage()))
                .toList());
        return problem;
    }
}
```

- Return `ProblemDetail`, not a custom error record.
- Map malformed JSON and bad enum values (`HttpMessageNotReadableException`) to 400.
- Map invalid UUID path variables (`MethodArgumentTypeMismatchException`) to 400.
- Never include stack traces, SQL, or internal class names in `detail`.

## Testing the wiring

- `@WebMvcTest(ProjectController.class)` with `@MockitoBean` for inbound ports: list JSON, create `201` +
  `Location`, update `200`, delete `204`, validation `400`.
- `@WebMvcTest(ProjectPageController.class)` with `@MockitoBean` inbound ports: view name, model attributes,
  and `redirectedUrl(...)`; `@WebMvcTest` includes Thymeleaf auto-configuration.
- Assert `content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)` and
  `MediaType.APPLICATION_PROBLEM_JSON` for errors.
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
| `LazyInitializationException` during JSON mapping | Entity crossing the transaction boundary | Map to a view inside the use case |
| Delete project fails with FK violation | Tasks deleted after the project or outside the transaction | Delete tasks first in one transaction |
| `@MockBean` compile error | Boot 4 rename | Use `@MockitoBean` |
| `415 Unsupported Media Type` | Missing `Content-Type` | Send `application/json` |
| Response is HTML or a redirect on `/api` | A page controller is mapped under `/api` | Keep `@Controller` in `adapter.in.web`, `@RestController` in `adapter.in.rest` |
| Browser receives JSON errors | Unscoped `@RestControllerAdvice` | Scope it with `basePackages`; render error views from the page advice |
| `TemplateInputException` | View name does not match a template path | Return `templates`-relative names without `.html` |
| Thymeleaf changes need a restart | Template cache on | Keep `spring.thymeleaf.cache: false` |
| `th:object` binding failure | Form object missing from the model | Add it before rendering, including on validation errors |
| Error body is the default JSON map | No `ProblemDetail` handler | Add `@RestControllerAdvice` and enable problem details |
