# Graph Report - kanban-board  (2026-12-21)

## Corpus Check
- 144 files · ~75,051 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 8 file(s) not represented in the graph (top: (none) 4, .example 1, .jar 1)

## Summary
- 1608 nodes · 5056 edges · 97 communities (51 shown, 46 thin omitted)
- Extraction: 81% EXTRACTED · 19% INFERRED · 0% AMBIGUOUS · INFERRED: 954 edges (avg confidence: 0.87)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `91439e41`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Task Data Transfer Objects
- Spring Data JPA Repositories
- TaskController.java
- Project Entity
- Vendor Bootstrap JS Bundle
- Gs
- xn
- Board Page Controller Tests
- Vendor Bootstrap Touch Events
- Test Matchers and Assertions
- Project Listing Layer
- CurrentUserProvider
- Application Configuration
- Board Page Controller
- TaskServiceTest.java
- JPA Entity Annotations
- Task Controller Tests
- Vendor Bootstrap Tooltip
- ProjectResponse
- Vendor Bootstrap Base
- Vendor Bootstrap Dropdown
- Test Application Configuration
- uuid
- TaskPositionLockingTest.java
- AppConfig
- RestExceptionHandler
- TaskNotFoundException
- Text Validation Service
- TaskService
- Vendor Bootstrap Config
- REST API Integration Tests
- App.js Board Interaction
- Vendor Bootstrap Scrollspy
- UserTest.java
- Vendor Bootstrap Template
- qt
- Vendor Bootstrap Collapse
- Vendor Bootstrap Toast
- Local User Bootstrap Runner
- Kanban Board — Plan
- Kanban Board
- Development Guide
- Project Prefix Already Used
- Dev DB Script
- Architecture Guard Script
- fo
- TaskResponse
- Kanban Board — Entity Relationship Diagram
- Vn
- Kanban Board — Agent Guide
- Priority
- hn
- ADR-0007: Project owns an implicit board
- ADR-0003: Enum-based workflow states
- ADR-0004: Separate JPA entity and domain model
- ADR-0014: Introduce the `users` table ahead of Spring Security
- Architecture Overview
- Definition of Done — MVP
- 5. Web UI (Thymeleaf)
- TaskType
- on
- ADR-0001: Clean Architecture with inward dependencies
- ADR-0002: Single Gradle module
- ADR-0005: Transaction boundary via decorators
- ADR-0006: Integration testing without Docker
- ADR-0008: Priority enum persisted as a string
- ADR-0009: Explicit application-level project deletion
- ADR-0011: Thymeleaf UI plus JSON REST API over one core
- ADR-0013: Constructor injection only
- ADR-0015: Projects belong to a user
- ADR-0017: Hibernate-generated IDs and entity-owned timestamps
- ADR-0018: Version the JSON API in the URL
- ADR-000N: <short decision title>
- ADR-0010: JSON REST API replaces the server-rendered UI
- ADR-0012: Spring Boot Layered Architecture
- ADR-0019: Per-project workflow states
- ADR-0022: Evolve `/api/v1` in place before the first release
- ADR-0023: Drag-and-drop and within-column task reordering
- WorkflowStateInUseException
- ADR-0020: Human-readable ticket keys and per-project numbering
- WorkflowStateNotFoundException
- Q
- UpdateTaskRequest
- PriorityTest.java

## God Nodes (most connected - your core abstractions)
1. `Task` - 53 edges
2. `TaskServiceTest` - 51 edges
3. `WorkflowState` - 50 edges
4. `ProjectRequest` - 50 edges
5. `Priority` - 50 edges
6. `Project` - 48 edges
7. `TaskService` - 47 edges
8. `BoardPageControllerTest` - 45 edges
9. `InvalidRequestException` - 43 edges
10. `TaskType` - 42 edges

## Surprising Connections (you probably didn't know these)
- `Status` --references--> `RestExceptionHandler`  [INFERRED]
  AGENTS.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java
- `Compliance` --references--> `RestExceptionHandler`  [INFERRED]
  docs/architecture/ADR-0022-pre-release-api-evolution.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java
- `Error format (RFC 9457)` --references--> `RestExceptionHandler`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java
- `Page error handling` --references--> `PageExceptionHandler`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/controller/PageExceptionHandler.java
- `Decision` --references--> `TaskRepository`  [INFERRED]
  docs/architecture/ADR-0004-separate-jpa-model.md → src/main/java/com/example/kanban/repository/TaskRepository.java

## Import Cycles
- None detected.

## Communities (97 total, 46 thin omitted)

### Community 0 - "Task Data Transfer Objects"
Cohesion: 0.07
Nodes (10): Tasks, 3. Services, Behaviors, MoveTaskRequest, ReorderTaskRequest, TaskRequest, Task, Builder (+2 more)

### Community 1 - "Spring Data JPA Repositories"
Cohesion: 0.06
Nodes (13): ProjectRequest, WorkflowStateRequest, WorkflowStateResponse, WorkflowState, WorkflowStateDefaults, WorkflowStateReconciler, Plan, StateEntry (+5 more)

### Community 2 - "TaskController.java"
Cohesion: 0.16
Nodes (4): ProjectController, TaskController, UserController, CreateProjectRequest

### Community 3 - "Project Entity"
Cohesion: 0.12
Nodes (4): Compliance, Project, ProjectTest, TaskRepositoryTest

### Community 4 - "Vendor Bootstrap JS Bundle"
Cohesion: 0.08
Nodes (48): be(), bi(), Ce(), D(), De(), _e(), ei(), F() (+40 more)

### Community 9 - "Test Matchers and Assertions"
Cohesion: 0.16
Nodes (3): ProjectNotFoundException, BoardControllerTest, UserControllerTest

### Community 10 - "Project Listing Layer"
Cohesion: 0.09
Nodes (3): ProjectSummaryResponse, ProjectTaskCount, ProjectPageControllerTest

### Community 11 - "CurrentUserProvider"
Cohesion: 0.12
Nodes (16): ADR-0021: Read-only user references for assignee, reporter, and tester, Alternatives considered, Compliance, Context, 2. Domain model (JPA entities), Enhancement branch — issue #5 (complete), Enums, Phase 0–1 — complete (environment, foundation, architecture; PR #1) (+8 more)

### Community 13 - "Application Configuration"
Cohesion: 0.06
Nodes (33): name, cachecontrol, must-revalidate, no-cache, driver-class-name, password, url, username (+25 more)

### Community 14 - "Board Page Controller"
Cohesion: 0.16
Nodes (6): BoardPageController, ProjectEditRequests, ProjectPageController, WorkflowStateRow, ProjectForm, TaskForm

### Community 16 - "JPA Entity Annotations"
Cohesion: 0.17
Nodes (6): Decision, Invariants and rules, User, UserRole, ADMIN, USER

### Community 17 - "Task Controller Tests"
Cohesion: 0.09
Nodes (3): CreatedResponse, ProjectControllerTest, TaskControllerTest

### Community 19 - "ProjectResponse"
Cohesion: 0.15
Nodes (10): Consequences, 6. REST API, Error format (RFC 9457), Phase 4 — REST API (delivered before phase 3), Request DTOs (`dto`), Response DTOs (`dto`), ProjectResponse, UpdateProjectRequest (+2 more)

### Community 23 - "Test Application Configuration"
Cohesion: 0.10
Nodes (19): password, url, username, enabled, ddl-auto, jdbc, time_zone, hibernate (+11 more)

### Community 24 - "uuid"
Cohesion: 0.11
Nodes (6): Phase 3 — Web UI, BoardColumnResponse, BoardResponse, MoveTaskForm, ProjectEditForm, ReorderTaskForm

### Community 25 - "TaskPositionLockingTest.java"
Cohesion: 0.11
Nodes (7): KanbanBoardApplicationTests, ProjectRepositoryTest, UserRepositoryTest, ProjectPrefixConcurrencyTest, TaskPositionLockingTest, TicketNumberConcurrencyTest, LocalUserFixture

### Community 26 - "AppConfig"
Cohesion: 0.19
Nodes (8): ADR-0016: One local user until Spring Security, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), AppConfig

### Community 30 - "TaskService"
Cohesion: 0.14
Nodes (11): Layered package mapping, Responsibilities, Architecture, Phase 2 — Backend, ProjectRepository, TaskRepository, UserRepository, WorkflowStateRepository (+3 more)

### Community 33 - "App.js Board Interaction"
Cohesion: 0.29
Nodes (12): addStateRow(), cardsIn(), cleanupDrag(), clearDropState(), dropIndexFor(), initStateBuilder(), moveStateRow(), removeIndicator() (+4 more)

### Community 41 - "Kanban Board — Plan"
Cohesion: 0.14
Nodes (13): 10. Testing summary, 11. Definition of done (MVP), 12. Out of scope, 13. Working agreement, 1. Product scope, 4. Database schema (V1–V7), 7. JPQL query inventory, 8. Roadmap and gates (+5 more)

### Community 42 - "Kanban Board"
Cohesion: 0.14
Nodes (13): Commands, Configuration, Database notes, Documentation, IDE run button (the Play button), Kanban Board, Project layout, Quick start (terminal or any tool) (+5 more)

### Community 43 - "Development Guide"
Cohesion: 0.10
Nodes (17): API, Build, Database, Development Guide, Environment variables, IDE, IDE run button (the Play button), Layout (+9 more)

### Community 60 - "Kanban Board — Entity Relationship Diagram"
Cohesion: 0.17
Nodes (12): Enum and role storage, Indexes and unique constraints, Kanban Board — Entity Relationship Diagram, Mermaid ERD, Migration history, `projects`, Relationships, Source (+4 more)

### Community 62 - "Kanban Board — Agent Guide"
Cohesion: 0.18
Nodes (10): Architecture law (Layered), Commands, graphify, Harness, Kanban Board — Agent Guide, Learning goals (Spring internals), Non-negotiables, Out of scope for the MVP (+2 more)

### Community 63 - "Priority"
Cohesion: 0.22
Nodes (6): CreateTaskRequest, Priority, HIGH, LOW, MEDIUM, URGENT

### Community 65 - "ADR-0007: Project owns an implicit board"
Cohesion: 0.22
Nodes (9): ADR-0007: Project owns an implicit board, Alternatives considered, Amended by ADR-0019 (2026-12-15), Compliance, Consequences, Context, Decision, Implementation note (2026-12-02) (+1 more)

### Community 66 - "ADR-0003: Enum-based workflow states"
Cohesion: 0.25
Nodes (8): ADR-0003: Enum-based workflow states, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02), Superseded (2026-12-15)

### Community 67 - "ADR-0004: Separate JPA entity and domain model"
Cohesion: 0.25
Nodes (7): ADR-0004: Separate JPA entity and domain model, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded

### Community 68 - "ADR-0014: Introduce the `users` table ahead of Spring Security"
Cohesion: 0.25
Nodes (8): ADR-0014: Introduce the `users` table ahead of Spring Security, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-03), Implementation note (2026-12-15)

### Community 69 - "Architecture Overview"
Cohesion: 0.25
Nodes (8): Architecture Overview, Cross-cutting concerns, Decisions, Dependency matrix, Extended later, Layers, Package map, Request flows

### Community 70 - "Definition of Done — MVP"
Cohesion: 0.25
Nodes (7): Definition of Done — MVP, Known constraints (documented, not defects), Projects, Quality and documentation, REST contract, Verification commands, Web UI

### Community 71 - "5. Web UI (Thymeleaf)"
Cohesion: 0.25
Nodes (8): 5. Web UI (Thymeleaf), Accessibility and UX, Form DTOs (`dto`), Page error handling, Page model contract, Page routes, Pages and templates, Static assets

### Community 72 - "TaskType"
Cohesion: 0.25
Nodes (7): TaskType, BUG, ENHANCEMENT, EPIC, STORY, SUB_TASK, TASK

### Community 74 - "ADR-0001: Clean Architecture with inward dependencies"
Cohesion: 0.29
Nodes (7): ADR-0001: Clean Architecture with inward dependencies, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded

### Community 75 - "ADR-0002: Single Gradle module"
Cohesion: 0.29
Nodes (6): ADR-0002: Single Gradle module, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 76 - "ADR-0005: Transaction boundary via decorators"
Cohesion: 0.29
Nodes (7): ADR-0005: Transaction boundary via decorators, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded

### Community 77 - "ADR-0006: Integration testing without Docker"
Cohesion: 0.29
Nodes (6): ADR-0006: Integration testing without Docker, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 78 - "ADR-0008: Priority enum persisted as a string"
Cohesion: 0.29
Nodes (7): ADR-0008: Priority enum persisted as a string, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02)

### Community 79 - "ADR-0009: Explicit application-level project deletion"
Cohesion: 0.29
Nodes (7): ADR-0009: Explicit application-level project deletion, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02)

### Community 80 - "ADR-0011: Thymeleaf UI plus JSON REST API over one core"
Cohesion: 0.29
Nodes (7): ADR-0011: Thymeleaf UI plus JSON REST API over one core, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02)

### Community 81 - "ADR-0013: Constructor injection only"
Cohesion: 0.29
Nodes (6): ADR-0013: Constructor injection only, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 82 - "ADR-0015: Projects belong to a user"
Cohesion: 0.29
Nodes (7): ADR-0015: Projects belong to a user, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15)

### Community 83 - "ADR-0017: Hibernate-generated IDs and entity-owned timestamps"
Cohesion: 0.29
Nodes (7): ADR-0017: Hibernate-generated IDs and entity-owned timestamps, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15)

### Community 84 - "ADR-0018: Version the JSON API in the URL"
Cohesion: 0.29
Nodes (7): ADR-0018: Version the JSON API in the URL, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded for the pre-release window (2026-12-15)

### Community 85 - "ADR-000N: <short decision title>"
Cohesion: 0.29
Nodes (6): ADR-000N: <short decision title>, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 86 - "ADR-0010: JSON REST API replaces the server-rendered UI"
Cohesion: 0.33
Nodes (6): ADR-0010: JSON REST API replaces the server-rendered UI, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 87 - "ADR-0012: Spring Boot Layered Architecture"
Cohesion: 0.33
Nodes (6): ADR-0012: Spring Boot Layered Architecture, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 88 - "ADR-0019: Per-project workflow states"
Cohesion: 0.33
Nodes (6): ADR-0019: Per-project workflow states, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 89 - "ADR-0022: Evolve `/api/v1` in place before the first release"
Cohesion: 0.33
Nodes (6): ADR-0022: Evolve `/api/v1` in place before the first release, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 90 - "ADR-0023: Drag-and-drop and within-column task reordering"
Cohesion: 0.33
Nodes (6): ADR-0023: Drag-and-drop and within-column task reordering, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 92 - "ADR-0020: Human-readable ticket keys and per-project numbering"
Cohesion: 0.40
Nodes (5): ADR-0020: Human-readable ticket keys and per-project numbering, Alternatives considered, Consequences, Context, Decision

## Knowledge Gaps
- **12 isolated node(s):** `ADMIN`, `USER`, `HIGH`, `LOW`, `MEDIUM` (+7 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 347 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **46 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Architecture Overview` connect `Architecture Overview` to `JPA Entity Annotations`, `architecture/README.md`, `TaskService`?**
  _High betweenness centrality (0.056) - this node is a cross-community bridge._
- **What connects `ADMIN`, `USER`, `HIGH` to the rest of the system?**
  _12 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Task Data Transfer Objects` be split into smaller, more focused modules?**
  _Cohesion score 0.06846662109820005 - nodes in this community are weakly interconnected._
- **Why does `TaskRepository` connect `TaskService` to `Task Data Transfer Objects`, `Spring Data JPA Repositories`, `Project Entity`, `Project Listing Layer`, `TaskServiceTest.java`, `uuid`, `TaskPositionLockingTest.java`, `ADR-0007: Project owns an implicit board`, `ADR-0004: Separate JPA entity and domain model`?**
  _High betweenness centrality (0.037) - this node is a cross-community bridge._
- **Should `Spring Data JPA Repositories` be split into smaller, more focused modules?**
  _Cohesion score 0.05952380952380952 - nodes in this community are weakly interconnected._
- **Why does `Priority` connect `Priority` to `Task Data Transfer Objects`, `Project Entity`, `Board Page Controller Tests`, `Test Matchers and Assertions`, `CurrentUserProvider`, `notblank`, `Board Page Controller`, `TaskServiceTest.java`, `JPA Entity Annotations`, `Task Controller Tests`, `uuid`, `TaskPositionLockingTest.java`, `TaskService`, `Kanban Board`, `TaskResponse`, `Kanban Board — Entity Relationship Diagram`, `Kanban Board — Agent Guide`, `TaskType`, `ADR-0012: Spring Boot Layered Architecture`, `UpdateTaskRequest`?**
  _High betweenness centrality (0.036) - this node is a cross-community bridge._
- **Should `Project Entity` be split into smaller, more focused modules?**
  _Cohesion score 0.1196808510638298 - nodes in this community are weakly interconnected._