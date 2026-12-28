# Graph Report - kanban-board  (2026-12-28)

## Corpus Check
- 183 files · ~96,893 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 8 file(s) not represented in the graph (top: (none) 4, .example 1, .jar 1)

## Summary
- 1733 nodes · 5497 edges · 94 communities (51 shown, 43 thin omitted)
- Extraction: 81% EXTRACTED · 19% INFERRED · 0% AMBIGUOUS · INFERRED: 1058 edges (avg confidence: 0.87)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `8b7e527f`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Task Data Transfer Objects
- WorkflowState
- TaskController.java
- Project
- Vendor Bootstrap JS Bundle
- RestExceptionHandler
- xn
- Board Page Controller Tests
- Vendor Bootstrap Touch Events
- Project Listing Layer
- AccountPageController.java
- notblank
- Application Configuration
- ProjectPageController
- .findById
- us
- UserRepository
- Vendor Bootstrap Base
- .deleteProject
- Test Application Configuration
- org.springframework.web.bind.annotation.PostMapping
- TaskPositionLockingTest.java
- ProjectRequest
- RestExceptionHandler
- TaskServiceTest.java
- Text Validation Service
- ProjectService
- Zn
- REST API Integration Tests
- App.js Board Interaction
- Vendor Bootstrap Scrollspy
- org.junit.jupiter.api.Test
- org.springframework.transaction.annotation.Transactional
- AccountService
- BoardPageControllerTest.java
- AppConfig
- TaskPositionLockingTest
- Kanban Board — Entity Relationship Diagram
- SecurityIntegrationTest
- AccountServiceTest
- Dev DB Script
- Architecture Guard Script
- ADR-0017: Hibernate-generated IDs and entity-owned timestamps
- AuthPageControllerTest
- .register
- TaskType
- AdminPageControllerTest
- Definition of Done — MVP
- .getName
- CurrentUserProvider
- ProjectRepositoryTest
- ADR-0012-layered-architecture.md
- ADR-0016: One local user until Spring Security
- Kanban Board — Agent Guide
- ADR-0017: Hibernate-generated IDs and entity-owned timestamps
- ADR-0020: Human-readable ticket keys and per-project numbering
- UpdateProjectRequest
- WorkflowStateResponse
- on
- LocalCurrentUserProvider
- dev-db.sh
- verify-architecture.sh
- build.gradle
- .currentAccount
- ChangePasswordRequest
- controller/package-info.java
- dto/package-info.java
- PageExceptionHandler.java
- model/package-info.java
- repository/package-info.java
- Project
- ADR-0011: Thymeleaf UI plus JSON REST API over one core
- ADR-0019: Per-project workflow states
- 5. Web UI (Thymeleaf)
- ADR-0023: Drag-and-drop and within-column task reordering
- ADR-0022: Evolve `/api/v1` in place before the first release
- WorkflowStateInUseException
- 6. REST API

## God Nodes (most connected - your core abstractions)
1. `TaskServiceTest` - 51 edges
2. `ProjectRequest` - 50 edges
3. `Priority` - 48 edges
4. `TaskService` - 47 edges
5. `BoardPageControllerTest` - 45 edges
6. `AccountServiceTest` - 44 edges
7. `Task` - 44 edges
8. `WorkflowState` - 42 edges
9. `Project` - 41 edges
10. `ProjectService` - 40 edges

## Surprising Connections (you probably didn't know these)
- `Status` --references--> `RestExceptionHandler`  [INFERRED]
  AGENTS.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java
- `Compliance` --references--> `RestExceptionHandler`  [INFERRED]
  docs/architecture/ADR-0022-pre-release-api-evolution.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java
- `Error format (RFC 9457)` --references--> `RestExceptionHandler`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java
- `Decision` --references--> `TaskRepository`  [INFERRED]
  docs/architecture/ADR-0004-separate-jpa-model.md → src/main/java/com/example/kanban/repository/TaskRepository.java
- `Compliance` --references--> `TaskRepository`  [INFERRED]
  docs/architecture/ADR-0007-project-owns-board.md → src/main/java/com/example/kanban/repository/TaskRepository.java

## Import Cycles
- None detected.

## Communities (94 total, 43 thin omitted)

### Community 0 - "Task Data Transfer Objects"
Cohesion: 0.07
Nodes (9): Tasks, 3. Services, MoveTaskRequest, ReorderTaskRequest, Task, Builder, TaskService, TaskTest (+1 more)

### Community 1 - "WorkflowState"
Cohesion: 0.10
Nodes (8): WorkflowState, WorkflowStateDefaults, WorkflowStateReconciler, Plan, StateEntry, WorkflowStateTest, WorkflowStateRepositoryTest, WorkflowStateReconcilerTest

### Community 2 - "TaskController.java"
Cohesion: 0.11
Nodes (6): BoardController, ProjectController, TaskController, UserController, CreateProjectRequest, CreateTaskRequest

### Community 3 - "Project"
Cohesion: 0.11
Nodes (6): Compliance, Behaviors, Project, ProjectTaskCount, ProjectTest, TaskRepositoryTest

### Community 4 - "Vendor Bootstrap JS Bundle"
Cohesion: 0.08
Nodes (48): be(), bi(), Ce(), D(), De(), _e(), ei(), F() (+40 more)

### Community 7 - "Board Page Controller Tests"
Cohesion: 0.10
Nodes (3): TaskRequest, InvalidRequestException, BoardPageControllerTest

### Community 11 - "AccountPageController.java"
Cohesion: 0.14
Nodes (4): AccountPageController, AuthPageController, ProjectEditRequests, ChangePasswordForm

### Community 13 - "Application Configuration"
Cohesion: 0.06
Nodes (33): name, cachecontrol, must-revalidate, no-cache, driver-class-name, password, url, username (+25 more)

### Community 15 - "ProjectPageController"
Cohesion: 0.23
Nodes (5): Phase 3 — Web UI, ProjectPageController, MoveTaskForm, ProjectForm, ReorderTaskForm

### Community 18 - "us"
Cohesion: 0.06
Nodes (4): d(), _s, us, Vi

### Community 19 - "UserRepository"
Cohesion: 0.10
Nodes (15): Consequences, Architecture Overview, Cross-cutting concerns, Decisions, Dependency matrix, Extended later, Invariants and rules, Layers (+7 more)

### Community 22 - ".deleteProject"
Cohesion: 0.12
Nodes (8): ADR-0009: Explicit application-level project deletion, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02), Relationships

### Community 23 - "Test Application Configuration"
Cohesion: 0.10
Nodes (19): password, url, username, enabled, ddl-auto, jdbc, time_zone, hibernate (+11 more)

### Community 25 - "TaskPositionLockingTest.java"
Cohesion: 0.11
Nodes (5): KanbanBoardApplicationTests, ProjectRepositoryTest, UserRepositoryTest, ProjectPrefixConcurrencyTest, TaskPositionLockingTest

### Community 26 - "ProjectRequest"
Cohesion: 0.16
Nodes (3): ProjectRequest, WorkflowStateRequest, ProjectServiceTest

### Community 30 - "ProjectService"
Cohesion: 0.32
Nodes (9): Layered package mapping, Responsibilities, Architecture, Phase 2 — Backend, ProjectRepository, TaskRepository, WorkflowStateRepository, ProjectService (+1 more)

### Community 31 - "Zn"
Cohesion: 0.05
Nodes (5): Gi, on(), ot, W, Zn

### Community 33 - "App.js Board Interaction"
Cohesion: 0.29
Nodes (12): addStateRow(), cardsIn(), cleanupDrag(), clearDropState(), dropIndexFor(), initStateBuilder(), moveStateRow(), removeIndicator() (+4 more)

### Community 35 - "org.junit.jupiter.api.Test"
Cohesion: 0.07
Nodes (4): TaskNotFoundException, ProjectControllerTest, TaskControllerTest, PriorityTest

### Community 39 - "BoardPageControllerTest.java"
Cohesion: 0.19
Nodes (5): BoardColumnResponse, BoardResponse, TaskResponse, ProjectNotFoundException, BoardControllerTest

### Community 40 - "AppConfig"
Cohesion: 0.11
Nodes (18): ADR-0016: One local user until Spring Security, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), ADR-0021: Read-only user references for assignee, reporter, and tester (+10 more)

### Community 41 - "TaskPositionLockingTest"
Cohesion: 0.14
Nodes (13): 10. Testing summary, 11. Definition of done (MVP), 12. Out of scope, 13. Working agreement, 1. Product scope, 4. Database schema (V1–V7), 7. JPQL query inventory, 8. Roadmap and gates (+5 more)

### Community 42 - "Kanban Board — Entity Relationship Diagram"
Cohesion: 0.14
Nodes (13): Commands, Configuration, Database notes, Documentation, IDE run button (the Play button), Kanban Board, Project layout, Quick start (terminal or any tool) (+5 more)

### Community 43 - "SecurityIntegrationTest"
Cohesion: 0.10
Nodes (17): API, Build, Database, Development Guide, Environment variables, IDE, IDE run button (the Play button), Layout (+9 more)

### Community 60 - "TaskType"
Cohesion: 0.07
Nodes (32): Enum and role storage, Indexes and unique constraints, Kanban Board — Entity Relationship Diagram, Mermaid ERD, Migration history, `projects`, Source, Tables (+24 more)

### Community 63 - "Definition of Done — MVP"
Cohesion: 0.25
Nodes (7): Definition of Done — MVP, Known constraints (documented, not defects), Projects, Quality and documentation, REST contract, Verification commands, Web UI

### Community 65 - "CurrentUserProvider"
Cohesion: 0.22
Nodes (9): ADR-0007: Project owns an implicit board, Alternatives considered, Amended by ADR-0019 (2026-12-15), Compliance, Consequences, Context, Decision, Implementation note (2026-12-02) (+1 more)

### Community 66 - "ProjectRepositoryTest"
Cohesion: 0.25
Nodes (8): ADR-0003: Enum-based workflow states, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02), Superseded (2026-12-15)

### Community 67 - "ADR-0012-layered-architecture.md"
Cohesion: 0.29
Nodes (7): ADR-0004: Separate JPA entity and domain model, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded

### Community 68 - "ADR-0016: One local user until Spring Security"
Cohesion: 0.25
Nodes (8): ADR-0014: Introduce the `users` table ahead of Spring Security, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-03), Implementation note (2026-12-15)

### Community 69 - "Kanban Board — Agent Guide"
Cohesion: 0.18
Nodes (10): Architecture law (Layered), Commands, graphify, Harness, Kanban Board — Agent Guide, Learning goals (Spring internals), Non-negotiables, Out of scope for the MVP (+2 more)

### Community 70 - "ADR-0017: Hibernate-generated IDs and entity-owned timestamps"
Cohesion: 0.29
Nodes (7): ADR-0017: Hibernate-generated IDs and entity-owned timestamps, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15)

### Community 71 - "ADR-0020: Human-readable ticket keys and per-project numbering"
Cohesion: 0.40
Nodes (5): ADR-0020: Human-readable ticket keys and per-project numbering, Alternatives considered, Consequences, Context, Decision

### Community 72 - "UpdateProjectRequest"
Cohesion: 0.22
Nodes (3): UpdateProjectRequest, UpdateTaskRequest, WorkflowStateInput

### Community 73 - "WorkflowStateResponse"
Cohesion: 0.19
Nodes (8): Phase 4 — REST API (delivered before phase 3), CreatedResponse, ProjectEditForm, WorkflowStateRow, ProjectResponse, ProjectSummaryResponse, WorkflowStateResponse, ProjectPrefixAlreadyUsedException

### Community 74 - "on"
Cohesion: 0.25
Nodes (7): ADR-0001: Clean Architecture with inward dependencies, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded

### Community 75 - "LocalCurrentUserProvider"
Cohesion: 0.29
Nodes (6): ADR-0002: Single Gradle module, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 76 - "dev-db.sh"
Cohesion: 0.14
Nodes (13): ADR-0005: Transaction boundary via decorators, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded, ADR-0012: Spring Boot Layered Architecture (+5 more)

### Community 77 - "verify-architecture.sh"
Cohesion: 0.29
Nodes (6): ADR-0006: Integration testing without Docker, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 78 - "build.gradle"
Cohesion: 0.29
Nodes (7): ADR-0008: Priority enum persisted as a string, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02)

### Community 81 - "controller/package-info.java"
Cohesion: 0.29
Nodes (6): ADR-0013: Constructor injection only, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 82 - "dto/package-info.java"
Cohesion: 0.29
Nodes (7): ADR-0015: Projects belong to a user, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15)

### Community 84 - "model/package-info.java"
Cohesion: 0.29
Nodes (7): ADR-0018: Version the JSON API in the URL, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded for the pre-release window (2026-12-15)

### Community 85 - "repository/package-info.java"
Cohesion: 0.29
Nodes (6): ADR-000N: <short decision title>, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 86 - "Project"
Cohesion: 0.33
Nodes (6): ADR-0010: JSON REST API replaces the server-rendered UI, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 87 - "ADR-0011: Thymeleaf UI plus JSON REST API over one core"
Cohesion: 0.29
Nodes (7): ADR-0011: Thymeleaf UI plus JSON REST API over one core, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02)

### Community 88 - "ADR-0019: Per-project workflow states"
Cohesion: 0.33
Nodes (6): ADR-0019: Per-project workflow states, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 89 - "5. Web UI (Thymeleaf)"
Cohesion: 0.29
Nodes (7): 5. Web UI (Thymeleaf), Accessibility and UX, Form DTOs (`dto`), Page model contract, Page routes, Pages and templates, Static assets

### Community 90 - "ADR-0023: Drag-and-drop and within-column task reordering"
Cohesion: 0.33
Nodes (6): ADR-0023: Drag-and-drop and within-column task reordering, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 91 - "ADR-0022: Evolve `/api/v1` in place before the first release"
Cohesion: 0.33
Nodes (6): ADR-0022: Evolve `/api/v1` in place before the first release, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 93 - "6. REST API"
Cohesion: 0.50
Nodes (4): 6. REST API, Error format (RFC 9457), Request DTOs (`dto`), Response DTOs (`dto`)

## Knowledge Gaps
- **12 isolated node(s):** `BUG`, `ENHANCEMENT`, `EPIC`, `STORY`, `SUB_TASK` (+7 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 364 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **43 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Architecture Overview` connect `UserRepository` to `User`, `ProjectService`?**
  _High betweenness centrality (0.074) - this node is a cross-community bridge._
- **Are the 11 inferred relationships involving `Priority` (e.g. with `Non-negotiables` and `Decision`) actually correct?**
  _`Priority` has 11 INFERRED edges - model-reasoned connections that need verification._
- **What connects `BUG`, `ENHANCEMENT`, `EPIC` to the rest of the system?**
  _12 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Task Data Transfer Objects` be split into smaller, more focused modules?**
  _Cohesion score 0.06895424836601308 - nodes in this community are weakly interconnected._
- **Why does `CurrentUserProvider` connect `AppConfig` to `Task Data Transfer Objects`, `Project`, `UserRepository`, `ProjectRequest`, `TaskServiceTest.java`, `ProjectService`, `AccountService`, `TaskPositionLockingTest`, `AccountServiceTest`, `TaskType`, `Definition of Done — MVP`, `Kanban Board — Agent Guide`, `.currentAccount`, `6. REST API`?**
  _High betweenness centrality (0.049) - this node is a cross-community bridge._
- **Should `WorkflowState` be split into smaller, more focused modules?**
  _Cohesion score 0.09643605870020965 - nodes in this community are weakly interconnected._
- **Why does `Priority` connect `TaskType` to `Task Data Transfer Objects`, `TaskController.java`, `Project`, `Board Page Controller Tests`, `ProjectPageControllerTest.java`, `notblank`, `uuid`, `UserRepository`, `org.springframework.web.bind.annotation.PostMapping`, `ProjectService`, `org.junit.jupiter.api.Test`, `BoardPageControllerTest.java`, `Kanban Board — Entity Relationship Diagram`, `Kanban Board — Agent Guide`, `UpdateProjectRequest`, `dev-db.sh`?**
  _High betweenness centrality (0.036) - this node is a cross-community bridge._