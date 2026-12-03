# ADR-0009: Explicit application-level project deletion

- **Status:** accepted
- **Date:** 2026-12-01
- **Deciders:** project author

## Context

Deleting a project with tasks can destroy a whole board. The options are database cascade, application-level
cascade, blocking deletion until empty, or archiving. The MVP wants a simple delete action but explicit,
testable behavior.

## Decision

We will delete projects through `DeleteProjectUseCase` in one transaction: it loads the project (404 if
missing), deletes the project's tasks via `TaskRepository.deleteByProjectId`, then deletes the project via
`ProjectRepository.deleteById`. The foreign key is `ON DELETE RESTRICT`, so direct SQL cannot silently cascade.
The UI dialog and the API project list expose the task count so a person or client can confirm before deleting.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| `ON DELETE CASCADE` only | Fast, but hides data loss in schema behavior and bypasses the use case |
| Block deletion while tasks exist | Safest, but forces manual cleanup and a poor UX for the main delete action |
| Archive/soft delete | Better recovery, but adds `archived_at`, filtering, read-only rules, and more tests |
| Delete tasks in the controller | Breaks the use-case boundary and transaction ownership |

## Consequences

**Positive**

- Destructive behavior is visible, testable, and owned by one use case.
- One transaction; a failure rolls back tasks and project together.
- Direct SQL deletes are blocked by the FK, preventing accidental whole-board loss.
- No schema or domain special cases beyond the delete method.

**Negative / costs**

- No undo, recycle bin, or archive.
- Bulk task deletion bypasses entity lifecycle callbacks (none are used).
- Client-side confirmation is advisory; the backend always deletes when asked.
- Deleting a large board loads nothing but still issues a bulk delete, which can lock many rows.

**Neutral / follow-up**

- Confirmation text must include the task count from the project summary.
- Archiving can be added later as a superseding ADR without changing the delete contract.

## Compliance

- `fk_tasks_project ... ON DELETE RESTRICT` in V1.
- `DeleteProjectService` calls `deleteByProjectId` before `deleteById`.
- The decorator wraps the use case in one write transaction.
- Tests assert order, rollback, and FK rejection for direct deletes.

## Implementation note (2026-12-02)

The decision is unchanged after [ADR-0012](ADR-0012-layered-architecture.md). In the layered code the cascade
lives in `ProjectService.deleteProject` (`@Transactional`); there is no use-case interface or decorator.
