---
name: Project and Board Rules
description: Cross-layer playbook for projects, per-project boards, task scoping, priority, REST routes, payloads, and project deletion. Use for any change that adds or alters project/board behavior.
---

# Project and Board Rules

Use this skill together with `layered-architecture` for boundaries, `persistence` for SQL, `thymeleaf` for pages,
`rest-api` for HTTP conventions, and `testing` for coverage. The authoritative plan is `PLAN.md`.

## Terminology

| Term | Meaning |
| --- | --- |
| Project | Entity with `id`, `name`, optional `description`, timestamps. |
| Board | A projection of one project's tasks into the four fixed states. No table, no entity. |
| Task | Belongs to exactly one project; has state, priority, and position. |
| Project collection | `GET /projects` (HTML) and `GET /api/projects` (JSON); every project with task count and last update. |
| Project board resource | `GET /projects/{projectId}/board` (HTML) and `GET /api/projects/{projectId}/board` (JSON). |

One project has exactly one board. Multiple boards per project are out of scope.

## Scoping rules

1. Every task operation takes a `projectId`.
2. Task lookup uses `findByProjectIdAndId(projectId, taskId)`; there is no service-level unscoped lookup.
3. A task in another project returns `TaskNotFoundException` → 404.
4. `createTask` verifies `ProjectRepository.existsById(projectId)` first; otherwise
   `ProjectNotFoundException` → 404.
5. Board responses load only `taskRepository.findAllForProject(projectId)`.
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

`updateTask` changes title, description, and priority. State and position change only through `moveTask`.
Priority does not affect ordering or filtering in the MVP.

## Routes

Two surfaces, one service layer. Page routes return HTML; API routes return JSON under `/api`. Services
accept request DTOs and return response DTOs; controllers never import or return JPA entities.

### Pages (`@Controller` in `controller`)

HTML forms can send only `GET` and `POST`, so mutations are POST-redirect-GET.

| Method | Path | Service method | Result |
| --- | --- | --- | --- |
| GET | `/` | — | redirect to `/projects` |
| GET | `/projects` | `listProjects` | `projects` view |
| POST | `/projects` | `createProject` | redirect to `/projects` |
| POST | `/projects/{p}` | `updateProject` | redirect to `/projects` |
| POST | `/projects/{p}/delete` | `deleteProject` | redirect to `/projects` |
| GET | `/projects/{p}/board` | `getBoard` | `board` view |
| POST | `/projects/{p}/tasks` | `createTask` | redirect to the board |
| POST | `/projects/{p}/tasks/{t}` | `updateTask` | redirect to the board |
| POST | `/projects/{p}/tasks/{t}/state` | `moveTask` | redirect to the board |
| POST | `/projects/{p}/tasks/{t}/delete` | `deleteTask` | redirect to the board |

### API (`@RestController` in `controller`)

| Method | Path | Service method | Success |
| --- | --- | --- | --- |
| GET | `/api/projects` | `listProjects` | 200 array |
| POST | `/api/projects` | `createProject` | 201 + `Location` + id |
| GET | `/api/projects/{p}` | `getProject` | 200 object |
| PUT | `/api/projects/{p}` | `updateProject` | 200 object |
| DELETE | `/api/projects/{p}` | `deleteProject` | 204 |
| GET | `/api/projects/{p}/board` | `getBoard` | 200 object |
| GET | `/api/projects/{p}/tasks` | `listTasks` | 200 array |
| POST | `/api/projects/{p}/tasks` | `createTask` | 201 + `Location` + id |
| GET | `/api/projects/{p}/tasks/{t}` | `getTask` | 200 object |
| PUT | `/api/projects/{p}/tasks/{t}` | `updateTask` | 200 object |
| PUT | `/api/projects/{p}/tasks/{t}/state` | `moveTask` | 200 object |
| DELETE | `/api/projects/{p}/tasks/{t}` | `deleteTask` | 204 |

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
  → ProjectService.deleteProject(p)
  → @Transactional method
      → taskRepository.deleteByProjectId(p)
      → projectRepository.deleteById(p)
  ← 204 No Content   /   303 redirect to /projects
```

- FK is `ON DELETE RESTRICT`; the service owns the cascade.
- Missing project → `ProjectNotFoundException` → 404.
- No soft delete, no archive, no undo in the MVP.
- If the service method fails after deleting tasks, the transaction rolls back both.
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

- `taskRepository.findById(taskId)` in a service — unscoped, leaks/updates cross-project tasks.
- Passing only `taskId` in routes — encourages global lookup.
- Computing `nextPosition` without `projectId` — mixes boards.
- Making `projectId` mutable or reassigning tasks between projects.
- Using `@ManyToOne` in the JPA entity for the MVP — adds lazy-loading risk without benefit.
- Deleting a project through DB cascade while claiming the service owns the policy.
- Sorting a column by priority "because it is there".
- Adding a `boards` table or `Board` entity for a one-board-per-project model.
- Using `/update`, `/delete`, `/move`, or `/create` under `/api` — use HTTP verbs on resources. The page
  surface is the exception: HTML forms can only POST, so it uses `POST .../delete` and `POST .../state`.
- Adding `PUT`/`DELETE` routes for pages — browsers cannot submit them without JavaScript.
- Sharing page form DTOs with the REST request DTOs — map separately in each controller method.
- Letting an entity reach a controller or a template — services return DTOs.
- Returning `200` on create or `200` with an empty body on delete — use `201`/`204` on the API.

## Checklist

- [ ] Every changed page route is a `GET` or `POST` and redirects after a successful mutation.
- [ ] Every changed API route is under `/api` and includes the project id for task resources.
- [ ] Every changed service method is project-scoped.
- [ ] Cross-project access test exists and expects 404 on both surfaces.
- [ ] Positions are computed per `(project, state)`.
- [ ] Priority is required, defaulted, persisted as a string, and shown or returned.
- [ ] Project deletion goes through the service and one `@Transactional` method.
- [ ] Project list uses one grouped count query.
- [ ] Create returns `201` + `Location` on the API; pages redirect.
- [ ] `PLAN.md`, ADRs, and controllers agree with the implementation.
