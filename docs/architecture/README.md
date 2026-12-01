# Architecture Overview

A multi-project Kanban board exposed as a JSON REST API, built as a Clean Architecture / Ports & Adapters
application. The core rule: **source dependencies point inward.** Framework, database, and HTTP are details
around a plain-Java core.

## Layers

```
┌──────────────────────────────────────────────────────────────┐
│ Frameworks & drivers                                         │
│  Spring Boot 4 · Spring MVC (REST/JSON) · Jackson            │
│  Hibernate/JPA · PostgreSQL · RFC 9457 ProblemDetail         │
│  infrastructure/config  (composition root)                   │
│  ┌────────────────────────────────────────────────────────┐  │
│  │ Interface adapters                                     │  │
│  │  adapter/in/rest       adapter/out/persistence         │  │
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
| Application | What operations does the system offer? | 12 use-case ports, `ProjectRepository`, `TaskRepository`, services, commands, views |
| Adapters | How do HTTP/JPA talk to the core? | three REST controllers, request/response DTOs, mapper, `RestExceptionHandler`, two JPA entities, adapters/mappers |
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
│   ├── port/in          CreateProjectUseCase, GetProjectUseCase, UpdateProjectUseCase,
│   │                    DeleteProjectUseCase, ListProjectsUseCase,
│   │                    CreateTaskUseCase, GetTaskUseCase, ListTasksUseCase,
│   │                    UpdateTaskUseCase, DeleteTaskUseCase, MoveTaskUseCase,
│   │                    GetBoardUseCase
│   ├── port/out         ProjectRepository, TaskRepository
│   ├── command          CreateProjectCommand, UpdateProjectCommand,
│   │                    CreateTaskCommand, UpdateTaskCommand
│   ├── result           ProjectSummary, ProjectView, TaskView, BoardView
│   ├── service          *Service
│   └── exception        ProjectNotFoundException, TaskNotFoundException
├── adapter
│   ├── in/rest          ProjectController, TaskController, BoardController,
│   │                    request/, response/, RestMapper, RestExceptionHandler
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
GET /api/projects
  → ProjectController
  → ListProjectsUseCase (read-only transaction)
  → ProjectRepository.findAllOrderedByName()
  → TaskRepository.countByProject()             (one grouped JPQL query)
  → List<ProjectSummary> → ProjectSummaryResponse[] → 200
```

**Create task**

```
POST /api/projects/{p}/tasks
  → TaskController (@Valid CreateTaskRequest)
  → CreateTaskUseCase (write transaction)
  → ProjectRepository.existsById(p)             (else 404)
  → TaskRepository.nextPosition(p, BACKLOG)
  → Task.create(p, title, description, BACKLOG, priority, position, now)
  → TaskRepository.save(task)
  ← 201 Created, Location: /api/projects/{p}/tasks/{t}, CreatedResponse
```

**Move task**

```
PUT /api/projects/{p}/tasks/{t}/state
  → TaskController (@Valid MoveTaskRequest)
  → MoveTaskUseCase (write transaction)
  → TaskRepository.findByProjectIdAndId(p, t)   (else 404)
  → no-op if state unchanged
  → nextPosition(p, targetState) + task.moveTo(targetState, position, now)
  → save
  ← 200, TaskResponse
```

**Delete project**

```
DELETE /api/projects/{p}
  → ProjectController
  → DeleteProjectUseCase (single write transaction)
  → ProjectRepository.findById(p)               (else 404)
  → TaskRepository.deleteByProjectId(p)
  → ProjectRepository.deleteById(p)
  ← 204 No Content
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

REST adapter-enforced:

14. Resource-oriented paths under `/api`; no verbs in URLs.
15. Create returns `201` + `Location`; delete returns `204`; updates return `200`.
16. Errors use RFC 9457 `ProblemDetail` with `application/problem+json`.
17. JSON only; no HTML, templates, redirects, or cookies.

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
| REST contract | `@RestController`, `/api`, status codes, `Location` | 0010 |
| Errors | `@RestControllerAdvice` → RFC 9457 `ProblemDetail` | 0010 |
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
| [0010](ADR-0010-rest-api.md) | JSON REST API replaces the server-rendered UI |

Template: [template.md](template.md). New decisions: `/adr <title>`.

## Extended later

Server-rendered or SPA clients over the same API, API versioning, pagination, CORS, auth/users, multiple boards
per project, per-board workflow states, drag-and-drop, priority filters, due dates, labels, comments, activity
history, notifications, archiving. Each needs an ADR and must not bend the dependency rule.
