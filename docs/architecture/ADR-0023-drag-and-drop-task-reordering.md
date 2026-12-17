# ADR-0023: Drag-and-drop and within-column task reordering

- **Status:** accepted
- **Date:** 2026-12-17
- **Deciders:** project author

## Context

Tasks are ordered by `tasks.position` within each `(project_id, state_id)` column. Until now the only way to
change a task's order was append-to-end on create or on a cross-column move (`moveTask`), and the board page
offered only a select + Move fallback. Users expect to drag cards between columns and to reorder cards within
a column, and the board also needs workflow-state editing in place without leaving the board.

The existing position rules and schema already tolerate gaps: there is no unique constraint on
`(project_id, state_id, position)`. State changes remain a separate concern (`PUT .../tasks/{taskId}/state`)
and must keep their current append-to-end semantics for existing API clients.

## Decision

We will add drag-and-drop as a client-side enhancement over the existing POST forms and add an additive
position sub-resource for within-column reordering:

- **Cross-column drag** submits the card's existing move form for the destination column's `stateId`. The
  service `moveTask` is unchanged and keeps appending to the end of the destination column.
- **Same-column drag** computes the zero-based final index after removing the dragged task from the column and
  submits the card's reorder form to the new position sub-resource:
  - API: `PUT /api/v1/projects/{projectId}/tasks/{taskId}/position` with `{ "position": <index> }`.
  - Page: `POST /projects/{projectId}/tasks/{taskId}/position` with form field `position`.
- `TaskService.reorderTask(projectId, taskId, request)` loads the task and its state project-scoped, loads the
  column ordered by `position ASC, id ASC`, validates that `position` is between `0` and `column.size() - 1`,
  treats a request for the current index as a no-op, and otherwise removes/reinserts the task at the requested
  index and normalizes the column to `0..n-1`. Only the moved task and tasks whose position changed are
  touched. Invalid positions are `IllegalArgumentException` → `400`; a missing or cross-project task is `404`.
- No Flyway migration is required: the existing non-unique `(project_id, state_id, position)` schema supports
  normalization inside the service transaction.
- **Accessible fallbacks remain authoritative controls:** the task card keeps the select + Move form for state
  changes and adds Move up/Move down buttons (posting `/position`) for within-column reordering. Drag-and-drop
  is progressive enhancement; no business rule lives in JavaScript.
- The board header exposes **Edit workflow** in place. The board hosts the same project edit modal, and its
  board-scoped form posts to `POST /projects/{projectId}/board/edit`, which delegates to
  `ProjectService.updateProject` and redirects back to the board. The project prefix remains read-only and
  immutable.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Reuse `PUT .../state` for reordering | Mixes two concerns; state move is append-to-end and has no position field; clients relying on move semantics would change |
| Add position to the task update endpoint | Task update explicitly never changes state or position; keeping position on its own sub-resource keeps semantics clear |
| Store a fractional/dense decimal position | Requires a schema type change and still needs rebalancing; integer normalization inside one transaction is simpler |
| Add a unique constraint on `(project_id, state_id, position)` | Reorder swaps would violate it mid-update and append-to-end with gaps is already the storage contract |
| Implement drag-and-drop with a third-party JS library | Adds a large dependency and a build step for a small enhancement; native HTML5 drag events are enough |
| Make drag-and-drop the only ordering mechanism | Breaks keyboard/touch accessibility and would require JavaScript for core workflow operations |
| Renormalize on every board read | Writes on reads; normalization belongs to the reorder mutation only |

## Consequences

**Positive**

- Users can reorder tasks within a column through drag-and-drop, Move up/down buttons, or the position API.
- Existing move semantics and API contracts are untouched; the new endpoint is additive.
- Reorder is project-scoped and validates the index against the actual column size.
- Gaps from prior moves are normalized when a reorder happens; no migration or unique constraint is needed.
- Workflow states can be edited directly from the board with the same validation and field-error behavior as
  the projects page.

**Negative / costs**

- Another task sub-resource and service method to maintain and test (14 service methods total).
- Normalizing a column updates potentially many task rows in one transaction; acceptable for the MVP's
  column sizes.
- Drag-and-drop depends on JavaScript for the enhancement and should be manually verified in a browser; the
  server-rendered controls remain the source of truth.

**Neutral / follow-up**

- `PLAN.md`, `AGENTS.md`, architecture/ERD/development docs, and the skills remove drag-and-drop and
  task-reordering-beyond-append-to-end from "out of scope" and document the new route and semantics.
- Multi-select drag, cross-column insertion at an arbitrary index, and automatic ordering by priority remain
  out of scope.

## Compliance

- Service tests cover reorder down/up/gap normalization, no-op `updatedAt`, invalid index, and missing or
  cross-project tasks.
- Repository tests cover `findAllForProjectState` scoping and `position ASC, id ASC` ordering.
- REST tests cover `PUT .../position` success, validation `400`, out-of-range `400`, and cross-project `404`.
- Page tests cover the position form, board edit modal, validation re-render, and drag/move fallback markup.
- `./scripts/verify-architecture.sh` and `./gradlew check` are the gate.
