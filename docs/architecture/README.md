# Architecture Overview

A server-rendered multi-project Kanban board built as a Clean Architecture / Ports & Adapters application.
The core rule: **source dependencies point inward.** Framework, database, and UI are details around a
plain-Java core.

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
│  │  │  port/in · port/out · service · command · result  │  │  │
│  │  │  ┌────────────────────────────────────────────┐  │  │  │
│  │  │  │ Domain                                     │  │  │  │
│  │  │  │  Project · Task · Priority · WorkflowState │  │  │  │
│  │  │  └────────────────────────────────────────────┘  │  │  │
│  │  └──────────────────────────────────────────────────┘  │  │
│  └────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────┘
```

## Responsibilities

| Layer | Question it answers | Key types |
| --- | --- | --- |
| Domain | What is a project, what is a task, what is always true? | `Project`, `Task`, `Priority`, `WorkflowState`, domain exceptions |
| Application | What operations does the system offer? | 10 use-case ports, `ProjectRepository`, `TaskRepository`, services, commands, views |
| Adapters | How do HTTP/JPA talk to the core? | three controllers, request DTOs, web mapper, two JPA entities, adapters/mappers |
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
│   ├── model            Project, Task, Priority, WorkflowState
│   └── exception        InvalidProjectException, InvalidTaskException
├── application
│   ├── port/in          CreateProjectUseCase, UpdateProjectUseCase, DeleteProjectUseCase,
│   │                    ListProjectsUseCase,
│   │                    CreateTaskUseCase, UpdateTaskUseCase, DeleteTaskUseCase,
│   │                    MoveTaskUseCase, GetTaskUseCase, GetBoardUseCase
│   ├── port/out         ProjectRepository, TaskRepository
│   ├── command          CreateProjectCommand, UpdateProjectCommand,
│   │                    CreateTaskCommand, UpdateTaskCommand
│   ├── result           ProjectSummary, TaskView, BoardView
│   ├── service          *Service
│   └── exception        ProjectNotFoundException, TaskNotFoundException
├── adapter
│   ├── in/web           ProjectController, BoardController, TaskController,
│   │                    request/, response/, mapper/
│   └── out/persistence  ProjectJpaEntity, TaskJpaEntity,
│                        SpringDataProjectRepository, SpringDataTaskRepository,
│                        JpaProjectRepositoryAdapter, JpaTaskRepositoryAdapter,
│                        ProjectPersistenceMapper, TaskPersistenceMapper
└── infrastructure
    └── config           UseCaseConfig, PersistenceConfig, ClockConfig
```

## Use-case flows

**List projects**

```
GET /projects
  → ProjectController
  → ListProjectsUseCase (read-only transaction)
  → ProjectRepository.findAllOrderedByName()
  → TaskRepository.countByProject()          (one grouped JPQL query)
  → List<ProjectSummary> → projects.html
```

**Create task**

```
POST /projects/{p}/tasks
  → TaskController (validates request DTO)
  → CreateTaskUseCase (write transaction)
  → ProjectRepository.existsById(p)          (else 404)
  → TaskRepository.nextPosition(p, BACKLOG)  (else 404)
  → Task.create(p, title, description, BACKLOG, priority, position, now)
  → TaskRepository.save(task)
  ← redirect:/projects/{p}/board
```

**Move task**

```
POST /projects/{p}/tasks/{t}/move
  → TaskController
  → MoveTaskUseCase (write transaction)
  → TaskRepository.findByProjectIdAndId(p, t)   (else 404)
  → no-op if state unchanged
  → nextPosition(p, targetState) + task.moveTo(targetState, position, now)
  → save
  ← redirect:/projects/{p}/board
```

**Delete project**

```
POST /projects/{p}/delete
  → ProjectController
  → DeleteProjectUseCase (single write transaction)
  → ProjectRepository.findById(p)            (else 404)
  → TaskRepository.deleteByProjectId(p)
  → ProjectRepository.deleteById(p)
  ← redirect:/projects
```

## Invariants and rules

Domain-enforced:

1. Project name is non-null, trimmed, and non-empty (≤120).
2. Task title is non-null, trimmed, and non-empty (≤150).
3. A task always has exactly one project and one state.
4. Priority is never null; `MEDIUM` is the default.
5. Position is `>= 0`.
6. `updatedAt` is set from the supplied `Instant`, never from the wall clock inside the domain.
7. Moving to the same state is a no-op and does not change `updatedAt`.

Application-enforced:

8. Cross-project task access is reported as missing (404).
9. New/moved tasks append to the end of the destination column.
10. Positions are scoped per `(project, state)`.
11. Project deletion removes its tasks first, then the project.
12. Board columns are ordered by enum; cards by `position`.
13. Priority never affects ordering.

## Cross-cutting concerns

| Concern | Mechanism | ADR |
| --- | --- | --- |
| Transactions | `TransactionTemplate` decorators in infrastructure | 0005 |
| Time | Injected `Clock`, `Instant` passed into domain | 0001 |
| IDs | `UUID.randomUUID()` in domain | 0001 |
| Schema | Flyway migrations; Hibernate `validate` | 0004 |
| Project/board model | Project aggregate; board is a projection | 0007 |
| Task scoping | Project-scoped ports and routes; 404 on mismatch | 0007 |
| Priority | String-persisted enum; display only | 0008 |
| Project deletion | Explicit cascade in one transaction; FK `RESTRICT` | 0009 |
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
| [0007](ADR-0007-project-owns-board.md) | Project owns an implicit board |
| [0008](ADR-0008-priority-enum.md) | Priority enum persisted as a string |
| [0009](ADR-0009-project-deletion.md) | Explicit application-level project deletion |

Template: [template.md](template.md). New decisions: `/adr <title>`.

## Extended later

Multiple boards per project, per-board workflow states, REST adapter, auth/users, drag-and-drop, priority
filters, due dates, labels, comments, activity history, notifications, archiving. Each needs an ADR and must not
bend the dependency rule.
