---
name: Clean Architecture Boundaries
description: Layer responsibilities, dependency matrix, allowed imports, and boundary review checklist for this Clean Architecture / Ports and Adapters codebase.
---

# Clean Architecture Boundaries

## Layers and responsibilities

| Layer | Package | Owns | May import |
| --- | --- | --- | --- |
| Domain | `com.example.kanban.domain` | `Task`, `WorkflowState`, invariants, `InvalidTaskException` | JDK only |
| Application | `com.example.kanban.application` | input ports, output ports, commands, services, `TaskNotFoundException`, `BoardView` | domain, JDK |
| Inbound adapter | `com.example.kanban.adapter.in.web` | controllers, request/response DTOs, web mapper, `@ControllerAdvice` | application, domain (read-only types), Spring MVC, Thymeleaf |
| Outbound adapter | `com.example.kanban.adapter.out.persistence` | JPA entity, Spring Data interface, adapter, mapper | application ports, domain, Jakarta Persistence, Spring Data |
| Infrastructure | `com.example.kanban.infrastructure.config` | wiring, `Clock` bean, transaction decorators, config properties | everything (composition root) |

`KanbanBoardApplication` sits at the root and only bootstraps Spring.

## Dependency matrix

`→` means "may depend on". Anything not shown is forbidden.

```
infrastructure → adapter, application, domain
adapter/in     → application, domain
adapter/out    → application, domain
application    → domain
domain         → (nothing)
```

`application` must not see `adapter` or `infrastructure`. `domain` must not see anything outside the JDK.
Adapters never depend on each other.

## Allowed / forbidden imports

| Package | Forbidden |
| --- | --- |
| `domain` | `org.springframework..`, `jakarta..`, `com.fasterxml..`, `org.thymeleaf..`, `org.hibernate..`, `org.flywaydb..`, `com.example.kanban.adapter..`, `com.example.kanban.infrastructure..` |
| `application` | any Web/JPA/Thymeleaf/Jackson/Flyway package; `com.example.kanban.adapter..`; `com.example.kanban.infrastructure..` |
| `adapter/in/web` | `..adapter.out.persistence..`, `org.springframework.data.jpa..`, `jakarta.persistence..` |
| `adapter/out/persistence` | `..adapter.in.web..`, `org.springframework.web..`, `org.thymeleaf..` |

## Ports

- One inbound port per business operation: `CreateTaskUseCase`, `UpdateTaskUseCase`, `DeleteTaskUseCase`,
  `MoveTaskUseCase`, `GetTaskUseCase`, `GetBoardUseCase`.
- Exactly one outbound port for the MVP: `TaskRepository`.
- Ports use domain types and plain Java only. No `Pageable`, no JPA `Sort`, no Spring types.
- Commands/results are records in `application/command` and `application/result` (create the latter when
  needed). Commands carry validated primitives/domain enums, not web DTOs.
- Services are `final` classes with constructor injection and **no annotations**. They are constructed in
  `UseCaseConfig`.

## Dependency-inversion examples

Good:

```java
// application/port/out/TaskRepository.java
public interface TaskRepository {
    Task save(Task task);
    Optional<Task> findById(UUID id);
    List<Task> findAll();
    List<Task> findByState(WorkflowState state);
    int nextPosition(WorkflowState state);
    void deleteById(UUID id);
}
```

Bad:

```java
// domain/model/Task.java
@Entity                                  // framework leak
public class Task {
    @Id private UUID id;                 // persistence leak
}
```

## Transactions

Keep services framework-free. Wrap them in infrastructure:

```java
public final class TransactionalMoveTaskUseCase implements MoveTaskUseCase {
    private final TransactionTemplate tx;
    private final MoveTaskUseCase delegate;

    public void execute(UUID taskId, WorkflowState state) {
        tx.executeWithoutResult(status -> delegate.execute(taskId, state));
    }
}
```

Read-only use cases use a `TransactionTemplate` with `setReadOnly(true)`. Do not annotate the service or rely
on self-invocation.

## Side-effectful dependencies

- Time: application services receive a `Clock`; domain methods receive an `Instant`. Domain never calls
  `Instant.now()` directly.
- IDs: domain factories call `UUID.randomUUID()`.
- Randomness, I/O, notifications: introduce an outbound port, never a static call in domain/application.

## Mechanical enforcement

Add an ArchUnit test (Phase 2) under `src/test/java/com/example/kanban/architecture/`:

```java
@AnalyzeClasses(packages = "com.example.kanban",
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domain_is_framework_free = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "jakarta..", "com.fasterxml..",
                    "org.thymeleaf..", "org.hibernate..");

    @ArchTest
    static final ArchRule application_does_not_see_adapters = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..adapter..", "..infrastructure..");
}
```

`archunit-junit5` is not managed by the Spring Boot BOM; pin its current version explicitly. Until the test
exists, `scripts/verify-architecture.sh` is the gate.

## Review checklist

- [ ] No controller touches a repository, `EntityManager`, or JPA entity.
- [ ] No `@Entity`, `@Id`, `@Column`, `@Transactional`, `@Service` in `domain` or `application`.
- [ ] Every controller call goes through an inbound use case.
- [ ] Domain invariants are enforced in constructors/methods, not in controllers or DTO validation alone.
- [ ] Persistence mapping happens only in `TaskPersistenceMapper`.
- [ ] Domain exceptions are translated to HTTP in one `@ControllerAdvice`, not in services.
- [ ] New dependency arrows point inward; no adapter-to-adapter calls.
- [ ] `./scripts/verify-architecture.sh` passes.
