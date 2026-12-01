---
name: Project and Board Rules
description: Cross-layer playbook for projects, per-project boards, task scoping, priority, routes, and project deletion. Use for any change that adds or alters project/board behavior.
---

# Project and Board Rules

Use this skill together with `clean-architecture` for boundaries, `persistence` for SQL, `thymeleaf` for pages,
and `testing` for coverage. The authoritative plan is `PLAN.md`.

## Terminology

| Term | Meaning |
| --- | --- |
| Project | Aggregate with `id`, `name`, optional `description`, timestamps. |
| Board | A projection of one project's tasks into the four fixed states. No table, no entity. |
| Task | Belongs to exactly one project; has state, priority, and position. |
| All-projects page | `/projects`; lists every project with task count and last update. |
| Project board page | `/projects/{projectId}/board`; renders the four columns. |

One project has exactly one board. Multiple boards per project are out of scope.

## Scoping rules

1. Every task operation takes a `projectId`.
2. Task lookup uses `findByProjectIdAndId(projectId, taskId)`; there is no application-level unscoped lookup.
3. A task in another project returns `TaskNotFoundException` → 404.
4. `CreateTask` verifies `ProjectRepository.existsById(projectId)` first; otherwise
   `ProjectNotFoundException` → 404.
5. Board rendering loads only `taskRepository.findByProjectId(projectId)`.
6. Counts use `taskRepository.countByProject()`; no per-project count queries in a loop.
7. A missing project on any project route is 404, including its board.

## Data rules

| Field | Rule |
| --- | --- |
| `Task.projectId` | Immutable after creation |
| `Task.priority` | `LOW/MEDIUM/HIGH/URGENT`; default `MEDIUM`; required |
| `Task.position` | 0-based, scoped to `(projectId, state)`, append-to-end |
| `Project.name` | Trimmed, non-empty, ≤120 chars; duplicates allowed |
| `Task.title` | Trimmed, non-empty, ≤150 chars |
| `Project.updatedAt` | Changes on project edit only |
| `Task.updatedAt` | Changes on edit and on a real state change; not on same-state move |

`UpdateTask` changes title, description, and priority. State and position change only through `MoveTask`.
Priority does not affect ordering or filtering in the MVP.

## Routes

| Method | Route | Use case |
| --- | --- | --- |
| GET | `/` | Redirect `/projects` |
| GET | `/projects` | `ListProjects` |
| POST | `/projects` | `CreateProject` |
| POST | `/projects/{p}/update` | `UpdateProject` |
| POST | `/projects/{p}/delete` | `DeleteProject` |
| GET | `/projects/{p}/board` | `GetBoard` |
| GET | `/projects/{p}/tasks/{t}` | `GetTask` |
| POST | `/projects/{p}/tasks` | `CreateTask` |
| POST | `/projects/{p}/tasks/{t}/update` | `UpdateTask` |
| POST | `/projects/{p}/tasks/{t}/move` | `MoveTask` |
| POST | `/projects/{p}/tasks/{t}/delete` | `DeleteTask` |

Controllers never accept a task id without the project id in the path.

## Project deletion

```
POST /projects/{p}/delete
  → confirmation modal shows the task count
  → DeleteProjectUseCase
  → decorator opens one transaction
      → taskRepository.deleteByProjectId(p)
      → projectRepository.deleteById(p)
  ← redirect:/projects
```

- FK is `ON DELETE RESTRICT`; the application owns the cascade.
- Missing project → `ProjectNotFoundException` → 404.
- No soft delete, no archive, no undo in the MVP.
- If the use case fails after deleting tasks, the transaction rolls back both.

## Priority presentation

| Priority | Bootstrap badge |
| --- | --- |
| `LOW` | `text-bg-secondary` |
| `MEDIUM` | `text-bg-info` |
| `HIGH` | `text-bg-warning` |
| `URGENT` | `text-bg-danger` |

Priority is visible on every task card and editable in the create/edit modal. It is not an ordering key.

## Common mistakes

- `taskRepository.findById(taskId)` in a use case — unscoped, leaks/updates cross-project tasks.
- Passing only `taskId` in routes — encourages global lookup.
- Computing `nextPosition` without `projectId` — mixes boards.
- Making `projectId` mutable or reassigning tasks between projects.
- Using `@ManyToOne` in the JPA entity for the MVP — adds lazy-loading risk without benefit.
- Deleting a project through DB cascade while claiming the app owns the policy.
- Sorting a column by priority "because it is there".
- Adding a `boards` table or `Board` entity for a one-board-per-project model.

## Checklist

- [ ] Every changed route includes the project id.
- [ ] Every changed port method is project-scoped.
- [ ] Cross-project access test exists and expects not-found.
- [ ] Positions are computed per `(project, state)`.
- [ ] Priority is required, defaulted, persisted as a string, and displayed.
- [ ] Project deletion goes through the use case and one transaction.
- [ ] Project list uses one grouped count query.
- [ ] `PLAN.md`, ADRs, and templates agree with the implementation.
