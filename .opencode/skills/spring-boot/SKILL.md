---
name: Spring Boot 4 Wiring
description: Spring Boot 4.0 conventions for this project - layered packages, constructor injection, @Transactional services, Thymeleaf pages, REST controllers, ProblemDetail errors, Clock/config beans, and MockMvc tests.
---

# Spring Boot 4 Wiring

## Layered packages

All code lives under `com.example.kanban`:

| Package | Responsibility | Stereotype |
| --- | --- | --- |
| `model` | JPA entities (`Project`, `Task`) + enums (`WorkflowState`, `Priority`) | `@Entity` |
| `repository` | Spring Data JPA repositories + JPQL queries | `@Repository` |
| `service` | Business operations (`ProjectService`, `TaskService`) | `@Service` |
| `dto` | Request/response records for controllers | plain records |
| `controller` | `@Controller` (Thymeleaf pages) + `@RestController` (`/api` JSON) | `@Controller` / `@RestController` |
| `config` | Spring beans: `Clock`, transaction setup | `@Configuration` |
| `exception` | `ProjectNotFoundException`, `TaskNotFoundException` | plain exceptions |

## Versions and starters

- Spring Boot 4.0.10, Java 25 toolchain, Gradle 9.9.2 wrapper.
- Project starters: `spring-boot-starter-webmvc`, `spring-boot-starter-thymeleaf`,
  `spring-boot-starter-validation`, `spring-boot-starter-data-jpa`, `spring-boot-starter-flyway`.
- The app has two inbound surfaces: Thymeleaf pages (`@Controller`) and a JSON REST API (`@RestController`).
  Both use the same `webmvc` starter; both live in `controller`.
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

## Dependency injection

**Constructor injection only. Do not use `@Autowired`** on fields or constructors. Spring autowires a single
constructor by default:

```java
@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final Clock clock;

    public ProjectService(ProjectRepository projectRepository,
                          TaskRepository taskRepository,
                          Clock clock) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.clock = clock;
    }
}
```

- `@Service`, `@Repository`, `@Controller`, `@RestController` are the only Spring stereotypes used.
- No `@Component` on plain classes.
- Services, repositories, and controllers are all discovered by component scanning from
  `KanbanBoardApplication` (`@SpringBootApplication`).
- No `@Configuration` classes are needed unless you define non-component beans (e.g. `Clock`).
- **No `@Autowired` in `src/main`.** Test classes may use `@Autowired` for framework fixtures such as
  `MockMvc`, or constructor injection with `@TestConstructor`; tests are not production wiring.

## How Spring wires this app

Use this project to learn the mechanism, not just the annotations:

1. **Bootstrap.** `@SpringBootApplication` combines `@Configuration`, `@EnableAutoConfiguration`, and
   `@ComponentScan`. The scan starts at `com.example.kanban`, so every class in the seven layer packages is a
   candidate.
2. **Bean definition.** `@Service`, `@Repository`, `@Controller`, and `@RestController` are specializations of
   `@Component`. Spring registers one singleton bean per class by default.
3. **Constructor resolution.** With one constructor, Spring injects it without `@Autowired`. Dependencies are
   resolved by type; a missing or ambiguous bean fails at startup, not at first use.
4. **Proxy advice.** `@Transactional` is applied by a proxy around the bean. Calls that enter the bean from
   another bean go through the proxy; `this.method()` inside the same class does not. Keep public service
   methods as the transaction entry points.
5. **Repository proxies.** Spring Data creates the `ProjectRepository`/`TaskRepository` implementations at
   runtime from the interfaces and JPQL. There is no handwritten DAO class.
6. **MVC dispatch.** `DispatcherServlet` maps the request to a handler method. `@Controller` returns a view
   name resolved by Thymeleaf; `@RestController` writes the returned object as JSON. `@ControllerAdvice` and
   `@RestControllerAdvice` participate in exception resolution, which is why their scope matters.
7. **Stateless singletons.** Services must not keep request state in fields. Per-request data travels through
   method parameters and DTOs.

## `Clock` bean

If no `@Configuration` class exists, define one:

```java
@Configuration(proxyBeanMethods = false)
public class AppConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
```

## Transactions

`@Transactional` on service methods:

- Write transactions (mutations): `@Transactional` (default `readOnly = false`).
- Read transactions (queries): `@Transactional(readOnly = true)`.
- Project deletion: one `@Transactional` method that deletes tasks first, then the project.
- Never put `@Transactional` on controllers.
- Map entities to DTOs inside the transaction, never rely on Open-Session-In-View.
- Services accept request DTOs and return response DTOs; entities never leave the service layer.
- Page form records and API request records stay separate even when their fields match.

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

## Web layer (`controller`)

Two controller styles in the same `controller` package:

| Controller style | Responsibility | Routes |
| --- | --- | --- |
| `@Controller` | Thymeleaf pages (POST-redirect-GET) | `GET /`, `GET/POST /projects`, `POST /projects/{p}/delete`, `GET/POST /projects/{p}/board`, `POST /projects/{p}/tasks/{t}/state`, etc. |
| `@RestController` | JSON REST API under `/api` | `GET/POST /api/projects`, `GET/PUT/DELETE /api/projects/{p}`, `GET /api/projects/{p}/board`, `GET/POST /api/projects/{p}/tasks`, `GET/PUT/DELETE /api/projects/{p}/tasks/{t}`, `PUT .../{t}/state` |

Conventions for `@Controller` (pages):

- View names; never `@RestController` here and never `@ResponseBody`.
- `@Valid @ModelAttribute` plus `BindingResult`; on errors re-render the same view with the modal flag set.
- Bind form objects in the model before rendering, or `th:object` fails after a validation error.
- Success returns `"redirect:/..."`. Use `RedirectAttributes` for flash messages.
- No `PUT`/`DELETE` page routes: browsers cannot submit them without JavaScript.
- Page advice is scoped with `@ControllerAdvice(assignableTypes = ...)`; it returns view names, never
  `ProblemDetail`.
- Import services and DTOs only; never repositories or JPA entities.

Conventions for `@RestController` (API):

- Constructor-inject services only.
- `@RestController` + `@RequestMapping`; no `@Controller`, no view names, no `ModelAndView`.
- `@Valid @RequestBody` for request DTOs; `BindingResult` only when you need custom handling.
- Create: `ResponseEntity.created(URI.create(...)).body(new CreatedResponse(id))` → `201` + `Location`.
- Update/move: return `200` with the updated response DTO.
- Delete: `ResponseEntity.noContent().build()` → `204`.
- Unknown project/task: the scoped `@RestControllerAdvice` maps exceptions → 404 `ProblemDetail`.
- Cross-project task access is the same 404 as a missing task. Never return a distinct "wrong project" message.
- No controller returns or receives entities; services return response DTOs and accept request DTOs.
- No CSRF, cookies, sessions, or CORS in the MVP.
- Project delete confirmation is a client concern; the API exposes task counts.

## Error handling

Two advices, each scoped to its own surface. Page and REST controllers share the `controller` package, so
scope with `assignableTypes`; `basePackages` cannot distinguish them:

```java
@RestControllerAdvice(assignableTypes = {
        ProjectController.class, TaskController.class, BoardController.class})
public final class RestExceptionHandler { /* ProblemDetail for /api */ }

@ControllerAdvice(assignableTypes = {ProjectPageController.class, BoardPageController.class})
public final class PageExceptionHandler { /* returns "error/404", "error/400" */ }
```

Both advices live in `controller` but are scoped so a browser never receives `application/problem+json` and an
API client never receives an HTML error page. The `assignableTypes` scoping is mandatory.

```java
@RestControllerAdvice(assignableTypes = {
        ProjectController.class, TaskController.class, BoardController.class})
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

- `@WebMvcTest` with `@MockitoBean` for services: list JSON, create `201` + `Location`, update `200`,
  delete `204`, validation `400`.
- `@WebMvcTest` for page controllers: view name, model attributes, and `redirectedUrl(...)`; includes
  Thymeleaf auto-configuration.
- Assert `content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)` and
  `MediaType.APPLICATION_PROBLEM_JSON` for errors.
- `@SpringBootTest` + `MockMvc` with the `test` profile for the full path.
- `@WebMvcTest` does not start JPA; do not expect persistence there.
- Boot 4 replaced `@MockBean` with `@MockitoBean`.

## Common failures

| Symptom | Cause | Fix |
| --- | --- | --- |
| `Schema-validation: missing table "projects"` | Entity before V1 | Add/apply the migration first |
| `No qualifying bean of type Clock` | Missing bean | Add it to config |
| Transaction not applied | `@Transactional` missing on service method | Add `@Transactional` to the service method |
| Task updated through another project | Unscoped repository lookup | Use `findByProjectIdAndId` and return 404 |
| `LazyInitializationException` during JSON mapping | Entity crossing the transaction boundary | Map to a DTO inside the service method |
| Delete project fails with FK violation | Tasks deleted after the project or outside the transaction | Delete tasks first in one `@Transactional` method |
| `415 Unsupported Media Type` | Missing `Content-Type` | Send `application/json` |
| Response is HTML or a redirect on `/api` | A `@Controller` is mapped under `/api` | Keep `@Controller` for pages, `@RestController` for `/api` |
| Browser receives JSON errors | Unscoped `@RestControllerAdvice` | Scope it with `assignableTypes`; render error views from the page advice |
| `TemplateInputException` | View name does not match a template path | Return `templates`-relative names without `.html` |
| Thymeleaf changes need a restart | Template cache on | Keep `spring.thymeleaf.cache: false` |
| `th:object` binding failure | Form object missing from the model | Add it before rendering, including on validation errors |
