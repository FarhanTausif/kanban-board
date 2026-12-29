# Graph Report - kanban-board  (2026-12-29)

## Corpus Check
- 183 files · ~97,227 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 8 file(s) not represented in the graph (top: (none) 4, .example 1, .jar 1)

## Summary
- 2015 nodes · 6783 edges · 108 communities (54 shown, 54 thin omitted)
- Extraction: 80% EXTRACTED · 20% INFERRED · 0% AMBIGUOUS · INFERRED: 1389 edges (avg confidence: 0.87)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `f92a229f`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Task Data Transfer Objects
- WorkflowState
- ProjectPageController.java
- Project
- Vendor Bootstrap JS Bundle
- RestExceptionHandler
- xn
- Board Page Controller Tests
- Vendor Bootstrap Touch Events
- InvalidRequestException
- Project Listing Layer
- AccountPageController.java
- notblank
- Application Configuration
- org.springframework.ui.Model
- BoardPageControllerTest.java
- User
- uuid
- us
- Invariants and rules
- Vendor Bootstrap Base
- ADR-0012-layered-architecture.md
- Test Application Configuration
- org.springframework.web.bind.annotation.PostMapping
- TaskPositionLockingTest.java
- ProjectRequest
- SecurityConfig.java
- ProjectRepository
- Text Validation Service
- ProjectService
- W
- SecurityIntegrationTest
- App.js Board Interaction
- Vendor Bootstrap Scrollspy
- org.junit.jupiter.api.Test
- UserSummaryResponse
- org.springframework.transaction.annotation.Transactional
- KanbanUserDetails
- 3. Services
- UserRepository
- Kanban Board — Plan
- Kanban Board — Entity Relationship Diagram
- SecurityIntegrationTest
- AccountServiceTest
- Dev DB Script
- Architecture Guard Script
- ADR-0017: Hibernate-generated IDs and entity-owned timestamps
- tools.jackson.databind.json.JsonMapper
- .updateEmail
- Priority
- AdminPageControllerTest
- .currentAccount
- AdminPageController.java
- .getName
- CurrentUserProvider
- ProjectRepositoryTest
- ADR-0004: Separate JPA entity and domain model
- ADR-0016: One local user until Spring Security
- SecurityCurrentUserProvider
- .user
- .changeRole
- Vi
- ProjectPrefixAlreadyUsedException
- ADR-0005: Transaction boundary via decorators
- LocalCurrentUserProvider
- RestExceptionHandler
- verify-architecture.sh
- build.gradle
- PageExceptionHandler
- UserRole
- controller/package-info.java
- dto/package-info.java
- AdminBootstrapProperties
- model/package-info.java
- repository/package-info.java
- Architecture Overview
- ADR-0019: Per-project workflow states
- .changePassword
- ADR-0023: Drag-and-drop and within-column task reordering
- Zn
- .write
- PageExceptionHandler.java
- Gi
- _s
- ADR-0017: Hibernate-generated IDs and entity-owned timestamps
- ADR-0011: Thymeleaf UI plus JSON REST API over one core
- ADR-0022: Evolve `/api/v1` in place before the first release
- ADR-0012: Spring Boot Layered Architecture
- ADR-0025: Initial administrator provisioned from startup configuration
- TestCsrf
- ot
- Security and accounts
- AuthPageControllerTest
- ADR-0001: Clean Architecture with inward dependencies

## God Nodes (most connected - your core abstractions)
1. `AccountService` - 58 edges
2. `InvalidRequestException` - 58 edges
3. `TaskServiceTest` - 55 edges
4. `ProjectRequest` - 54 edges
5. `Task` - 53 edges
6. `Project` - 52 edges
7. `WorkflowState` - 51 edges
8. `UserRepository` - 50 edges
9. `Priority` - 50 edges
10. `AccountServiceTest` - 49 edges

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

## Communities (108 total, 54 thin omitted)

### Community 0 - "Task Data Transfer Objects"
Cohesion: 0.07
Nodes (12): Tasks, 3. Services, TaskController, MoveTaskRequest, ReorderTaskRequest, TaskRequest, TaskResponse, Task (+4 more)

### Community 1 - "WorkflowState"
Cohesion: 0.09
Nodes (9): WorkflowStateResponse, WorkflowState, WorkflowStateDefaults, WorkflowStateReconciler, Plan, StateEntry, WorkflowStateTest, WorkflowStateRepositoryTest (+1 more)

### Community 3 - "Project"
Cohesion: 0.09
Nodes (6): Compliance, Project, ProjectTaskCount, ProjectTest, ProjectRepositoryTest, TaskRepositoryTest

### Community 4 - "Vendor Bootstrap JS Bundle"
Cohesion: 0.07
Nodes (49): be(), bi(), Ce(), D(), De(), _e(), ei(), F() (+41 more)

### Community 7 - "Board Page Controller Tests"
Cohesion: 0.09
Nodes (4): Phase 4 — REST API (delivered before phase 3), BoardColumnResponse, BoardResponse, BoardPageControllerTest

### Community 11 - "AccountPageController.java"
Cohesion: 0.19
Nodes (5): ProjectEditRequests, ProjectPageController, ProjectEditForm, WorkflowStateRow, ProjectForm

### Community 12 - "notblank"
Cohesion: 0.17
Nodes (5): Page model contract, ChangePasswordForm, EmailForm, UpdateProjectRequest, WorkflowStateInput

### Community 13 - "Application Configuration"
Cohesion: 0.05
Nodes (42): email, enabled, password, username, name, cachecontrol, must-revalidate, no-cache (+34 more)

### Community 15 - "BoardPageControllerTest.java"
Cohesion: 0.17
Nodes (3): AccountService, BoardControllerTest, UserControllerTest

### Community 17 - "uuid"
Cohesion: 0.11
Nodes (3): ProjectResponse, WorkflowStateInUseException, WorkflowStateNotFoundException

### Community 19 - "Invariants and rules"
Cohesion: 0.14
Nodes (9): Architecture Overview, Decisions, Dependency matrix, Extended later, Invariants and rules, Layers, Package map, SecuritySessionRevocation (+1 more)

### Community 21 - "Vendor Bootstrap Base"
Cohesion: 0.12
Nodes (3): B, Q, U

### Community 22 - "ADR-0012-layered-architecture.md"
Cohesion: 0.11
Nodes (13): ADR-0009: Explicit application-level project deletion, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02), ADR-0010: JSON REST API replaces the server-rendered UI (+5 more)

### Community 23 - "Test Application Configuration"
Cohesion: 0.10
Nodes (19): enabled, password, url, username, enabled, ddl-auto, jdbc, time_zone (+11 more)

### Community 25 - "TaskPositionLockingTest.java"
Cohesion: 0.09
Nodes (5): KanbanBoardApplicationTests, ProjectPrefixConcurrencyTest, TaskPositionLockingTest, TicketNumberConcurrencyTest, AccountFixture

### Community 26 - "ProjectRequest"
Cohesion: 0.14
Nodes (3): ProjectRequest, WorkflowStateRequest, ProjectServiceTest

### Community 30 - "ProjectService"
Cohesion: 0.13
Nodes (4): ProjectController, CreateProjectRequest, ProjectNotFoundException, ProjectService

### Community 33 - "App.js Board Interaction"
Cohesion: 0.29
Nodes (12): addStateRow(), cardsIn(), cleanupDrag(), clearDropState(), dropIndexFor(), initStateBuilder(), moveStateRow(), removeIndicator() (+4 more)

### Community 35 - "org.junit.jupiter.api.Test"
Cohesion: 0.08
Nodes (4): CreatedResponse, ProjectControllerTest, TaskControllerTest, PriorityTest

### Community 36 - "UserSummaryResponse"
Cohesion: 0.18
Nodes (4): Consequences, UserSummaryResponse, UserService, UserServiceTest

### Community 38 - "KanbanUserDetails"
Cohesion: 0.11
Nodes (4): KanbanUserDetails, UserRole, ADMIN, USER

### Community 40 - "UserRepository"
Cohesion: 0.13
Nodes (24): ADR-0021: Read-only user references for assignee, reporter, and tester, Alternatives considered, Compliance, Context, Decision, Implementation note (2026-12-18), ADR-0026: Strict owner isolation for projects, boards, and tasks, Alternatives considered (+16 more)

### Community 41 - "Kanban Board — Plan"
Cohesion: 0.11
Nodes (17): 10. Testing summary, 11. Definition of done (MVP), 12. Out of scope, 13. Working agreement, 1. Product scope, 4. Database schema (V1–V8), 6. REST API, 7. JPQL query inventory (+9 more)

### Community 42 - "Kanban Board — Entity Relationship Diagram"
Cohesion: 0.14
Nodes (13): Authentication and accounts, Commands, Configuration, Database notes, Documentation, IDE run button (the Play button), Kanban Board, Quick start (terminal or any tool) (+5 more)

### Community 43 - "SecurityIntegrationTest"
Cohesion: 0.09
Nodes (18): API, Authentication and account management, Build, Database, Development Guide, Environment variables, IDE, IDE run button (the Play button) (+10 more)

### Community 44 - "AccountServiceTest"
Cohesion: 0.21
Nodes (3): Decision, InitialAdminRequest, InitialAdminRequestTest

### Community 60 - "Priority"
Cohesion: 0.07
Nodes (33): Enum and role storage, Indexes and unique constraints, Kanban Board — Entity Relationship Diagram, Layered package mapping, Mermaid ERD, Migration history, `projects`, Relationships (+25 more)

### Community 63 - "AdminPageController.java"
Cohesion: 0.21
Nodes (3): AuthPageController, CurrentUserAdvice, RegisterForm

### Community 65 - "CurrentUserProvider"
Cohesion: 0.22
Nodes (9): ADR-0007: Project owns an implicit board, Alternatives considered, Amended by ADR-0019 (2026-12-15), Compliance, Consequences, Context, Decision, Implementation note (2026-12-02) (+1 more)

### Community 66 - "ProjectRepositoryTest"
Cohesion: 0.25
Nodes (8): ADR-0003: Enum-based workflow states, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02), Superseded (2026-12-15)

### Community 67 - "ADR-0004: Separate JPA entity and domain model"
Cohesion: 0.25
Nodes (7): ADR-0004: Separate JPA entity and domain model, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded

### Community 68 - "ADR-0016: One local user until Spring Security"
Cohesion: 0.22
Nodes (9): ADR-0014: Introduce the `users` table ahead of Spring Security, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-03), Implementation note (2026-12-15) (+1 more)

### Community 69 - "SecurityCurrentUserProvider"
Cohesion: 0.09
Nodes (20): Architecture law (Layered), Commands, graphify, Harness, Kanban Board — Agent Guide, Learning goals (Spring internals), Out of scope for the MVP, Status (+12 more)

### Community 74 - "ADR-0005: Transaction boundary via decorators"
Cohesion: 0.29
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

### Community 79 - "PageExceptionHandler"
Cohesion: 0.10
Nodes (13): 5. Web UI (Thymeleaf), Accessibility and UX, Form DTOs (`dto`), Page error handling, Pages and templates, Phase 3 — Web UI, Static assets, AdminPageController (+5 more)

### Community 80 - "UserRole"
Cohesion: 0.17
Nodes (12): Non-negotiables, ADR-0024: Spring Security authentication, sessions, BCrypt, and account management, Alternatives considered, Compliance, Consequences, Context, Decision, Request flows (+4 more)

### Community 81 - "controller/package-info.java"
Cohesion: 0.29
Nodes (6): ADR-0013: Constructor injection only, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 82 - "dto/package-info.java"
Cohesion: 0.25
Nodes (8): ADR-0015: Projects belong to a user, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), Implementation note (2026-12-18)

### Community 83 - "AdminBootstrapProperties"
Cohesion: 0.25
Nodes (3): AdminBootstrapProperties, InitialAdminBootstrap, InitialAdminBootstrapTest

### Community 84 - "model/package-info.java"
Cohesion: 0.29
Nodes (7): ADR-0018: Version the JSON API in the URL, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded for the pre-release window (2026-12-15)

### Community 85 - "repository/package-info.java"
Cohesion: 0.29
Nodes (6): ADR-000N: <short decision title>, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 87 - "Architecture Overview"
Cohesion: 0.40
Nodes (5): ADR-0020: Human-readable ticket keys and per-project numbering, Alternatives considered, Consequences, Context, Decision

### Community 88 - "ADR-0019: Per-project workflow states"
Cohesion: 0.33
Nodes (6): ADR-0019: Per-project workflow states, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 90 - "ADR-0023: Drag-and-drop and within-column task reordering"
Cohesion: 0.29
Nodes (7): ADR-0023: Drag-and-drop and within-column task reordering, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-18)

### Community 98 - "ADR-0017: Hibernate-generated IDs and entity-owned timestamps"
Cohesion: 0.25
Nodes (8): ADR-0017: Hibernate-generated IDs and entity-owned timestamps, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), Implementation note (2026-12-18)

### Community 99 - "ADR-0011: Thymeleaf UI plus JSON REST API over one core"
Cohesion: 0.29
Nodes (7): ADR-0011: Thymeleaf UI plus JSON REST API over one core, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02)

### Community 100 - "ADR-0022: Evolve `/api/v1` in place before the first release"
Cohesion: 0.29
Nodes (7): ADR-0022: Evolve `/api/v1` in place before the first release, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-18)

### Community 101 - "ADR-0012: Spring Boot Layered Architecture"
Cohesion: 0.33
Nodes (6): ADR-0012: Spring Boot Layered Architecture, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 102 - "ADR-0025: Initial administrator provisioned from startup configuration"
Cohesion: 0.40
Nodes (5): ADR-0025: Initial administrator provisioned from startup configuration, Alternatives considered, Compliance, Consequences, Context

### Community 105 - "Security and accounts"
Cohesion: 0.25
Nodes (7): Definition of Done — MVP, Projects, Quality and documentation, REST contract, Security and accounts, Verification commands, Web UI

### Community 107 - "ADR-0001: Clean Architecture with inward dependencies"
Cohesion: 0.29
Nodes (7): ADR-0001: Clean Architecture with inward dependencies, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded

## Knowledge Gaps
- **12 isolated node(s):** `HIGH`, `LOW`, `MEDIUM`, `URGENT`, `BUG` (+7 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 403 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **54 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Architecture Overview` connect `Invariants and rules` to `User`, `UserRepository`, `SecurityCurrentUserProvider`, `UserRole`?**
  _High betweenness centrality (0.044) - this node is a cross-community bridge._
- **What connects `HIGH`, `LOW`, `MEDIUM` to the rest of the system?**
  _12 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Task Data Transfer Objects` be split into smaller, more focused modules?**
  _Cohesion score 0.06667979907416527 - nodes in this community are weakly interconnected._
- **Why does `Priority` connect `Priority` to `Task Data Transfer Objects`, `Project`, `Board Page Controller Tests`, `BoardPageControllerTest.java`, `uuid`, `Invariants and rules`, `org.springframework.web.bind.annotation.PostMapping`, `TaskPositionLockingTest.java`, `org.junit.jupiter.api.Test`, `UserRepository`, `SecurityCurrentUserProvider`, `PageExceptionHandler`, `UserRole`, `ADR-0012: Spring Boot Layered Architecture`?**
  _High betweenness centrality (0.040) - this node is a cross-community bridge._
- **Should `WorkflowState` be split into smaller, more focused modules?**
  _Cohesion score 0.09000584453535944 - nodes in this community are weakly interconnected._
- **Why does `CurrentUserProvider` connect `UserRepository` to `Task Data Transfer Objects`, `BoardPageControllerTest.java`, `Invariants and rules`, `ProjectRequest`, `SecurityConfig.java`, `ProjectService`, `Kanban Board — Plan`, `Priority`, `.currentAccount`, `SecurityCurrentUserProvider`, `.user`, `UserRole`, `dto/package-info.java`, `Security and accounts`?**
  _High betweenness centrality (0.035) - this node is a cross-community bridge._
- **Should `Project` be split into smaller, more focused modules?**
  _Cohesion score 0.09491525423728814 - nodes in this community are weakly interconnected._