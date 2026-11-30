---
name: Project Plan
description: Roadmap, current status, phase gates, definition of done, and MVP scope for the Kanban board. Use before starting or finishing any implementation phase.
---

# Kanban Board — Project Plan

Source plan: `kanban-plan.pdf` (17 sections). This skill is the working version: it tracks status and records
the corrections agreed during validation. Do not re-derive the architecture from the PDF without checking here.

## Status

Verified 2026-11-30 on this machine.

| Phase | State | Notes |
| --- | --- | --- |
| 0 — Environment | ✅ done | Java 25.0.5.1, Gradle 9.9.2, Boot 4.0.10, PostgreSQL 18.6, Flyway history created |
| 1 — Project foundation | 🟡 in progress | Dependencies/config/package rename done; layer skeleton, V1 migration, test profile, env docs remain |
| 2 — Domain | ⬜ not started | |
| 3 — Application | ⬜ not started | |
| 4 — Persistence adapter | ⬜ not started | |
| 5 — Web adapter | ⬜ not started | |
| 6 — Frontend | ⬜ not started | |
| 7 — Quality & extension | ⬜ not started | |

Harness (AGENTS.md, `.opencode/`, `docs/`, `scripts/`) is created. That is tooling, not a roadmap phase.

### Phase 1 remaining checklist

- [x] Rename base package to `com.example.kanban` (application class + test) — done 2026-11-30.
- [ ] Create layer packages under `com.example.kanban`: `domain/{model,exception}`,
      `application/{port/in,port/out,service,command,exception}`, `adapter/in/web/{request,response,mapper}`,
      `adapter/out/persistence`, `infrastructure/config`.
- [ ] Add `src/main/resources/db/migration/V1__create_tasks_table.sql` (see `persistence` skill).
- [ ] Add `src/test/resources/application-test.yaml` and the `testcontainers` tag split in `build.gradle`
      (see `testing` skill).
- [ ] Add `.env.example` and ignore `.env` in `.gitignore`.
- [ ] `git init` and make the initial commit (the plan requires version control).
- [ ] Gate: `./gradlew check` green, `./scripts/verify-architecture.sh` green.

**Do not add `TaskJpaEntity` before V1 exists.** `ddl-auto: validate` will fail startup otherwise.

## Decisions (deltas from the PDF)

| Topic | Decision | Why |
| --- | --- | --- |
| Base package | `com.example.kanban` | Matches `group = 'com.example'` and the PDF |
| Integration tests | Local `kanban_test` DB by default; Testcontainers tagged and excluded | No Docker/Podman installed |
| Transactions | `TransactionTemplate` decorator in infrastructure | `@Transactional` on services leaks Spring and is proxy-fragile |
| Optimistic locking | Deferred; documented, not half-implemented | A `version` only on the JPA entity does not protect a map-to-domain adapter |
| Timestamps | Injected `Clock`, `Instant` passed into domain | Deterministic tests |
| Board ordering | `EnumMap` / ordered list | Guarantees Backlog→Done column order |
| Dependency-rule enforcement | ArchUnit test + `scripts/verify-architecture.sh` | Convention alone is not enforced |
| Bootstrap delivery | Vendored static assets, no CDN | Offline development |
| Reordering | Append-to-end only in MVP | Drag-and-drop is a later feature |

## Phase gates

Implement one phase per change set. A phase is done only when its deliverable and gate pass.

| Phase | Deliverable | Gate |
| --- | --- | --- |
| 2 Domain | `Task`, `WorkflowState`, invariants, domain exceptions | domain unit tests, no Spring on classpath needed |
| 3 Application | 6 inbound ports, `TaskRepository`, services, commands, errors | Mockito unit tests for every use case |
| 4 Persistence | JPA entity, Spring Data repo, adapter, mapper, JPQL | Testcontainers or `kanban_test` integration tests |
| 5 Web | controllers, request DTOs, mapper, `@ControllerAdvice` | MockMvc tests for routes, redirects, errors |
| 6 Frontend | board, fragments, modals, state movement, styling | manual walkthrough + template rendering tests |
| 7 Quality | complete test pyramid, ADRs, extension notes | `./gradlew check`, arch guard, DoD checklist |

Use `/phase <n>`. Run `/verify` before claiming a gate passed.

## Definition of done (MVP)

Tracked in `docs/definition-of-done.md`. Summary:

- App starts on Java 25 and connects to PostgreSQL.
- Flyway owns the schema; all four states exist and are enforced.
- Tasks can be created, edited, deleted, and moved between all four states.
- The board renders tasks in the correct columns and preserves positions.
- Domain and application tests run without Spring.
- Persistence and web integration tests pass.
- No framework dependency leaks into `domain` or `application`.
- `./gradlew check` and `scripts/verify-architecture.sh` are green.

## Explicitly out of scope

REST API, auth/users, multiple boards, drag-and-drop, DB-backed workflow states, notifications, activity
history, due dates, labels, priorities. The architecture must make them addable — not present.

## Adding a workflow state later

An enum change requires: enum constant + new Flyway migration replacing `chk_task_state` + a test asserting
the enum and DB constraint agree + UI column. Record the decision before doing it. See ADR-0003.

## Working agreement

1. Pick one phase; read its skill.
2. Tests first or with the code — never "later".
3. Run the gate; do not start the next phase in the same change set.
4. Update this status table only after the gate passes.
5. If the plan and the code disagree, stop and record why in an ADR.
