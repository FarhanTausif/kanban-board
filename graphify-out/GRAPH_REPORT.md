# Graph Report - kanban-board  (2026-12-28)

## Corpus Check
- 183 files · ~97,251 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 8 file(s) not represented in the graph (top: (none) 4, .example 1, .jar 1)

## Summary
- 1769 nodes · 5640 edges · 93 communities (44 shown, 49 thin omitted)
- Extraction: 80% EXTRACTED · 20% INFERRED · 0% AMBIGUOUS · INFERRED: 1135 edges (avg confidence: 0.87)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `e69a55bd`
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
- AccountPageController.java
- ProjectControllerTest.java
- User
- us
- UserRepository
- Vendor Bootstrap Base
- .deleteProject
- Test Application Configuration
- org.springframework.web.bind.annotation.PostMapping
- TaskPositionLockingTest.java
- ProjectRequest
- Text Validation Service
- ProjectService
- Zn
- REST API Integration Tests
- App.js Board Interaction
- Vendor Bootstrap Scrollspy
- org.junit.jupiter.api.Test
- UserSummaryResponse
- org.springframework.transaction.annotation.Transactional
- CurrentUserProvider
- Kanban Board — Plan
- Kanban Board — Entity Relationship Diagram
- SecurityIntegrationTest
- AccountServiceTest
- Dev DB Script
- Architecture Guard Script
- ADR-0017: Hibernate-generated IDs and entity-owned timestamps
- .getProject
- WorkflowStateReconciler.java
- Priority
- AdminPageControllerTest
- AccountService
- AuthPageController.java
- .getName
- CurrentUserProvider
- ProjectRepositoryTest
- ADR-0012-layered-architecture.md
- ADR-0016: One local user until Spring Security
- Kanban Board — Agent Guide
- TaskPositionLockingTest
- .withId
- ProjectPrefixAlreadyUsedException
- ADR-0005: Transaction boundary via decorators
- LocalCurrentUserProvider
- ProjectRepositoryTest
- verify-architecture.sh
- build.gradle
- ADR-0001: Clean Architecture with inward dependencies
- ChangePasswordRequest
- controller/package-info.java
- dto/package-info.java
- .countByProject
- model/package-info.java
- repository/package-info.java
- Project
- ADR-0020: Human-readable ticket keys and per-project numbering
- ADR-0019: Per-project workflow states
- ADR-0023: Drag-and-drop and within-column task reordering
- WorkflowStateResponse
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
10. `ProjectService` - 40 edges

## Surprising Connections (you probably didn't know these)
- `Status` --references--> `RestExceptionHandler`  [INFERRED]
  AGENTS.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java
- `Error format (RFC 9457)` --references--> `RestExceptionHandler`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java
- `Page error handling` --references--> `PageExceptionHandler`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/controller/PageExceptionHandler.java
- `Decision` --references--> `TaskRepository`  [INFERRED]
  docs/architecture/ADR-0004-separate-jpa-model.md → src/main/java/com/example/kanban/repository/TaskRepository.java
- `Compliance` --references--> `TaskRepository`  [INFERRED]
  docs/architecture/ADR-0007-project-owns-board.md → src/main/java/com/example/kanban/repository/TaskRepository.java

## Import Cycles
- None detected.

## Communities (93 total, 49 thin omitted)

### Community 0 - "Task Data Transfer Objects"
Cohesion: 0.07
Nodes (9): Compliance, Tasks, 3. Services, Behaviors, MoveTaskRequest, ReorderTaskRequest, Task, TaskService (+1 more)

### Community 1 - "WorkflowState"
Cohesion: 0.09
Nodes (8): WorkflowState, WorkflowStateDefaults, WorkflowStateReconciler, Plan, StateEntry, WorkflowStateTest, WorkflowStateRepositoryTest, WorkflowStateReconcilerTest

### Community 2 - "TaskController.java"
Cohesion: 0.05
Nodes (22): ADR-0011: Thymeleaf UI plus JSON REST API over one core, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02), ADR-0022: Evolve `/api/v1` in place before the first release (+14 more)

### Community 3 - "Project"
Cohesion: 0.09
Nodes (12): ADR-0017: Hibernate-generated IDs and entity-owned timestamps, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), Project (+4 more)

### Community 4 - "Vendor Bootstrap JS Bundle"
Cohesion: 0.08
Nodes (48): be(), bi(), Ce(), D(), De(), _e(), ei(), F() (+40 more)

### Community 7 - "Board Page Controller Tests"
Cohesion: 0.12
Nodes (5): BoardColumnResponse, BoardResponse, TaskResponse, InvalidRequestException, BoardPageControllerTest

### Community 11 - "AccountPageController.java"
Cohesion: 0.18
Nodes (5): ProjectEditRequests, ProjectPageController, ProjectEditForm, WorkflowStateRow, ProjectForm

### Community 12 - "notblank"
Cohesion: 0.16
Nodes (3): Phase 3 — Web UI, MoveTaskForm, ReorderTaskForm

### Community 13 - "Application Configuration"
Cohesion: 0.06
Nodes (33): name, cachecontrol, must-revalidate, no-cache, driver-class-name, password, url, username (+25 more)

### Community 18 - "us"
Cohesion: 0.06
Nodes (4): d(), _s, us, Vi

### Community 19 - "UserRepository"
Cohesion: 0.15
Nodes (4): Decision, Invariants and rules, UserRepository, UserRepositoryTest

### Community 22 - ".deleteProject"
Cohesion: 0.16
Nodes (7): ADR-0009: Explicit application-level project deletion, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02)

### Community 23 - "Test Application Configuration"
Cohesion: 0.10
Nodes (19): password, url, username, enabled, ddl-auto, jdbc, time_zone, hibernate (+11 more)

### Community 26 - "ProjectRequest"
Cohesion: 0.17
Nodes (3): ProjectRequest, WorkflowStateRequest, ProjectServiceTest

### Community 30 - "ProjectService"
Cohesion: 0.14
Nodes (14): Layered package mapping, Architecture, Definition of Done — MVP, Known constraints (documented, not defects), Projects, Quality and documentation, REST contract, Verification commands (+6 more)

### Community 31 - "Zn"
Cohesion: 0.06
Nodes (5): Gi, on(), ot, W, Zn

### Community 33 - "App.js Board Interaction"
Cohesion: 0.29
Nodes (12): addStateRow(), cardsIn(), cleanupDrag(), clearDropState(), dropIndexFor(), initStateBuilder(), moveStateRow(), removeIndicator() (+4 more)

### Community 35 - "org.junit.jupiter.api.Test"
Cohesion: 0.07
Nodes (4): WorkflowStateNotFoundException, ProjectControllerTest, TaskControllerTest, PriorityTest

### Community 36 - "UserSummaryResponse"
Cohesion: 0.18
Nodes (4): UserSummaryResponse, UserService, UserControllerTest, UserServiceTest

### Community 40 - "CurrentUserProvider"
Cohesion: 0.08
Nodes (28): ADR-0016: One local user until Spring Security, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), ADR-0021: Read-only user references for assignee, reporter, and tester (+20 more)

### Community 41 - "Kanban Board — Plan"
Cohesion: 0.09
Nodes (21): 10. Testing summary, 11. Definition of done (MVP), 12. Out of scope, 13. Working agreement, 1. Product scope, 4. Database schema (V1–V7), 5. Web UI (Thymeleaf), 7. JPQL query inventory (+13 more)

### Community 42 - "Kanban Board — Entity Relationship Diagram"
Cohesion: 0.14
Nodes (13): Commands, Configuration, Database notes, Documentation, IDE run button (the Play button), Kanban Board, Project layout, Quick start (terminal or any tool) (+5 more)

### Community 43 - "SecurityIntegrationTest"
Cohesion: 0.10
Nodes (17): API, Build, Database, Development Guide, Environment variables, IDE, IDE run button (the Play button), Layout (+9 more)

### Community 60 - "Priority"
Cohesion: 0.06
Nodes (34): Enum and role storage, Indexes and unique constraints, Kanban Board — Entity Relationship Diagram, Mermaid ERD, Migration history, `projects`, Relationships, Source (+26 more)

### Community 62 - "AccountService"
Cohesion: 0.11
Nodes (3): AccountService, AccountPageControllerTest, AuthPageControllerTest

### Community 65 - "CurrentUserProvider"
Cohesion: 0.22
Nodes (9): ADR-0007: Project owns an implicit board, Alternatives considered, Amended by ADR-0019 (2026-12-15), Compliance, Consequences, Context, Decision, Implementation note (2026-12-02) (+1 more)

### Community 66 - "ProjectRepositoryTest"
Cohesion: 0.25
Nodes (8): ADR-0003: Enum-based workflow states, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02), Superseded (2026-12-15)

### Community 67 - "ADR-0012-layered-architecture.md"
Cohesion: 0.14
Nodes (13): ADR-0004: Separate JPA entity and domain model, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded, ADR-0012: Spring Boot Layered Architecture (+5 more)

### Community 68 - "ADR-0016: One local user until Spring Security"
Cohesion: 0.25
Nodes (8): ADR-0014: Introduce the `users` table ahead of Spring Security, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-03), Implementation note (2026-12-15)

### Community 69 - "Kanban Board — Agent Guide"
Cohesion: 0.18
Nodes (10): Architecture law (Layered), Commands, graphify, Harness, Kanban Board — Agent Guide, Learning goals (Spring internals), Non-negotiables, Out of scope for the MVP (+2 more)

### Community 74 - "ADR-0005: Transaction boundary via decorators"
Cohesion: 0.25
Nodes (7): ADR-0005: Transaction boundary via decorators, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded

### Community 75 - "LocalCurrentUserProvider"
Cohesion: 0.29
Nodes (6): ADR-0002: Single Gradle module, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 77 - "verify-architecture.sh"
Cohesion: 0.29
Nodes (6): ADR-0006: Integration testing without Docker, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 78 - "build.gradle"
Cohesion: 0.29
Nodes (7): ADR-0008: Priority enum persisted as a string, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02)

### Community 79 - "ADR-0001: Clean Architecture with inward dependencies"
Cohesion: 0.29
Nodes (7): ADR-0001: Clean Architecture with inward dependencies, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded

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

### Community 87 - "ADR-0020: Human-readable ticket keys and per-project numbering"
Cohesion: 0.40
Nodes (5): ADR-0020: Human-readable ticket keys and per-project numbering, Alternatives considered, Consequences, Context, Decision

### Community 88 - "ADR-0019: Per-project workflow states"
Cohesion: 0.33
Nodes (6): ADR-0019: Per-project workflow states, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 90 - "ADR-0023: Drag-and-drop and within-column task reordering"
Cohesion: 0.33
Nodes (6): ADR-0023: Drag-and-drop and within-column task reordering, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 93 - "WorkflowStateResponse"
Cohesion: 0.19
Nodes (10): 6. REST API, Error format (RFC 9457), Phase 4 — REST API (delivered before phase 3), Request DTOs (`dto`), Response DTOs (`dto`), ProjectResponse, ProjectSummaryResponse, UpdateProjectRequest (+2 more)

## Knowledge Gaps
- **12 isolated node(s):** `BUG`, `ENHANCEMENT`, `EPIC`, `STORY`, `SUB_TASK` (+7 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 366 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **49 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Architecture Overview` connect `CurrentUserProvider` to `UserRepository`, `User`?**
  _High betweenness centrality (0.070) - this node is a cross-community bridge._
- **Are the 11 inferred relationships involving `Priority` (e.g. with `Non-negotiables` and `Decision`) actually correct?**
  _`Priority` has 11 INFERRED edges - model-reasoned connections that need verification._
- **What connects `BUG`, `ENHANCEMENT`, `EPIC` to the rest of the system?**
  _12 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Task Data Transfer Objects` be split into smaller, more focused modules?**
  _Cohesion score 0.068 - nodes in this community are weakly interconnected._
- **Why does `Priority` connect `Priority` to `Task Data Transfer Objects`, `TaskController.java`, `Project`, `Board Page Controller Tests`, `ProjectServiceTest.java`, `notblank`, `ProjectControllerTest.java`, `uuid`, `UserRepository`, `org.springframework.web.bind.annotation.PostMapping`, `TaskPositionLockingTest.java`, `BoardPageControllerTest.java`, `ProjectService`, `org.junit.jupiter.api.Test`, `CurrentUserProvider`, `Kanban Board — Entity Relationship Diagram`, `.getProject`, `ADR-0012-layered-architecture.md`, `Kanban Board — Agent Guide`?**
  _High betweenness centrality (0.039) - this node is a cross-community bridge._
- **Should `WorkflowState` be split into smaller, more focused modules?**
  _Cohesion score 0.0936026936026936 - nodes in this community are weakly interconnected._
- **Why does `Invariants and rules` connect `UserRepository` to `Task Data Transfer Objects`, `TaskController.java`, `AccountPageController.java`, `Text Validation Service`, `CurrentUserProvider`, `Priority`?**
  _High betweenness centrality (0.035) - this node is a cross-community bridge._