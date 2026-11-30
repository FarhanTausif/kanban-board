# Architecture Overview

A server-rendered Kanban board built as a Clean Architecture / Ports & Adapters application. The core rule:
**source dependencies point inward.** Framework, database, and UI are details around a plain-Java core.

## Layers

```
┌──────────────────────────────────────────────────────────────┐
│ Frameworks & drivers                                         │
│  Spring Boot 4 · Thymeleaf · Hibernate/JPA · PostgreSQL      │
│  infrastructure/config  (composition root)                   │
│  ┌────────────────────────────────────────────────────────┐  │
│  │ Interface adapters                                     │  │
│  │  adapter/in/web        adapter/out/persistence         │  │
│  │  ┌──────────────────────────────────────────────────┐  │  │
│  │  │ Application                                      │  │  │
│  │  │  port/in · port/out · service · command          │  │  │
│  │  │  ┌────────────────────────────────────────────┐  │  │  │
│  │  │  │ Domain                                     │  │  │  │
│  │  │  │  Task · WorkflowState · invariants         │  │  │  │
│  │  │  └────────────────────────────────────────────┘  │  │  │
│  │  └──────────────────────────────────────────────────┘  │  │
│  └────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────┘
```

## Responsibilities

| Layer | Question it answers | Key types |
| --- | --- | --- |
| Domain | What is a task, and what is always true about it? | `Task`, `WorkflowState`, `InvalidTaskException` |
| Application | What operations does the system offer? | six use-case ports, `TaskRepository`, services, commands, `BoardView` |
| Adapters | How do HTTP/JPA talk to the core? | controllers, request DTOs, web mapper, JPA entity, persistence adapter/mapper |
| Infrastructure | How is everything assembled? | `UseCaseConfig`, transaction decorators, `Clock`, config properties |

## Dependency matrix

| From \ To | Domain | Application | Adapters | Infrastructure |
| --- | --- | --- | --- | --- |
| Domain | — | forbidden | forbidden | forbidden |
| Application | allowed | — | forbidden | forbidden |
| Adapters | allowed (types) | allowed (ports) | forbidden | forbidden |
| Infrastructure | allowed | allowed | allowed | — |

Adapters do not depend on each other. Infrastructure may depend on everything because it is the composition
root, and nothing depends on infrastructure.

## Package map (target)

```
com.example.kanban
├── KanbanBoardApplication
├── domain
│   ├── model            Task, WorkflowState
│   └── exception        InvalidTaskException
├── application
│   ├── port/in          CreateTaskUseCase, UpdateTaskUseCase, DeleteTaskUseCase,
│   │                    MoveTaskUseCase, GetTaskUseCase, GetBoardUseCase
│   ├── port/out         TaskRepository
│   ├── command          CreateTaskCommand, UpdateTaskCommand, MoveTaskCommand
│   ├── result           TaskView, BoardView
│   ├── service          *Service
│   └── exception        TaskNotFoundException
├── adapter
│   ├── in/web           BoardController, TaskController, request/, response/, mapper/
│   └── out/persistence  TaskJpaEntity, SpringDataTaskRepository,
│                        JpaTaskRepositoryAdapter, TaskPersistenceMapper
└── infrastructure
    └── config           UseCaseConfig, PersistenceConfig, ClockConfig
```

## Use-case flows

**Create task**

```
POST /tasks
  → TaskController (validates request DTO)
  → CreateTaskUseCase.execute(CreateTaskCommand)
  → CreateTaskService: nextPosition(state) + Task.create(...)
  → TaskRepository.save(Task)
  → JpaTaskRepositoryAdapter → SpringDataTaskRepository → PostgreSQL
  ← redirect:/board
```

**Move task**

```
POST /tasks/{id}/move
  → TaskController
  → MoveTaskUseCase.execute(taskId, targetState)
  → Transactional decorator (one transaction)
  → MoveTaskService: findById → task.moveTo(state) → set position → save
  ← redirect:/board
```

**Render board**

```
GET /board
  → BoardController
  → GetBoardUseCase.execute()
  → GetBoardService: findAll() → group into EnumMap<WorkflowState, List<TaskView>>
  ← board.html renders columns in enum order
```

## Invariants and rules

Domain-enforced:

1. Title is non-null, trimmed, and non-empty.
2. State is always one of the enum values.
3. Position is `>= 0`.
4. `updatedAt` is set on creation and on every mutation, using the supplied `Instant`.
5. A task can move to any state; moving to the current state is a no-op.

Application-enforced:

6. Missing task → `TaskNotFoundException`.
7. New/moved tasks append to the end of the target column.
8. Board columns are ordered by enum declaration and cards by `position`.

## Cross-cutting concerns

| Concern | Mechanism | ADR |
| --- | --- | --- |
| Transactions | `TransactionTemplate` decorators in infrastructure | 0005 |
| Time | Injected `Clock`, `Instant` passed into domain | 0001 |
| IDs | `UUID.randomUUID()` in domain | 0001 |
| Schema | Flyway migrations; Hibernate `validate` | 0004 |
| Errors | `@ControllerAdvice` → 400/404 templates | — |
| Boundary enforcement | ArchUnit + `scripts/verify-architecture.sh` | 0002 |
| Integration tests | Local `kanban_test` profile; tagged Testcontainers | 0006 |

## Decisions

| ADR | Title |
| --- | --- |
| [0001](ADR-0001-clean-architecture.md) | Clean Architecture with inward dependencies |
| [0002](ADR-0002-single-gradle-module.md) | Single Gradle module |
| [0003](ADR-0003-enum-workflow-states.md) | Enum-based workflow states |
| [0004](ADR-0004-separate-jpa-model.md) | Separate JPA entity and domain model |
| [0005](ADR-0005-transaction-boundary.md) | Transaction boundary via decorators |
| [0006](ADR-0006-integration-testing.md) | Integration testing without Docker |

Template: [template.md](template.md). New decisions: `/adr <title>`.

## Extended later

REST adapter, runtime-configurable states, multiple boards, users/authorization, reordering, due dates,
labels/priorities, activity history, notifications. Each needs an ADR and must not bend the dependency rule.
