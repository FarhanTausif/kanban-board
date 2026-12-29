# Graph Report - kanban-board  (2026-12-29)

## Corpus Check
- 195 files · ~106,418 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 8 file(s) not represented in the graph (top: (none) 4, .example 1, .jar 1)

## Summary
- 2216 nodes · 7409 edges · 110 communities (55 shown, 55 thin omitted)
- Extraction: 77% EXTRACTED · 23% INFERRED · 0% AMBIGUOUS · INFERRED: 1710 edges (avg confidence: 0.87)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `25872bd6`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Task Data Transfer Objects
- WorkflowState
- ProjectController.java
- Project
- Vendor Bootstrap JS Bundle
- RestExceptionHandler
- xn
- Board Page Controller Tests
- Vendor Bootstrap Touch Events
- uuid
- Project Listing Layer
- BoardPageController.java
- notblank
- Application Configuration
- org.springframework.web.bind.annotation.PostMapping
- BoardPageControllerTest.java
- User
- ProjectRepository
- us
- Vendor Bootstrap Base
- ADR-0009: Explicit application-level project deletion
- Test Application Configuration
- .createProject
- TaskPositionLockingTest.java
- .findAccessibleByUser
- SecurityConfig.java
- list
- AuthPageControllerTest
- UserRepository
- W
- RestApiIntegrationTest
- App.js Board Interaction
- Vendor Bootstrap Scrollspy
- org.junit.jupiter.api.Test
- ProjectMemberServiceTest
- org.springframework.jdbc.core.JdbcTemplate
- UserRole
- org.springframework.transaction.annotation.Transactional
- CurrentUserProvider
- Kanban Board — Plan
- Kanban Board — Entity Relationship Diagram
- SecurityIntegrationTest
- AccountServiceTest
- Dev DB Script
- Architecture Guard Script
- ADR-0017: Hibernate-generated IDs and entity-owned timestamps
- tools.jackson.databind.json.JsonMapper
- AccountServiceTest.java
- TaskType
- ADR-0010: JSON REST API replaces the server-rendered UI
- com.example.kanban.model.Project
- Zn
- TaskPositionLockingTest
- CurrentUserProvider
- ProjectRepositoryTest
- Kanban Board — Agent Guide
- ADR-0016: One local user until Spring Security
- Zn
- .user
- AccountService.java
- org.springframework.data.jpa.repository.Query
- TaskService
- ADR-0005: Transaction boundary via decorators
- LocalCurrentUserProvider
- RestExceptionHandler
- verify-architecture.sh
- build.gradle
- ot
- UserRole
- controller/package-info.java
- dto/package-info.java
- AdminBootstrapProperties
- model/package-info.java
- repository/package-info.java
- TaskResponse
- 5. Web UI (Thymeleaf)
- ADR-0019: Per-project workflow states
- Priority
- ADR-0023: Drag-and-drop and within-column task reordering
- .requireMaxLength
- ADR-0010: JSON REST API replaces the server-rendered UI
- .write
- Kanban Board — Entity Relationship Diagram
- TicketNumberConcurrencyTest
- TaskPositionLockingTest
- ADR-0017: Hibernate-generated IDs and entity-owned timestamps
- Phase 4 — REST API (delivered before phase 3)
- on
- ProjectRepositoryTest
- AppConfig
- ADR-0012: Spring Boot Layered Architecture
- org.springframework.security.core.session.SessionRegistry
- TicketNumberConcurrencyTest
- ADR-0012-layered-architecture.md
- ADR-0020: Human-readable ticket keys and per-project numbering
- ProjectNotFoundException

## God Nodes (most connected - your core abstractions)
1. `TaskServiceTest` - 64 edges
2. `BoardPageControllerTest` - 59 edges
3. `ProjectRepository` - 56 edges
4. `AccountService` - 52 edges
5. `ProjectServiceTest` - 51 edges
6. `CurrentUserProvider` - 51 edges
7. `AccountServiceTest` - 50 edges
8. `UserRole` - 49 edges
9. `ProjectPageControllerTest` - 45 edges
10. `TaskService` - 42 edges

## Surprising Connections (you probably didn't know these)
- `Status` --references--> `RestExceptionHandler`  [INFERRED]
  AGENTS.md → src/main/java/com/example/kanban/controller/RestExceptionHandler.java
- `Phase 3 — Web UI` --references--> `MoveTaskForm`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/dto/MoveTaskForm.java
- `Project` --references--> `CurrentUserProvider`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/service/CurrentUserProvider.java
- `4. Database schema (V1–V9)` --references--> `UserCredentials`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/repository/UserRepository.java
- `Page error handling` --references--> `PageExceptionHandler`  [INFERRED]
  PLAN.md → src/main/java/com/example/kanban/controller/PageExceptionHandler.java

## Import Cycles
- None detected.

## Communities (110 total, 55 thin omitted)

### Community 0 - "Task Data Transfer Objects"
Cohesion: 0.06
Nodes (7): MoveTaskRequest, ReorderTaskRequest, Task, Builder, TaskTest, TaskRepositoryTest, TaskServiceTest

### Community 1 - "WorkflowState"
Cohesion: 0.10
Nodes (9): WorkflowStateResponse, WorkflowState, WorkflowStateDefaults, WorkflowStateReconciler, Plan, StateEntry, WorkflowStateTest, WorkflowStateRepositoryTest (+1 more)

### Community 2 - "ProjectController.java"
Cohesion: 0.10
Nodes (5): BoardController, ProjectController, TaskController, UserController, UserService

### Community 4 - "Vendor Bootstrap JS Bundle"
Cohesion: 0.08
Nodes (48): be(), bi(), Ce(), D(), De(), _e(), ei(), F() (+40 more)

### Community 11 - "BoardPageController.java"
Cohesion: 0.15
Nodes (8): Phase 3 — Web UI, ProjectEditRequests, ProjectPageController, ProjectEditForm, WorkflowStateRow, ProjectForm, ProjectRequest, ReorderTaskForm

### Community 13 - "Application Configuration"
Cohesion: 0.05
Nodes (42): email, enabled, password, username, name, cachecontrol, must-revalidate, no-cache (+34 more)

### Community 14 - "org.springframework.web.bind.annotation.PostMapping"
Cohesion: 0.14
Nodes (3): AccountPageController, BoardPageController, ProjectMemberForm

### Community 15 - "BoardPageControllerTest.java"
Cohesion: 0.12
Nodes (4): BoardControllerTest, PrincipalConfig, PrincipalConfig, UserControllerTest

### Community 17 - "ProjectRepository"
Cohesion: 0.15
Nodes (7): Decision, Layered package mapping, Phase 2 — Backend, ProjectMemberRepository, ProjectRepository, WorkflowStateRepository, ProjectPrefixConcurrencyTest

### Community 18 - "us"
Cohesion: 0.06
Nodes (4): d(), _s, us, Vi

### Community 21 - "Vendor Bootstrap Base"
Cohesion: 0.12
Nodes (3): B, Q, U

### Community 22 - "ADR-0009: Explicit application-level project deletion"
Cohesion: 0.22
Nodes (7): ADR-0009: Explicit application-level project deletion, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02)

### Community 23 - "Test Application Configuration"
Cohesion: 0.10
Nodes (19): enabled, password, url, username, enabled, ddl-auto, jdbc, time_zone (+11 more)

### Community 30 - "UserRepository"
Cohesion: 0.08
Nodes (19): ADR-0021: Read-only user references for assignee, reporter, and tester, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-18), ADR-0024: Spring Security authentication, sessions, BCrypt, and account management (+11 more)

### Community 32 - "RestApiIntegrationTest"
Cohesion: 0.07
Nodes (9): ADR-0027: Role-based access control and project membership, Alternatives considered, Compliance, Consequences, Context, RestApiIntegrationTest, SecurityIntegrationTest, AccountFixture (+1 more)

### Community 33 - "App.js Board Interaction"
Cohesion: 0.29
Nodes (12): addStateRow(), cardsIn(), cleanupDrag(), clearDropState(), dropIndexFor(), initStateBuilder(), moveStateRow(), removeIndicator() (+4 more)

### Community 35 - "org.junit.jupiter.api.Test"
Cohesion: 0.07
Nodes (5): CreatedResponse, TaskNotFoundException, ProjectControllerTest, TaskControllerTest, PriorityTest

### Community 36 - "ProjectMemberServiceTest"
Cohesion: 0.09
Nodes (7): Enhancement branch — issue #7 (complete), AddProjectMemberRequest, ProjectMemberResponse, ProjectMember, ProjectMemberRepositoryTest, ProjectMemberServiceTest, TestEntities

### Community 39 - "org.springframework.transaction.annotation.Transactional"
Cohesion: 0.12
Nodes (7): 3. Services, Behaviors, Page routes, RegisterRequest, AccountService, SessionRevocation, AccountPageControllerTest

### Community 40 - "CurrentUserProvider"
Cohesion: 0.10
Nodes (28): Decision, Architecture Overview, Cross-cutting concerns, Decisions, Dependency matrix, Extended later, Layers, Package map (+20 more)

### Community 41 - "Kanban Board — Plan"
Cohesion: 0.17
Nodes (11): 10. Testing summary, 12. Out of scope, 13. Working agreement, 1. Product scope, 4. Database schema (V1–V9), 7. JPQL query inventory, 8. Roadmap and gates, 9. Decisions (+3 more)

### Community 42 - "Kanban Board — Entity Relationship Diagram"
Cohesion: 0.13
Nodes (14): Authentication and accounts, Commands, Configuration, Database notes, Documentation, IDE run button (the Play button), Kanban Board, Project layout (+6 more)

### Community 43 - "SecurityIntegrationTest"
Cohesion: 0.09
Nodes (18): API, Authentication and account management, Build, Database, Development Guide, Environment variables, IDE, IDE run button (the Play button) (+10 more)

### Community 44 - "AccountServiceTest"
Cohesion: 0.21
Nodes (3): Decision, InitialAdminRequest, InitialAdminRequestTest

### Community 60 - "TaskType"
Cohesion: 0.15
Nodes (13): 2. Domain model (JPA entities), Enums, Project, Task, User (account), WorkflowState, TaskType, BUG (+5 more)

### Community 63 - "Zn"
Cohesion: 0.12
Nodes (6): AdminPageController, AuthPageController, CurrentUserAdvice, AccountRoleForm, AccountStatusForm, RegisterForm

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

### Community 71 - "AccountService.java"
Cohesion: 0.15
Nodes (3): AccountNotFoundException, ForbiddenOperationException, AdminPageControllerTest

### Community 72 - "org.springframework.data.jpa.repository.Query"
Cohesion: 0.11
Nodes (14): ADR-0016: One local user until Spring Security, Alternatives considered, Compliance, Consequences, Context, Implementation note (2026-12-15), Implementation note (2026-12-18), ADR-0026: Strict owner isolation for projects, boards, and tasks (+6 more)

### Community 73 - "TaskService"
Cohesion: 0.31
Nodes (3): TaskRepository, ProjectService, TaskService

### Community 74 - "ADR-0005: Transaction boundary via decorators"
Cohesion: 0.29
Nodes (7): ADR-0005: Transaction boundary via decorators, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded

### Community 75 - "LocalCurrentUserProvider"
Cohesion: 0.29
Nodes (6): ADR-0002: Single Gradle module, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 76 - "RestExceptionHandler"
Cohesion: 0.14
Nodes (3): Decision, PageExceptionHandler, RestExceptionHandler

### Community 77 - "verify-architecture.sh"
Cohesion: 0.29
Nodes (6): ADR-0006: Integration testing without Docker, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 78 - "build.gradle"
Cohesion: 0.29
Nodes (7): ADR-0008: Priority enum persisted as a string, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-02)

### Community 80 - "UserRole"
Cohesion: 0.13
Nodes (8): Non-negotiables, Decision, ChangePasswordRequest, UserRole, ADMIN, PROJECT_MANAGER, USER, UserCredentials

### Community 81 - "controller/package-info.java"
Cohesion: 0.29
Nodes (6): ADR-0013: Constructor injection only, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 82 - "dto/package-info.java"
Cohesion: 0.25
Nodes (8): ADR-0015: Projects belong to a user, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), Implementation note (2026-12-18)

### Community 83 - "AdminBootstrapProperties"
Cohesion: 0.14
Nodes (10): ADR-0025: Initial administrator provisioned from startup configuration, Alternatives considered, Compliance, Consequences, Context, Invariants and rules, Security and accounts, AdminBootstrapProperties (+2 more)

### Community 84 - "model/package-info.java"
Cohesion: 0.29
Nodes (7): ADR-0018: Version the JSON API in the URL, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded for the pre-release window (2026-12-15)

### Community 85 - "repository/package-info.java"
Cohesion: 0.29
Nodes (6): ADR-000N: <short decision title>, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 87 - "5. Web UI (Thymeleaf)"
Cohesion: 0.18
Nodes (9): 5. Web UI (Thymeleaf), Accessibility and UX, Form DTOs (`dto`), Page error handling, Page model contract, Pages and templates, Static assets, ChangePasswordForm (+1 more)

### Community 88 - "ADR-0019: Per-project workflow states"
Cohesion: 0.33
Nodes (6): ADR-0019: Per-project workflow states, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 89 - "Priority"
Cohesion: 0.19
Nodes (8): CreateTaskRequest, TaskForm, TaskRequest, Priority, HIGH, LOW, MEDIUM, URGENT

### Community 90 - "ADR-0023: Drag-and-drop and within-column task reordering"
Cohesion: 0.29
Nodes (7): ADR-0023: Drag-and-drop and within-column task reordering, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-18)

### Community 92 - "ADR-0010: JSON REST API replaces the server-rendered UI"
Cohesion: 0.14
Nodes (12): ADR-0010: JSON REST API replaces the server-rendered UI, Alternatives considered, Compliance, Consequences, Context, Decision, ADR-0011: Thymeleaf UI plus JSON REST API over one core, Alternatives considered (+4 more)

### Community 94 - "Kanban Board — Entity Relationship Diagram"
Cohesion: 0.15
Nodes (13): Enum and role storage, Indexes and unique constraints, Kanban Board — Entity Relationship Diagram, Mermaid ERD, Migration history, `project_members`, `projects`, Relationships (+5 more)

### Community 99 - "ADR-0017: Hibernate-generated IDs and entity-owned timestamps"
Cohesion: 0.25
Nodes (8): ADR-0017: Hibernate-generated IDs and entity-owned timestamps, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-15), Implementation note (2026-12-18)

### Community 100 - "Phase 4 — REST API (delivered before phase 3)"
Cohesion: 0.13
Nodes (17): ADR-0022: Evolve `/api/v1` in place before the first release, Alternatives considered, Compliance, Consequences, Context, Decision, Implementation note (2026-12-18), 6. REST API (+9 more)

### Community 104 - "ADR-0012: Spring Boot Layered Architecture"
Cohesion: 0.33
Nodes (6): ADR-0012: Spring Boot Layered Architecture, Alternatives considered, Compliance, Consequences, Context, Decision

### Community 107 - "ADR-0012-layered-architecture.md"
Cohesion: 0.11
Nodes (14): ADR-0001: Clean Architecture with inward dependencies, Alternatives considered, Compliance, Consequences, Context, Decision, Superseded, ADR-0004: Separate JPA entity and domain model (+6 more)

### Community 108 - "ADR-0020: Human-readable ticket keys and per-project numbering"
Cohesion: 0.40
Nodes (5): ADR-0020: Human-readable ticket keys and per-project numbering, Alternatives considered, Consequences, Context, Decision

## Knowledge Gaps
- **13 isolated node(s):** `ADMIN`, `PROJECT_MANAGER`, `USER`, `HIGH`, `LOW` (+8 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 408 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **55 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Architecture Overview` connect `CurrentUserProvider` to `User`, `UserRepository`, `AdminBootstrapProperties`?**
  _High betweenness centrality (0.054) - this node is a cross-community bridge._
- **Are the 3 inferred relationships involving `TaskServiceTest` (e.g. with `Consequences` and `Projects`) actually correct?**
  _`TaskServiceTest` has 3 INFERRED edges - model-reasoned connections that need verification._
- **What connects `ADMIN`, `PROJECT_MANAGER`, `USER` to the rest of the system?**
  _13 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Task Data Transfer Objects` be split into smaller, more focused modules?**
  _Cohesion score 0.05683229813664596 - nodes in this community are weakly interconnected._
- **Why does `3. Services` connect `org.springframework.transaction.annotation.Transactional` to `Task Data Transfer Objects`, `Board Page Controller Tests`, `Project Listing Layer`, `ProjectRepository`, `.createProject`, `.findAccessibleByUser`, `UserRepository`, `org.junit.jupiter.api.Test`, `ProjectMemberServiceTest`, `CurrentUserProvider`, `Kanban Board — Plan`, `AccountServiceTest`, `com.example.kanban.model.Project`, `.user`, `TaskService`, `UserRole`, `Phase 4 — REST API (delivered before phase 3)`?**
  _High betweenness centrality (0.034) - this node is a cross-community bridge._
- **Are the 7 inferred relationships involving `ProjectRepository` (e.g. with `Compliance` and `Consequences`) actually correct?**
  _`ProjectRepository` has 7 INFERRED edges - model-reasoned connections that need verification._
- **Should `WorkflowState` be split into smaller, more focused modules?**
  _Cohesion score 0.0992313067784766 - nodes in this community are weakly interconnected._