---
name: Project and Board Rules
description: Cross-layer playbook for projects, per-project boards, task scoping, priority, REST routes, payloads, and project deletion. Use for any change that adds or alters project/board behavior.
---

# Project and Board Rules

Use this skill together with `clean-architecture` for boundaries, `persistence` for SQL, `thymeleaf` for pages,
`rest-api` for HTTP conventions, and `testing` for coverage. The authoritative plan is `PLAN.md`.

## Terminology

| Term | Meaning |
| --- | --- |
| Project | Aggregate with `id`, `name`, optional `description`, timestamps. |
| Board | A projection of one project's tasks into the four fixed states. No table, no entity. |
| Task | Belongs to exactly one project; has state, priority, and position. |
| Project collection | `GET /projects` (HTML) and `GET /api/projects` (JSON); every project with task count and last update. |
| Project board resource | `GET /projects/{projectId}/board` (HTML) and `GET /api/projects/{projectId}/board` (JSON). |

One project has exactly one board. Multiple boards per project are out of scope.

## Scoping rules

1. Every task operation takes a `projectId`.
2. Task lookup uses `findByProjectIdAndId(projectId, taskId)`; there is no application-level unscoped lookup.
3. A task in another project returns `TaskNotFoundException` → 404.
4. `CreateTask` verifies `ProjectRepository.existsById(projectId)` first; otherwise
   `ProjectNotFoundException` → 404.
5. Board responses load only `taskRepository.findByProjectId(projectId)`.
6. Counts use `taskRepository.countByProject()`; no per-project count queries in a loop.
7. A missing project on any project route is 404, including its board and task collection.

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

Two surfaces, one core. Page routes return HTML; API routes return JSON under `/api`.

### Pages (`adapter/in/web`)

HTML forms can send only `GET` and `POST`, so mutations are POST-redirect-GET.

| Method | Path | Use case | Result |
| --- | --- | --- | --- |
| GET | `/` | — | redirect to `/projects` |
| GET | `/projects` | `ListProjects` | `projects` view |
| POST | `/projects` | `CreateProject` | redirect to `/projects` |
| POST | `/projects/{p}` | `UpdateProject` | redirect to `/projects` |
| POST | `/projects/{p}/delete` | `DeleteProject` | redirect to `/projects` |
| GET | `/projects/{p}/board` | `GetBoard` | `board` view |
| POST | `/projects/{p}/tasks` | `CreateTask` | redirect to the board |
| POST | `/projects/{p}/tasks/{t}` | `UpdateTask` | redirect to the board |
| POST | `/projects/{p}/tasks/{t}/state` | `MoveTask` | redirect to the board |
| POST | `/projects/{p}/tasks/{t}/delete` | `DeleteTask` | redirect to the board |

### API (`adapter/in/rest`)

| Method | Path | Use case | Success |
| --- | --- | --- | --- |
| GET | `/api/projects` | `ListProjects` | 200 array |
| POST | `/api/projects` | `CreateProject` | 201 + `Location` + id |
| GET | `/api/projects/{p}` | `GetProject` | 200 object |
| PUT | `/api/projects/{p}` | `UpdateProject` | 200 object |
| DELETE | `/api/projects/{p}` | `DeleteProject` | 204 |
| GET | `/api/projects/{p}/board` | `GetBoard` | 200 object |
| GET | `/api/projects/{p}/tasks` | `ListTasks` | 200 array |
| POST | `/api/projects/{p}/tasks` | `CreateTask` | 201 + `Location` + id |
| GET | `/api/projects/{p}/tasks/{t}` | `GetTask` | 200 object |
| PUT | `/api/projects/{p}/tasks/{t}` | `UpdateTask` | 200 object |
| PUT | `/api/projects/{p}/tasks/{t}/state` | `MoveTask` | 200 object |
| DELETE | `/api/projects/{p}/tasks/{t}` | `DeleteTask` | 204 |

Neither surface accepts a task id without the project id in the path. The page surface never mirrors
`PUT`/`DELETE`; that is what the API is for.

## Payloads

Create task:

```json
{ "title": "Write the API", "description": "Optional", "priority": "HIGH" }
```

Create response (`201` + `Location`):

```json
{ "id": "6f1c..." }
```

Omitted `priority` defaults to `MEDIUM`. Unknown enum names return `400`.

Move task:

```json
{ "state": "IN_PROGRESS" }
```

Task response:

```json
{
  "id": "6f1c...",
  "projectId": "2b9e...",
  "title": "Write the API",
  "description": "Optional",
  "state": "IN_PROGRESS",
  "priority": "HIGH",
  "position": 0,
  "updatedAt": "2026-12-01T10:15:30Z"
}
```

## Project deletion

```
DELETE /api/projects/{p}          (API)
POST   /projects/{p}/delete       (page form)
  → DeleteProjectUseCase
  → decorator opens one transaction
      → taskRepository.deleteByProjectId(p)
      → projectRepository.deleteById(p)
  ← 204 No Content   /   303 redirect to /projects
```

- FK is `ON DELETE RESTRICT`; the application owns the cascade.
- Missing project → `ProjectNotFoundException` → 404.
- No soft delete, no archive, no undo in the MVP.
- If the use case fails after deleting tasks, the transaction rolls back both.
- Client-side confirmation is advisory; the API exposes task counts on `GET /api/projects`.

## Priority representation

| Priority | JSON value |
| --- | --- |
| `LOW` | `"LOW"` |
| `MEDIUM` | `"MEDIUM"` |
| `HIGH` | `"HIGH"` |
| `URGENT` | `"URGENT"` |

Priority is returned on every API task, accepted on create/update, and shown as a badge in the UI. It is not an
ordering key.

## Common mistakes

- `taskRepository.findById(taskId)` in a use case — unscoped, leaks/updates cross-project tasks.
- Passing only `taskId` in routes — encourages global lookup.
- Computing `nextPosition` without `projectId` — mixes boards.
- Making `projectId` mutable or reassigning tasks between projects.
- Using `@ManyToOne` in the JPA entity for the MVP — adds lazy-loading risk without benefit.
- Deleting a project through DB cascade while claiming the app owns the policy.
- Sorting a column by priority "because it is there".
- Adding a `boards` table or `Board` entity for a one-board-per-project model.
- Using `/update`, `/delete`, `/move`, or `/create` under `/api` — use HTTP verbs on resources. The page
  surface is the exception: HTML forms can only POST, so it uses `POST .../delete` and `POST .../state`.
- Adding `PUT`/`DELETE` routes for pages — browsers cannot submit them without JavaScript.
- Sharing page form DTOs with the REST request DTOs — map separately in each adapter.
- Returning `200` on create or `200` with an empty body on delete — use `201`/`204` on the API.

## Checklist

- [ ] Every changed page route is a `GET` or `POST` and redirects after a successful mutation.
- [ ] Every changed API route is under `/api` and includes the project id for task resources.
- [ ] Every changed port method is project-scoped.
- [ ] Cross-project access test exists and expects 404 on both surfaces.
- [ ] Positions are computed per `(project, state)`.
- [ ] Priority is required, defaulted, persisted as a string, and shown or returned.
- [ ] Project deletion goes through the use case and one transaction.
- [ ] Project list uses one grouped count query.
- [ ] Create returns `201` + `Location` on the API; pages redirect.
- [ ] `PLAN.md`, ADRs, and both adapters agree with the implementation.
