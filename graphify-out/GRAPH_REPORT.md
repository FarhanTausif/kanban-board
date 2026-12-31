# Graph Report - kanban-board  (2026-12-30)

## Corpus Check
- 195 files · ~110,877 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 8 file(s) not represented in the graph (top: (none) 4, .example 1, .jar 1)

## Summary
- 2252 nodes · 7703 edges · 121 communities (60 shown, 61 thin omitted)
- Extraction: 76% EXTRACTED · 24% INFERRED · 0% AMBIGUOUS · INFERRED: 1861 edges (avg confidence: 0.87)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `03b5c9bd`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Task Data Transfer Objects
- WorkflowState
- ProjectController.java
- Gi
- RestExceptionHandler
- xn
- Board Page Controller Tests
- Vendor Bootstrap Touch Events
- org.junit.jupiter.api.BeforeEach
- Project Listing Layer
- ProjectControllerTest
- Phase 4 — REST API (delivered before phase 3)
- Application Configuration
- ProjectPageController.java
- TaskControllerTest.java
- User
- TaskResponse
- us
- Vendor Bootstrap Base
- Vi
- Test Application Configuration
- BoardPageController.java
- org.springframework.boot.test.context.SpringBootTest
- .findAccessibleByUser
- SecurityConfig.java
- uuid
- CurrentUserProvider
- com.example.kanban.model.Project
- RestApiIntegrationTest
- App.js Board Interaction
- Vendor Bootstrap Scrollspy
- TaskControllerTest
- ProjectMemberServiceTest
- org.springframework.jdbc.core.JdbcTemplate
- UserRole
- .currentAccount
- ADR-0009: Explicit application-level project deletion
- on
- Kanban Board — Entity Relationship Diagram
- SecurityIntegrationTest
- AccountServiceTest
- Dev DB Script
- Architecture Guard Script
- ADR-0017: Hibernate-generated IDs and entity-owned timestamps
- tools.jackson.databind.json.JsonMapper
- ProjectService
- SecurityProblemResponseTest.java
- ADR-0010: JSON REST API replaces the server-rendered UI
- TaskPositionLockingTest
- SecurityCurrentUserProvider
- ADR-0012: Spring Boot Layered Architecture
- CurrentUserProvider
- ProjectRepositoryTest
- WorkflowStateRequest
- ADR-0016: One local user until Spring Security
- AccountService
- AdminPageControllerTest
- 5. Web UI (Thymeleaf)
- ADR-0011: Thymeleaf UI plus JSON REST API over one core
- ADR-0005: Transaction boundary via decorators
- LocalCurrentUserProvider
- RestExceptionHandler
- verify-architecture.sh
- build.gradle
- .changePassword
- UserCredentials
- controller/package-info.java
- dto/package-info.java
- AdminBootstrapProperties
- model/package-info.java
- repository/package-info.java
- TaskServiceTest.java
- on
- ADR-0019: Per-project workflow states
- .createProject
- ADR-0023: Drag-and-drop and within-column task reordering
- .requireMaxLength
- Kanban Board — Entity Relationship Diagram
- hn
- Priority
- org.springframework.web.bind.annotation.GetMapping
- _s
- ADR-0012-layered-architecture.md
- Kanban Board — Plan
- ADR-0017: Hibernate-generated IDs and entity-owned timestamps
- ADR-0022: Evolve `/api/v1` in place before the first release
- bootstrap.bundle.min.js
- TicketNumberConcurrencyTest
- org.springframework.ui.Model
- .register
- Project
- on
- UserSummaryResponse
- AccountResponse
- ot
- .createTask
- PageExceptionHandler
- ADR-0010: JSON REST API replaces the server-rendered UI
- AdminPageController
- ADR-0026: Strict owner isolation for projects, boards, and tasks
- org.springframework.boot.test.context.TestConfiguration
- ProjectPrefixAlreadyUsedException
- ProjectMemberNotFoundException

## God Nodes (most connected - your core abstractions)
1. `TaskServiceTest` - 74 edges
2. `BoardPageControllerTest` - 63 edges
3. `AccountService` - 52 edges
4. `ProjectServiceTest` - 51 edges
5. `CurrentUserProvider` - 51 edges
6. `AccountServiceTest` - 50 edges
7. `UserRole` - 49 edges
8. `ProjectPageControllerTest` - 45 edges
9. `TaskService` - 43 edges
10. `ProjectRepository` - 43 edges

## Surprising Connections (you probably didn't know these)
- `Page error handling` --references--> `PageExceptionHandler`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/controller/PageExceptionHandler.java
- `Status` --references--> `RestExceptionHandler`  [INFERRED]
  AGENTS.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java
- `Compliance` --references--> `RestExceptionHandler`  [INFERRED]
  docs/architecture/ADR-0022-pre-release-api-evolution.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java
- `Error format (RFC 9457)` --references--> `RestExceptionHandler`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java
- `Consequences` --references--> `ProjectRepository`  [INFERRED]
  docs/architecture/ADR-0026-strict-owner-isolation.md → src/main/java/com/example/kanban/repository/ProjectRepository.java

## Import Cycles
- None detected.

## Communities (121 total, 61 thin omitted)

### Community 0 - "Task Data Transfer Objects"
Cohesion: 0.06
Nodes (9): Tasks, MoveTaskRequest, ReorderTaskRequest, Task, Builder, TaskService, TaskTest, TaskRepositoryTest (+1 more)

### Community 1 - "WorkflowState"
Cohesion: 0.15
Nodes (4): WorkflowState, WorkflowStateRepository, WorkflowStateTest, WorkflowStateRepositoryTest

### Community 2 - "ProjectController.java"
Cohesion: 0.11
Nodes (3): BoardController, ProjectController, TaskController

### Community 10 - "Project Listing Layer"
Cohesion: 0.08
Nodes (3): ProjectSummaryResponse, ProjectTaskCount, ProjectPageControllerTest

### Community 11 - "ProjectControllerTest"
Cohesion: 0.11
Nodes (3): ProjectMemberResponse, ProjectControllerTest, PriorityTest

### Community 12 - "Phase 4 — REST API (delivered before phase 3)"
Cohesion: 0.20
Nodes (4): Phase 4 — REST API (delivered before phase 3), CreateProjectRequest, UpdateProjectRequest, WorkflowStateInput

### Community 13 - "Application Configuration"
Cohesion: 0.05
Nodes (42): email, enabled, password, username, name, cachecontrol, must-revalidate, no-cache (+34 more)

### Community 14 - "ProjectPageController.java"
Cohesion: 0.16
Nodes (6): ProjectEditRequests, ProjectPageController, ProjectEditForm, WorkflowStateRow, ProjectForm, ProjectRequest

### Community 17 - "TaskResponse"
Cohesion: 0.32
Nodes (3): BoardColumnResponse, BoardResponse, TaskResponse

### Community 23 - "Test Application Configuration"
Cohesion: 0.10
Nodes (19): enabled, password, url, username, enabled, ddl-auto, jdbc, time_zone (+11 more)

### Community 27 - "SecurityConfig.java"
Cohesion: 0.07
Nodes (9): ADR-0024: Spring Security authentication, sessions, BCrypt, and account management, Alternatives considered, Compliance, Consequences, Context, AppConfig, SecurityConfig, SecuritySessionRevocation (+1 more)

### Community 30 - "CurrentUserProvider"
Cohesion: 0.20
Nodes (16): ADR-0021: Read-only user references for assignee, reporter, and tester, Alternatives considered, Compliance, Context, Decision, Implementation note (2026-12-18), Invariants and rules, 2. Domain model (JPA entities) (+8 more)

### Community 31 - "com.example.kanban.model.Project"
Cohesion: 0.15
Nodes (8): Layered package mapping, Responsibilities, Architecture, Phase 2 — Backend, ProjectMemberRepository, ProjectRepository, TaskRepository, ProjectRepositoryTest

### Community 32 - "RestApiIntegrationTest"
Cohesion: 0.10
Nodes (10): Definition of Done — MVP, Known constraints (documented, not defects), Projects, Quality and documentation, REST contract, Verification commands, Web UI, RestApiIntegrationTest (+2 more)

### Community 33 - "App.js Board Interaction"
Cohesion: 0.26
Nodes (12): addStateRow(), cardsIn(), cleanupDrag(), clearDropState(), dropIndexFor(), initStateBuilder(), moveStateRow(), removeIndicator() (+4 more)

### Community 35 - "TaskControllerTest"
Cohesion: 0.09
Nodes (3): CreatedResponse, TaskNotFoundException, TaskControllerTest

### Community 36 - "ProjectMemberServiceTest"
Cohesion: 0.07
Nodes (12): Context, Troubleshooting, 3. Services, Behaviors, Enhancement branch — issue #7 (complete), AddProjectMemberRequest, ProjectResponse, ProjectMember (+4 more)

### Community 38 - "UserRole"
Cohesion: 0.08
Nodes (12): ADR-0027: Role-based access control and project membership, Alternatives considered, Compliance, Consequences, Context, Decision, KanbanUserDetails, AccountRoleForm (+4 more)

### Community 39 - ".currentAccount"
Cohesion: 0.19
Nodes (3): Page routes, UpdateEmailRequest, AccountPageControllerTest

### Community 40 - "ADR-0009: Explicit application-level project deletion"
Cohesion: 0.25
Nodes (7): ADR-0009: Explicit application-level project deletion, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02)

### Community 42 - "Kanban Board — Entity Relationship Diagram"
Cohesion: 0.13
Nodes (14): Authentication and accounts, Commands, Configuration, Database notes, Documentation, IDE run button (the Play button), Kanban Board, Project layout (+6 more)

### Community 43 - "SecurityIntegrationTest"
Cohesion: 0.10
Nodes (17): API, Authentication and account management, Build, Database, Development Guide, Environment variables, IDE, IDE run button (the Play button) (+9 more)

### Community 44 - "AccountServiceTest"
Cohesion: 0.21
Nodes (4): Decision, InitialAdminRequest, InitialAdminRequestTest, AccountServiceTest

### Community 63 - "SecurityCurrentUserProvider"
Cohesion: 0.10
Nodes (19): Architecture law (Layered), Commands, graphify, Harness, Kanban Board — Agent Guide, Learning goals (Spring internals), Out of scope for the MVP, Status (+11 more)

### Community 64 - "ADR-0012: Spring Boot Layered Architecture"
Cohesion: 0.33
Nodes (6): ADR-0012: Spring Boot Layered Architecture, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 65 - "CurrentUserProvider"
Cohesion: 0.22
Nodes (9): ADR-0007: Project owns an implicit board, Alternatives considered, Amended by ADR-0019 (2026-12-15), Compliance, Consequences, Context, Decision, Implementation note (2026-12-02) (+1 more)

### Community 66 - "ProjectRepositoryTest"
Cohesion: 0.25
Nodes (8): ADR-0003: Enum-based workflow states, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02), Superseded (2026-12-15)

### Community 67 - "WorkflowStateRequest"
Cohesion: 0.15
Nodes (8): WorkflowStateRequest, WorkflowStateResponse, InvalidRequestException, WorkflowStateInUseException, WorkflowStateReconciler, Plan, StateEntry, WorkflowStateReconcilerTest

### Community 68 - "ADR-0016: One local user until Spring Security"
Cohesion: 0.22
Nodes (9): ADR-0014: Introduce the `users` table ahead of Spring Security, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-03), Implementation note (2026-12-15) (+1 more)

### Community 71 - "AdminPageControllerTest"
Cohesion: 0.12
Nodes (3): AccountNotFoundException, ForbiddenOperationException, AdminPageControllerTest

### Community 72 - "5. Web UI (Thymeleaf)"
Cohesion: 0.18
Nodes (9): 5. Web UI (Thymeleaf), Accessibility and UX, Form DTOs (`dto`), Page error handling, Page model contract, Pages and templates, Static assets, ChangePasswordForm (+1 more)

### Community 73 - "ADR-0011: Thymeleaf UI plus JSON REST API over one core"
Cohesion: 0.29
Nodes (7): ADR-0011: Thymeleaf UI plus JSON REST API over one core, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02)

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

### Community 80 - "UserCredentials"
Cohesion: 0.33
Nodes (3): Non-negotiables, Decision, UserCredentials

### Community 81 - "controller/package-info.java"
Cohesion: 0.29
Nodes (6): ADR-0013: Constructor injection only, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 82 - "dto/package-info.java"
Cohesion: 0.25
Nodes (8): ADR-0015: Projects belong to a user, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), Implementation note (2026-12-18)

### Community 83 - "AdminBootstrapProperties"
Cohesion: 0.15
Nodes (9): ADR-0025: Initial administrator provisioned from startup configuration, Alternatives considered, Compliance, Consequences, Context, Security and accounts, AdminBootstrapProperties, InitialAdminBootstrap (+1 more)

### Community 84 - "model/package-info.java"
Cohesion: 0.29
Nodes (7): ADR-0018: Version the JSON API in the URL, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded for the pre-release window (2026-12-15)

### Community 85 - "repository/package-info.java"
Cohesion: 0.29
Nodes (6): ADR-000N: <short decision title>, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 87 - "on"
Cohesion: 0.15
Nodes (12): D(), I(), k(), L(), M(), N(), off(), one() (+4 more)

### Community 88 - "ADR-0019: Per-project workflow states"
Cohesion: 0.33
Nodes (6): ADR-0019: Per-project workflow states, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 89 - ".createProject"
Cohesion: 0.08
Nodes (7): ADR-0020: Human-readable ticket keys and per-project numbering, Alternatives considered, Compliance, Consequences, Context, Decision, WorkflowStateDefaults

### Community 90 - "ADR-0023: Drag-and-drop and within-column task reordering"
Cohesion: 0.29
Nodes (7): ADR-0023: Drag-and-drop and within-column task reordering, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-18)

### Community 92 - "Kanban Board — Entity Relationship Diagram"
Cohesion: 0.15
Nodes (13): Enum and role storage, Indexes and unique constraints, Kanban Board — Entity Relationship Diagram, Mermaid ERD, Migration history, `project_members`, `projects`, Relationships (+5 more)

### Community 94 - "Priority"
Cohesion: 0.13
Nodes (15): TaskForm, TaskRequest, UpdateTaskRequest, Priority, HIGH, LOW, MEDIUM, URGENT (+7 more)

### Community 95 - "org.springframework.web.bind.annotation.GetMapping"
Cohesion: 0.21
Nodes (3): AuthPageController, CurrentUserAdvice, RegisterForm

### Community 97 - "ADR-0012-layered-architecture.md"
Cohesion: 0.11
Nodes (14): ADR-0001: Clean Architecture with inward dependencies, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded, ADR-0004: Separate JPA entity and domain model (+6 more)

### Community 98 - "Kanban Board — Plan"
Cohesion: 0.09
Nodes (18): Cross-cutting concerns, 10. Testing summary, 12. Out of scope, 13. Working agreement, 1. Product scope, 4. Database schema (V1–V9), 7. JPQL query inventory, 8. Roadmap and gates (+10 more)

### Community 99 - "ADR-0017: Hibernate-generated IDs and entity-owned timestamps"
Cohesion: 0.25
Nodes (8): ADR-0017: Hibernate-generated IDs and entity-owned timestamps, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), Implementation note (2026-12-18)

### Community 100 - "ADR-0022: Evolve `/api/v1` in place before the first release"
Cohesion: 0.33
Nodes (6): ADR-0022: Evolve `/api/v1` in place before the first release, Alternatives considered, Compliance, Consequences, Decision, Implementation note (2026-12-18)

### Community 101 - "bootstrap.bundle.min.js"
Cohesion: 0.10
Nodes (37): be(), bi(), Ce(), De(), _e(), ei(), F(), Fe() (+29 more)

### Community 105 - ".register"
Cohesion: 0.11
Nodes (3): RegisterRequest, DuplicateAccountException, AuthPageControllerTest

### Community 108 - "UserSummaryResponse"
Cohesion: 0.20
Nodes (5): Consequences, UserController, UserSummaryResponse, UserService, UserServiceTest

### Community 110 - "AccountResponse"
Cohesion: 0.15
Nodes (12): Architecture Overview, Decisions, Dependency matrix, Extended later, Layers, Package map, Request flows, 6. REST API (+4 more)

### Community 113 - "PageExceptionHandler"
Cohesion: 0.28
Nodes (3): Phase 3 — Web UI, PageExceptionHandler, MoveTaskForm

### Community 114 - "ADR-0010: JSON REST API replaces the server-rendered UI"
Cohesion: 0.25
Nodes (6): ADR-0010: JSON REST API replaces the server-rendered UI, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 116 - "ADR-0026: Strict owner isolation for projects, boards, and tasks"
Cohesion: 0.29
Nodes (6): ADR-0026: Strict owner isolation for projects, boards, and tasks, Alternatives considered, Compliance, Consequences, Context, Decision

## Knowledge Gaps
- **13 isolated node(s):** `ADMIN`, `PROJECT_MANAGER`, `USER`, `HIGH`, `LOW` (+8 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 409 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **61 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CurrentUserProvider` connect `CurrentUserProvider` to `Task Data Transfer Objects`, `.findAccessibleByUser`, `SecurityConfig.java`, `com.example.kanban.model.Project`, `RestApiIntegrationTest`, `ProjectMemberServiceTest`, `UserRole`, `AccountServiceTest`, `ProjectService`, `SecurityCurrentUserProvider`, `AccountService`, `UserCredentials`, `dto/package-info.java`, `Kanban Board — Entity Relationship Diagram`, `Kanban Board — Plan`, `AccountResponse`, `ADR-0026: Strict owner isolation for projects, boards, and tasks`?**
  _High betweenness centrality (0.044) - this node is a cross-community bridge._
- **Are the 3 inferred relationships involving `TaskServiceTest` (e.g. with `Consequences` and `Projects`) actually correct?**
  _`TaskServiceTest` has 3 INFERRED edges - model-reasoned connections that need verification._
- **What connects `ADMIN`, `PROJECT_MANAGER`, `USER` to the rest of the system?**
  _13 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Task Data Transfer Objects` be split into smaller, more focused modules?**
  _Cohesion score 0.05753461486758973 - nodes in this community are weakly interconnected._
- **Why does `3. Services` connect `ProjectMemberServiceTest` to `Task Data Transfer Objects`, `WorkflowState`, `Board Page Controller Tests`, `Project Listing Layer`, `ProjectControllerTest`, `TaskResponse`, `.findAccessibleByUser`, `SecurityConfig.java`, `CurrentUserProvider`, `com.example.kanban.model.Project`, `TaskControllerTest`, `.currentAccount`, `AccountServiceTest`, `.changeEnabled`, `AdminPageControllerTest`, `.changePassword`, `.createProject`, `Kanban Board — Plan`, `.register`, `UserSummaryResponse`, `AccountResponse`?**
  _High betweenness centrality (0.032) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `BoardPageControllerTest` (e.g. with `Projects` and `Enhancement branch — issue #7 (complete)`) actually correct?**
  _`BoardPageControllerTest` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `WorkflowState` be split into smaller, more focused modules?**
  _Cohesion score 0.14795008912655971 - nodes in this community are weakly interconnected._