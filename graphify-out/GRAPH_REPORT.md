# Graph Report - kanban-board  (2026-12-28)

## Corpus Check
- 183 files · ~97,040 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 8 file(s) not represented in the graph (top: (none) 4, .example 1, .jar 1)

## Summary
- 1749 nodes · 5559 edges · 95 communities (51 shown, 44 thin omitted)
- Extraction: 80% EXTRACTED · 20% INFERRED · 0% AMBIGUOUS · INFERRED: 1093 edges (avg confidence: 0.87)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `f3c0e6f5`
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
- uuid
- Project Listing Layer
- AccountPageController.java
- notblank
- Application Configuration
- AccountPageController.java
- ot
- .findById
- list
- us
- UserRepository
- Vendor Bootstrap Base
- Test Application Configuration
- org.springframework.web.bind.annotation.PostMapping
- TaskPositionLockingTest.java
- ProjectRequest
- RestExceptionHandler
- Text Validation Service
- ProjectService
- W
- REST API Integration Tests
- App.js Board Interaction
- Vendor Bootstrap Scrollspy
- org.junit.jupiter.api.Test
- TaskType
- org.springframework.transaction.annotation.Transactional
- AccountService
- Zn
- AppConfig
- Kanban Board — Plan
- Kanban Board — Entity Relationship Diagram
- SecurityIntegrationTest
- AccountServiceTest
- Dev DB Script
- Architecture Guard Script
- ADR-0017: Hibernate-generated IDs and entity-owned timestamps
- .getProject
- Gi
- UserRole
- AdminPageControllerTest
- AccountService
- Definition of Done — MVP
- .getName
- CurrentUserProvider
- ProjectRepositoryTest
- ADR-0012-layered-architecture.md
- ADR-0016: One local user until Spring Security
- Kanban Board — Agent Guide
- Architecture Overview
- TaskPositionLockingTest
- Priority
- ProjectPrefixAlreadyUsedException
- ADR-0001: Clean Architecture with inward dependencies
- LocalCurrentUserProvider
- ADR-0012: Spring Boot Layered Architecture
- verify-architecture.sh
- build.gradle
- on
- ChangePasswordRequest
- controller/package-info.java
- dto/package-info.java
- ADR-0009: Explicit application-level project deletion
- model/package-info.java
- repository/package-info.java
- Project
- ADR-0011: Thymeleaf UI plus JSON REST API over one core
- ADR-0019: Per-project workflow states
- ADR-0023: Drag-and-drop and within-column task reordering
- ADR-0022: Evolve `/api/v1` in place before the first release
- Phase 4 — REST API (delivered before phase 3)
- Q

## God Nodes (most connected - your core abstractions)
1. `TaskServiceTest` - 51 edges
2. `ProjectRequest` - 50 edges
3. `Priority` - 48 edges
4. `TaskService` - 47 edges
5. `AccountServiceTest` - 46 edges
6. `BoardPageControllerTest` - 45 edges
7. `Task` - 44 edges
8. `WorkflowState` - 42 edges
9. `Project` - 41 edges
10. `UserRepository` - 40 edges

## Surprising Connections (you probably didn't know these)
- `Architecture law (Layered)` --references--> `UserRepository`  [INFERRED]
  AGENTS.md → src/main/java/com/example/kanban/repository/UserRepository.java
- `Implementation note (2026-12-15)` --references--> `UserRepository`  [INFERRED]
  docs/architecture/ADR-0014-users-table-ahead-of-spring-security.md → src/main/java/com/example/kanban/repository/UserRepository.java
- `Dependency matrix` --references--> `UserRepository`  [INFERRED]
  docs/architecture/README.md → src/main/java/com/example/kanban/repository/UserRepository.java
- `Status` --references--> `RestExceptionHandler`  [INFERRED]
  AGENTS.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java
- `Compliance` --references--> `RestExceptionHandler`  [INFERRED]
  docs/architecture/ADR-0022-pre-release-api-evolution.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java

## Import Cycles
- None detected.

## Communities (95 total, 44 thin omitted)

### Community 0 - "Task Data Transfer Objects"
Cohesion: 0.06
Nodes (8): MoveTaskRequest, ReorderTaskRequest, Task, Builder, TaskService, TaskTest, TaskRepositoryTest, TaskServiceTest

### Community 1 - "WorkflowState"
Cohesion: 0.08
Nodes (10): WorkflowStateResponse, WorkflowState, WorkflowStateDefaults, WorkflowStateReconciler, Plan, StateEntry, WorkflowStateTest, WorkflowStateRepositoryTest (+2 more)

### Community 2 - "TaskController.java"
Cohesion: 0.12
Nodes (6): BoardController, ProjectController, TaskController, UserController, CreateProjectRequest, CreateTaskRequest

### Community 3 - "Project"
Cohesion: 0.08
Nodes (15): ADR-0017: Hibernate-generated IDs and entity-owned timestamps, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), ADR-0020: Human-readable ticket keys and per-project numbering (+7 more)

### Community 4 - "Vendor Bootstrap JS Bundle"
Cohesion: 0.08
Nodes (48): be(), bi(), Ce(), D(), De(), _e(), ei(), F() (+40 more)

### Community 7 - "Board Page Controller Tests"
Cohesion: 0.13
Nodes (4): BoardColumnResponse, BoardResponse, TaskResponse, BoardPageControllerTest

### Community 9 - "uuid"
Cohesion: 0.07
Nodes (6): UserSummaryResponse, ProjectNotFoundException, WorkflowStateInUseException, WorkflowStateNotFoundException, BoardControllerTest, UserControllerTest

### Community 10 - "Project Listing Layer"
Cohesion: 0.10
Nodes (3): ProjectSummaryResponse, ProjectTaskCount, ProjectPageControllerTest

### Community 11 - "AccountPageController.java"
Cohesion: 0.14
Nodes (4): AuthPageController, ProjectEditRequests, ProjectPageController, ProjectForm

### Community 13 - "Application Configuration"
Cohesion: 0.06
Nodes (33): name, cachecontrol, must-revalidate, no-cache, driver-class-name, password, url, username (+25 more)

### Community 17 - "list"
Cohesion: 0.16
Nodes (3): ProjectEditForm, WorkflowStateRow, ProjectResponse

### Community 18 - "us"
Cohesion: 0.06
Nodes (4): d(), _s, us, Vi

### Community 19 - "UserRepository"
Cohesion: 0.13
Nodes (12): ADR-0021: Read-only user references for assignee, reporter, and tester, Alternatives considered, Compliance, Consequences, Context, Decision, 9. Decisions, Deltas from `kanban-plan.pdf` (+4 more)

### Community 23 - "Test Application Configuration"
Cohesion: 0.10
Nodes (19): password, url, username, enabled, ddl-auto, jdbc, time_zone, hibernate (+11 more)

### Community 24 - "org.springframework.web.bind.annotation.PostMapping"
Cohesion: 0.19
Nodes (6): Phase 3 — Web UI, BoardPageController, MoveTaskForm, ReorderTaskForm, TaskForm, UserService

### Community 25 - "TaskPositionLockingTest.java"
Cohesion: 0.13
Nodes (5): KanbanBoardApplicationTests, ProjectRepositoryTest, UserRepositoryTest, ProjectPrefixConcurrencyTest, TicketNumberConcurrencyTest

### Community 26 - "ProjectRequest"
Cohesion: 0.16
Nodes (3): ProjectRequest, WorkflowStateRequest, ProjectServiceTest

### Community 29 - "Text Validation Service"
Cohesion: 0.15
Nodes (4): Invariants and rules, InvalidRequestException, TextValidation, TextValidationTest

### Community 30 - "ProjectService"
Cohesion: 0.19
Nodes (15): Layered package mapping, Responsibilities, Architecture, 3. Services, Behaviors, Enhancement branch — issue #5 (complete), Phase 0–1 — complete (environment, foundation, architecture; PR #1), Phase 2 — Backend (+7 more)

### Community 33 - "App.js Board Interaction"
Cohesion: 0.29
Nodes (12): addStateRow(), cardsIn(), cleanupDrag(), clearDropState(), dropIndexFor(), initStateBuilder(), moveStateRow(), removeIndicator() (+4 more)

### Community 35 - "org.junit.jupiter.api.Test"
Cohesion: 0.07
Nodes (5): CreatedResponse, TaskNotFoundException, ProjectControllerTest, TaskControllerTest, PriorityTest

### Community 36 - "TaskType"
Cohesion: 0.17
Nodes (12): 2. Domain model (JPA entities), Enums, Project, Task, WorkflowState, TaskType, BUG, ENHANCEMENT (+4 more)

### Community 40 - "AppConfig"
Cohesion: 0.17
Nodes (8): ADR-0016: One local user until Spring Security, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), AppConfig

### Community 41 - "Kanban Board — Plan"
Cohesion: 0.09
Nodes (21): 10. Testing summary, 11. Definition of done (MVP), 12. Out of scope, 13. Working agreement, 1. Product scope, 4. Database schema (V1–V7), 5. Web UI (Thymeleaf), 6. REST API (+13 more)

### Community 42 - "Kanban Board — Entity Relationship Diagram"
Cohesion: 0.14
Nodes (13): Commands, Configuration, Database notes, Documentation, IDE run button (the Play button), Kanban Board, Project layout, Quick start (terminal or any tool) (+5 more)

### Community 43 - "SecurityIntegrationTest"
Cohesion: 0.10
Nodes (17): API, Build, Database, Development Guide, Environment variables, IDE, IDE run button (the Play button), Layout (+9 more)

### Community 60 - "UserRole"
Cohesion: 0.12
Nodes (16): Enum and role storage, Indexes and unique constraints, Kanban Board — Entity Relationship Diagram, Mermaid ERD, Migration history, `projects`, Relationships, Source (+8 more)

### Community 63 - "Definition of Done — MVP"
Cohesion: 0.22
Nodes (8): Definition of Done — MVP, Known constraints (documented, not defects), Projects, Quality and documentation, REST contract, Tasks, Verification commands, Web UI

### Community 65 - "CurrentUserProvider"
Cohesion: 0.22
Nodes (9): ADR-0007: Project owns an implicit board, Alternatives considered, Amended by ADR-0019 (2026-12-15), Compliance, Consequences, Context, Decision, Implementation note (2026-12-02) (+1 more)

### Community 66 - "ProjectRepositoryTest"
Cohesion: 0.25
Nodes (8): ADR-0003: Enum-based workflow states, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02), Superseded (2026-12-15)

### Community 67 - "ADR-0012-layered-architecture.md"
Cohesion: 0.25
Nodes (7): ADR-0004: Separate JPA entity and domain model, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded

### Community 68 - "ADR-0016: One local user until Spring Security"
Cohesion: 0.25
Nodes (8): ADR-0014: Introduce the `users` table ahead of Spring Security, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-03), Implementation note (2026-12-15)

### Community 69 - "Kanban Board — Agent Guide"
Cohesion: 0.18
Nodes (10): Architecture law (Layered), Commands, graphify, Harness, Kanban Board — Agent Guide, Learning goals (Spring internals), Non-negotiables, Out of scope for the MVP (+2 more)

### Community 70 - "Architecture Overview"
Cohesion: 0.25
Nodes (8): Architecture Overview, Cross-cutting concerns, Decisions, Dependency matrix, Extended later, Layers, Package map, Request flows

### Community 72 - "Priority"
Cohesion: 0.22
Nodes (6): UpdateTaskRequest, Priority, HIGH, LOW, MEDIUM, URGENT

### Community 74 - "ADR-0001: Clean Architecture with inward dependencies"
Cohesion: 0.13
Nodes (14): ADR-0001: Clean Architecture with inward dependencies, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded, ADR-0005: Transaction boundary via decorators (+6 more)

### Community 75 - "LocalCurrentUserProvider"
Cohesion: 0.29
Nodes (6): ADR-0002: Single Gradle module, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 76 - "ADR-0012: Spring Boot Layered Architecture"
Cohesion: 0.33
Nodes (6): ADR-0012: Spring Boot Layered Architecture, Alternatives considered, Compliance, Consequences, Context, Decision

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

### Community 83 - "ADR-0009: Explicit application-level project deletion"
Cohesion: 0.29
Nodes (7): ADR-0009: Explicit application-level project deletion, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02)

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

### Community 90 - "ADR-0023: Drag-and-drop and within-column task reordering"
Cohesion: 0.33
Nodes (6): ADR-0023: Drag-and-drop and within-column task reordering, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 91 - "ADR-0022: Evolve `/api/v1` in place before the first release"
Cohesion: 0.33
Nodes (6): ADR-0022: Evolve `/api/v1` in place before the first release, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 93 - "Phase 4 — REST API (delivered before phase 3)"
Cohesion: 0.60
Nodes (3): Phase 4 — REST API (delivered before phase 3), UpdateProjectRequest, WorkflowStateInput

## Knowledge Gaps
- **12 isolated node(s):** `HIGH`, `LOW`, `MEDIUM`, `URGENT`, `BUG` (+7 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 364 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **44 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Architecture Overview` connect `Architecture Overview` to `User`, `Text Validation Service`, `ProjectService`?**
  _High betweenness centrality (0.059) - this node is a cross-community bridge._
- **Are the 11 inferred relationships involving `Priority` (e.g. with `Non-negotiables` and `Decision`) actually correct?**
  _`Priority` has 11 INFERRED edges - model-reasoned connections that need verification._
- **What connects `HIGH`, `LOW`, `MEDIUM` to the rest of the system?**
  _12 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Task Data Transfer Objects` be split into smaller, more focused modules?**
  _Cohesion score 0.057647343384665 - nodes in this community are weakly interconnected._
- **Why does `UserRepository` connect `UserRepository` to `uuid`, `.findById`, `list`, `org.springframework.web.bind.annotation.PostMapping`, `TaskPositionLockingTest.java`, `org.springframework.data.jpa.repository.Query`, `Text Validation Service`, `ProjectService`, `AccountServiceTest`, `UserRole`, `AccountService`, `ADR-0016: One local user until Spring Security`, `Kanban Board — Agent Guide`, `Architecture Overview`, `ChangePasswordRequest`?**
  _High betweenness centrality (0.034) - this node is a cross-community bridge._
- **Should `WorkflowState` be split into smaller, more focused modules?**
  _Cohesion score 0.0819252432155658 - nodes in this community are weakly interconnected._
- **Why does `TaskType` connect `TaskType` to `Task Data Transfer Objects`, `TaskController.java`, `Board Page Controller Tests`, `uuid`, `notblank`, `list`, `org.springframework.web.bind.annotation.PostMapping`, `TaskPositionLockingTest.java`, `Text Validation Service`, `ProjectService`, `Kanban Board — Entity Relationship Diagram`, `.getProject`, `UserRole`, `Kanban Board — Agent Guide`, `Architecture Overview`, `Priority`, `TaskForm.java`?**
  _High betweenness centrality (0.034) - this node is a cross-community bridge._