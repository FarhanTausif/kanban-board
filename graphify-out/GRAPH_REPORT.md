# Graph Report - kanban-board  (2026-12-29)

## Corpus Check
- 195 files · ~110,308 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 8 file(s) not represented in the graph (top: (none) 4, .example 1, .jar 1)

## Summary
- 2247 nodes · 7673 edges · 103 communities (57 shown, 46 thin omitted)
- Extraction: 76% EXTRACTED · 24% INFERRED · 0% AMBIGUOUS · INFERRED: 1845 edges (avg confidence: 0.87)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `ce036367`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Task Data Transfer Objects
- WorkflowState
- ProjectController.java
- Project
- Gi
- RestExceptionHandler
- xn
- Board Page Controller Tests
- Vendor Bootstrap Touch Events
- Project Listing Layer
- ProjectControllerTest
- notblank
- Application Configuration
- ProjectPageController.java
- BoardPageControllerTest.java
- User
- .write
- us
- uuid
- Vendor Bootstrap Base
- Vi
- Test Application Configuration
- BoardPageController.java
- org.junit.jupiter.api.BeforeEach
- .findAccessibleByUser
- SecurityConfig.java
- on
- PageExceptionHandler.java
- CurrentUserProvider
- W
- RestApiIntegrationTest
- App.js Board Interaction
- Vendor Bootstrap Scrollspy
- org.junit.jupiter.api.Test
- ProjectMemberServiceTest
- org.springframework.jdbc.core.JdbcTemplate
- UserRole
- .currentAccount
- _s
- on
- Kanban Board — Entity Relationship Diagram
- SecurityIntegrationTest
- AccountServiceTest
- Dev DB Script
- Architecture Guard Script
- ADR-0017: Hibernate-generated IDs and entity-owned timestamps
- tools.jackson.databind.json.JsonMapper
- TaskServiceTest.java
- ProjectMemberRepository
- ADR-0010: JSON REST API replaces the server-rendered UI
- org.springframework.transaction.annotation.Transactional
- ADR-0004: Separate JPA entity and domain model
- TaskPositionLockingTest
- CurrentUserProvider
- ProjectRepositoryTest
- Kanban Board — Agent Guide
- ADR-0016: One local user until Spring Security
- AccountService
- .changeEnabled
- AccountService.java
- ADR-0012: Spring Boot Layered Architecture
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
- ADR-0019: Per-project workflow states
- ADR-0023: Drag-and-drop and within-column task reordering
- .requireMaxLength
- Priority
- org.springframework.web.bind.annotation.GetMapping
- Kanban Board — Plan
- Responsibilities
- ADR-0022: Evolve `/api/v1` in place before the first release
- bootstrap.bundle.min.js
- org.springframework.ui.Model
- ADR-0016: One local user until Spring Security
- ADR-0001: Clean Architecture with inward dependencies
- ADR-0017: Hibernate-generated IDs and entity-owned timestamps
- Security and accounts
- ADR-0012-layered-architecture.md
- ADR-0020: Human-readable ticket keys and per-project numbering
- WorkflowStateDefaults

## God Nodes (most connected - your core abstractions)
1. `TaskServiceTest` - 73 edges
2. `BoardPageControllerTest` - 62 edges
3. `AccountService` - 52 edges
4. `ProjectServiceTest` - 51 edges
5. `CurrentUserProvider` - 51 edges
6. `AccountServiceTest` - 50 edges
7. `UserRole` - 49 edges
8. `ProjectPageControllerTest` - 45 edges
9. `TaskService` - 43 edges
10. `ProjectRepository` - 43 edges

## Surprising Connections (you probably didn't know these)
- `Status` --references--> `RestExceptionHandler`  [INFERRED]
  AGENTS.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java
- `4. Database schema (V1–V9)` --references--> `UserCredentials`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/repository/UserRepository.java
- `Page error handling` --references--> `PageExceptionHandler`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/controller/PageExceptionHandler.java
- `Request DTOs (`dto`)` --references--> `UpdateProjectRequest`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/dto/UpdateProjectRequest.java
- `Error format (RFC 9457)` --references--> `RestExceptionHandler`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java

## Import Cycles
- None detected.

## Communities (103 total, 46 thin omitted)

### Community 0 - "Task Data Transfer Objects"
Cohesion: 0.06
Nodes (9): Tasks, MoveTaskRequest, ReorderTaskRequest, Task, Builder, TaskService, TaskTest, TaskRepositoryTest (+1 more)

### Community 1 - "WorkflowState"
Cohesion: 0.10
Nodes (9): WorkflowStateRequest, WorkflowStateResponse, WorkflowState, WorkflowStateReconciler, Plan, StateEntry, WorkflowStateTest, WorkflowStateRepositoryTest (+1 more)

### Community 2 - "ProjectController.java"
Cohesion: 0.08
Nodes (7): BoardController, ProjectController, TaskController, UserController, TaskResponse, UpdateTaskRequest, UserService

### Community 10 - "Project Listing Layer"
Cohesion: 0.07
Nodes (3): Pages and templates, ProjectSummaryResponse, ProjectPageControllerTest

### Community 12 - "notblank"
Cohesion: 0.13
Nodes (9): Page model contract, Phase 4 — REST API (delivered before phase 3), BoardColumnResponse, BoardResponse, ChangePasswordForm, CreateProjectRequest, EmailForm, UpdateProjectRequest (+1 more)

### Community 13 - "Application Configuration"
Cohesion: 0.05
Nodes (42): email, enabled, password, username, name, cachecontrol, must-revalidate, no-cache (+34 more)

### Community 14 - "ProjectPageController.java"
Cohesion: 0.08
Nodes (16): 5. Web UI (Thymeleaf), Accessibility and UX, Form DTOs (`dto`), Page error handling, Phase 3 — Web UI, Static assets, ProjectEditRequests, ProjectPageController (+8 more)

### Community 15 - "BoardPageControllerTest.java"
Cohesion: 0.11
Nodes (5): ProjectNotFoundException, BoardControllerTest, PrincipalConfig, PrincipalConfig, UserControllerTest

### Community 23 - "Test Application Configuration"
Cohesion: 0.10
Nodes (19): enabled, password, url, username, enabled, ddl-auto, jdbc, time_zone (+11 more)

### Community 25 - "org.junit.jupiter.api.BeforeEach"
Cohesion: 0.07
Nodes (7): KanbanBoardApplicationTests, ProjectMemberRepositoryTest, UserRepositoryTest, ProjectPrefixConcurrencyTest, TaskPositionLockingTest, TicketNumberConcurrencyTest, AccountFixture

### Community 26 - ".findAccessibleByUser"
Cohesion: 0.09
Nodes (3): Compliance, ProjectTaskCount, ProjectServiceTest

### Community 27 - "SecurityConfig.java"
Cohesion: 0.09
Nodes (5): Dependency matrix, AppConfig, SecurityConfig, SecuritySessionRevocation, SessionRevocation

### Community 30 - "CurrentUserProvider"
Cohesion: 0.15
Nodes (22): ADR-0021: Read-only user references for assignee, reporter, and tester, Alternatives considered, Compliance, Context, Decision, Implementation note (2026-12-18), Layered package mapping, Invariants and rules (+14 more)

### Community 32 - "RestApiIntegrationTest"
Cohesion: 0.12
Nodes (3): RestApiIntegrationTest, SecurityIntegrationTest, TestCsrf

### Community 33 - "App.js Board Interaction"
Cohesion: 0.29
Nodes (12): addStateRow(), cardsIn(), cleanupDrag(), clearDropState(), dropIndexFor(), initStateBuilder(), moveStateRow(), removeIndicator() (+4 more)

### Community 35 - "org.junit.jupiter.api.Test"
Cohesion: 0.09
Nodes (3): CreatedResponse, TaskNotFoundException, TaskControllerTest

### Community 36 - "ProjectMemberServiceTest"
Cohesion: 0.06
Nodes (12): Consequences, 3. Services, Enhancement branch — issue #7 (complete), AddProjectMemberRequest, ProjectMemberResponse, UserSummaryResponse, ProjectMember, ProjectAccessPolicy (+4 more)

### Community 38 - "UserRole"
Cohesion: 0.11
Nodes (6): KanbanUserDetails, SecurityCurrentUserProvider, UserRole, ADMIN, PROJECT_MANAGER, USER

### Community 42 - "Kanban Board — Entity Relationship Diagram"
Cohesion: 0.14
Nodes (13): Authentication and accounts, Commands, Configuration, Database notes, Documentation, IDE run button (the Play button), Kanban Board, Quick start (terminal or any tool) (+5 more)

### Community 43 - "SecurityIntegrationTest"
Cohesion: 0.09
Nodes (18): API, Authentication and account management, Build, Database, Development Guide, Environment variables, IDE, IDE run button (the Play button) (+10 more)

### Community 44 - "AccountServiceTest"
Cohesion: 0.16
Nodes (5): Decision, InitialAdminRequest, RegisterRequest, InitialAdminRequestTest, AccountServiceTest

### Community 60 - "ProjectMemberRepository"
Cohesion: 0.33
Nodes (7): ADR-0027: Role-based access control and project membership, Alternatives considered, Compliance, Consequences, Context, Decision, ProjectMemberRepository

### Community 62 - "org.springframework.transaction.annotation.Transactional"
Cohesion: 0.08
Nodes (11): ADR-0026: Strict owner isolation for projects, boards, and tasks, Alternatives considered, Compliance, Consequences, Context, Decision, ProjectRepository, TaskRepository (+3 more)

### Community 63 - "ADR-0004: Separate JPA entity and domain model"
Cohesion: 0.25
Nodes (7): ADR-0004: Separate JPA entity and domain model, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded

### Community 65 - "CurrentUserProvider"
Cohesion: 0.22
Nodes (9): ADR-0007: Project owns an implicit board, Alternatives considered, Amended by ADR-0019 (2026-12-15), Compliance, Consequences, Context, Decision, Implementation note (2026-12-02) (+1 more)

### Community 66 - "ProjectRepositoryTest"
Cohesion: 0.25
Nodes (8): ADR-0003: Enum-based workflow states, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02), Superseded (2026-12-15)

### Community 67 - "Kanban Board — Agent Guide"
Cohesion: 0.20
Nodes (9): Architecture law (Layered), Commands, graphify, Harness, Kanban Board — Agent Guide, Learning goals (Spring internals), Out of scope for the MVP, Status (+1 more)

### Community 68 - "ADR-0016: One local user until Spring Security"
Cohesion: 0.22
Nodes (9): ADR-0014: Introduce the `users` table ahead of Spring Security, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-03), Implementation note (2026-12-15) (+1 more)

### Community 69 - "AccountService"
Cohesion: 0.10
Nodes (4): InitialAdminBootstrap, DuplicateAccountException, AccountService, AuthPageControllerTest

### Community 71 - "AccountService.java"
Cohesion: 0.16
Nodes (3): AccountNotFoundException, ForbiddenOperationException, AdminPageControllerTest

### Community 72 - "ADR-0012: Spring Boot Layered Architecture"
Cohesion: 0.33
Nodes (6): ADR-0012: Spring Boot Layered Architecture, Alternatives considered, Compliance, Consequences, Context, Decision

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
Cohesion: 0.21
Nodes (8): Non-negotiables, ADR-0024: Spring Security authentication, sessions, BCrypt, and account management, Alternatives considered, Compliance, Consequences, Context, Decision, UserCredentials

### Community 81 - "controller/package-info.java"
Cohesion: 0.29
Nodes (6): ADR-0013: Constructor injection only, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 82 - "dto/package-info.java"
Cohesion: 0.25
Nodes (8): ADR-0015: Projects belong to a user, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), Implementation note (2026-12-18)

### Community 83 - "AdminBootstrapProperties"
Cohesion: 0.22
Nodes (6): ADR-0025: Initial administrator provisioned from startup configuration, Alternatives considered, Compliance, Consequences, Context, InitialAdminBootstrapTest

### Community 84 - "model/package-info.java"
Cohesion: 0.29
Nodes (7): ADR-0018: Version the JSON API in the URL, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded for the pre-release window (2026-12-15)

### Community 85 - "repository/package-info.java"
Cohesion: 0.29
Nodes (6): ADR-000N: <short decision title>, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 88 - "ADR-0019: Per-project workflow states"
Cohesion: 0.33
Nodes (6): ADR-0019: Per-project workflow states, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 90 - "ADR-0023: Drag-and-drop and within-column task reordering"
Cohesion: 0.29
Nodes (7): ADR-0023: Drag-and-drop and within-column task reordering, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-18)

### Community 91 - ".requireMaxLength"
Cohesion: 0.16
Nodes (3): InvalidRequestException, TextValidation, TextValidationTest

### Community 94 - "Priority"
Cohesion: 0.08
Nodes (29): Enum and role storage, Indexes and unique constraints, Kanban Board — Entity Relationship Diagram, Mermaid ERD, Migration history, `project_members`, `projects`, Relationships (+21 more)

### Community 95 - "org.springframework.web.bind.annotation.GetMapping"
Cohesion: 0.15
Nodes (6): AdminPageController, AuthPageController, CurrentUserAdvice, AccountRoleForm, AccountStatusForm, RegisterForm

### Community 98 - "Kanban Board — Plan"
Cohesion: 0.14
Nodes (13): 10. Testing summary, 11. Definition of done (MVP), 12. Out of scope, 13. Working agreement, 1. Product scope, 4. Database schema (V1–V9), 7. JPQL query inventory, 8. Roadmap and gates (+5 more)

### Community 99 - "Responsibilities"
Cohesion: 0.19
Nodes (11): Architecture Overview, Cross-cutting concerns, Decisions, Extended later, Layers, Package map, Responsibilities, Architecture (+3 more)

### Community 100 - "ADR-0022: Evolve `/api/v1` in place before the first release"
Cohesion: 0.29
Nodes (7): ADR-0022: Evolve `/api/v1` in place before the first release, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-18)

### Community 101 - "bootstrap.bundle.min.js"
Cohesion: 0.08
Nodes (48): be(), bi(), Ce(), D(), De(), _e(), ei(), F() (+40 more)

### Community 106 - "ADR-0016: One local user until Spring Security"
Cohesion: 0.25
Nodes (8): ADR-0016: One local user until Spring Security, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), Implementation note (2026-12-18)

### Community 107 - "ADR-0001: Clean Architecture with inward dependencies"
Cohesion: 0.29
Nodes (7): ADR-0001: Clean Architecture with inward dependencies, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded

### Community 108 - "ADR-0017: Hibernate-generated IDs and entity-owned timestamps"
Cohesion: 0.25
Nodes (8): ADR-0017: Hibernate-generated IDs and entity-owned timestamps, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), Implementation note (2026-12-18)

### Community 109 - "Security and accounts"
Cohesion: 0.13
Nodes (14): Request flows, Definition of Done — MVP, Known constraints (documented, not defects), Projects, Quality and documentation, REST contract, Security and accounts, Verification commands (+6 more)

### Community 110 - "ADR-0012-layered-architecture.md"
Cohesion: 0.11
Nodes (13): ADR-0009: Explicit application-level project deletion, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02), ADR-0010: JSON REST API replaces the server-rendered UI (+5 more)

### Community 112 - "ADR-0020: Human-readable ticket keys and per-project numbering"
Cohesion: 0.40
Nodes (5): ADR-0020: Human-readable ticket keys and per-project numbering, Alternatives considered, Consequences, Context, Decision

## Knowledge Gaps
- **13 isolated node(s):** `ADMIN`, `PROJECT_MANAGER`, `USER`, `HIGH`, `LOW` (+8 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 408 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **46 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AccountService` connect `AccountService` to `BoardPageControllerTest.java`, `User`, `SecurityConfig.java`, `CurrentUserProvider`, `org.junit.jupiter.api.Test`, `.currentAccount`, `AccountServiceTest`, `TaskServiceTest.java`, `org.springframework.transaction.annotation.Transactional`, `.changeEnabled`, `AccountService.java`, `.changePassword`, `AdminBootstrapProperties`, `.requireMaxLength`, `org.springframework.web.bind.annotation.GetMapping`?**
  _High betweenness centrality (0.028) - this node is a cross-community bridge._
- **Are the 3 inferred relationships involving `TaskServiceTest` (e.g. with `Consequences` and `Projects`) actually correct?**
  _`TaskServiceTest` has 3 INFERRED edges - model-reasoned connections that need verification._
- **What connects `ADMIN`, `PROJECT_MANAGER`, `USER` to the rest of the system?**
  _13 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Task Data Transfer Objects` be split into smaller, more focused modules?**
  _Cohesion score 0.05725554195566435 - nodes in this community are weakly interconnected._
- **Why does `CurrentUserProvider` connect `CurrentUserProvider` to `Task Data Transfer Objects`, `.findAccessibleByUser`, `SecurityConfig.java`, `ProjectMemberServiceTest`, `UserRole`, `AccountServiceTest`, `TaskServiceTest.java`, `ProjectMemberRepository`, `org.springframework.transaction.annotation.Transactional`, `AccountService`, `UserCredentials`, `dto/package-info.java`, `Priority`, `Kanban Board — Plan`, `Responsibilities`, `ADR-0016: One local user until Spring Security`, `Security and accounts`?**
  _High betweenness centrality (0.026) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `BoardPageControllerTest` (e.g. with `Projects` and `Enhancement branch — issue #7 (complete)`) actually correct?**
  _`BoardPageControllerTest` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `WorkflowState` be split into smaller, more focused modules?**
  _Cohesion score 0.1038961038961039 - nodes in this community are weakly interconnected._