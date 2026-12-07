# ADR-0013: Constructor injection only

- **Status:** accepted
- **Date:** 2026-12-02
- **Deciders:** project author

## Context

The project is a learning vehicle for Spring internals. Field injection with `@Autowired` hides a bean's
dependencies, allows partially constructed objects, and makes unit tests depend on reflection or a Spring
context. The goal is to understand how the container discovers beans, resolves dependencies, and applies
proxies instead of treating the container as magic.

## Decision

All Spring-managed classes in `src/main` use **constructor injection**:

- Dependencies are `private final` fields assigned in the single constructor.
- Do **not** use `@Autowired` on fields, setters, or the constructor. A single constructor is autowired
  implicitly by Spring.
- Do not use field injection, setter injection, or `@Resource`/`@Inject` field injection.
- Keep constructors explicit and small; a constructor with many dependencies is a design signal.
- Test classes are not production wiring. A test may use `@Autowired` for framework-provided test fixtures
  such as `MockMvc`, or constructor injection with `@TestConstructor`.

Example:

```java
@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final CurrentUserProvider currentUserProvider;

    public ProjectService(ProjectRepository projectRepository,
                          TaskRepository taskRepository,
                          CurrentUserProvider currentUserProvider) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.currentUserProvider = currentUserProvider;
    }
}
```

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Field injection with `@Autowired` | Hides dependencies, prevents `final` fields, and needs reflection or a Spring context in tests |
| Setter injection | Allows partially initialized beans and mutable dependencies; no benefit for this app |
| `@Autowired` on the constructor | Redundant when there is exactly one constructor; adds noise without changing behavior |
| Manual `new` in a configuration class | Useful for framework-free objects, but hides component scanning and Spring's bean lifecycle, which this project is learning |

## Consequences

**Positive**

- Dependencies are explicit, immutable, and visible in one place.
- Unit tests construct the class directly with mocks; no Spring context is required for service tests.
- A missing dependency fails at startup rather than at first use.
- Circular dependencies surface immediately as construction failures.

**Negative / costs**

- Constructors grow when a class has many collaborators; that is a signal to split responsibilities.
- Classes cannot be created by frameworks that require a no-arg constructor unless one is added explicitly.
- Test classes still need a deliberate choice for framework fixtures (`@Autowired` or `@TestConstructor`).

**Neutral / follow-up**

- Keep service classes stateless; constructor-injected singletons must not hold request state.
- When a new bean needs a non-stereotype dependency (for example `Clock`), expose it as a `@Bean` in `config`.

## Compliance

- `scripts/verify-architecture.sh` fails on `@Autowired` anywhere in `src/main`.
- Code review rejects field/setter injection in production code.
- `AGENTS.md` and `.opencode/skills/spring-boot/SKILL.md` state the same rule and the test exception.
