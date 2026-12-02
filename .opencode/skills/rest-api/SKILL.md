---
name: REST API Conventions
description: Resource-oriented routes, HTTP verbs, status codes, JSON DTOs, validation, RFC 9457 ProblemDetail errors, and MockMvc assertions for this project's JSON API.
---

# REST API Conventions

The app has two delivery surfaces. This skill covers only the `/api` JSON surface in `controller`
(`@RestController` classes). Thymeleaf pages live in `controller` (`@Controller` classes) and follow the
`thymeleaf` skill.

Consequence: a `3xx` or an HTML body under `/api` is a bug; on a page route it is normal.

## Base path and resources

- Base path: `/api`.
- Resources are plural nouns: `projects`, `tasks`, `board`, `state`.
- Never put verbs in a path (`/create`, `/update`, `/delete`, `/move`).
- Task resources are nested under their project: `/api/projects/{projectId}/tasks/{taskId}`.
- A task id without a project id is never a valid route.

| Method | Path | Service method | Success |
| --- | --- | --- | --- |
| GET | `/api/projects` | `listProjects` | 200 |
| POST | `/api/projects` | `createProject` | 201 + `Location` + id |
| GET | `/api/projects/{p}` | `getProject` | 200 |
| PUT | `/api/projects/{p}` | `updateProject` | 200 |
| DELETE | `/api/projects/{p}` | `deleteProject` | 204 |
| GET | `/api/projects/{p}/board` | `getBoard` | 200 |
| GET | `/api/projects/{p}/tasks` | `listTasks` | 200 |
| POST | `/api/projects/{p}/tasks` | `createTask` | 201 + `Location` + id |
| GET | `/api/projects/{p}/tasks/{t}` | `getTask` | 200 |
| PUT | `/api/projects/{p}/tasks/{t}` | `updateTask` | 200 |
| PUT | `/api/projects/{p}/tasks/{t}/state` | `moveTask` | 200 |
| DELETE | `/api/projects/{p}/tasks/{t}` | `deleteTask` | 204 |

`PUT .../state` replaces the state sub-resource; it is idempotent and no-ops when the state is unchanged.

## Status codes

| Code | When |
| --- | --- |
| 200 | Successful read or update with a body |
| 201 | Resource created; include `Location` |
| 204 | Successful delete or other no-body success |
| 400 | Validation failure, malformed JSON, unknown enum, bad UUID |
| 404 | Missing project/task or cross-project task access |
| 405 | Method not allowed on an existing path |
| 415 | Missing or wrong `Content-Type` |
| 500 | Unexpected failure; never expose internals |

Do not return `200` for create or delete. Do not return a `3xx` redirect.

## Content types

- Requests and responses: `application/json`.
- Errors: `application/problem+json` (RFC 9457 `ProblemDetail`).
- `POST`/`PUT` requests must send `Content-Type: application/json`; otherwise `415`.
- `Accept` defaults to JSON; the API has no XML or HTML representation. HTML is served by the page surface at
  different paths.

## Request DTOs (`dto`)

```java
public record CreateProjectRequest(@NotBlank @Size(max = 120) String name, String description) {}
public record UpdateProjectRequest(@NotBlank @Size(max = 120) String name, String description) {}
public record CreateTaskRequest(@NotBlank @Size(max = 150) String title, String description,
                                Priority priority) {}                    // null -> MEDIUM
public record UpdateTaskRequest(@NotBlank @Size(max = 150) String title, String description,
                                @NotNull Priority priority) {}
public record MoveTaskRequest(@NotNull WorkflowState state) {}
```

## Response DTOs (`dto`)

```java
public record CreatedResponse(UUID id) {}
public record ProjectSummaryResponse(UUID id, String name, String description,
                                     long taskCount, Instant updatedAt) {}
public record ProjectResponse(UUID id, String name, String description,
                              Instant createdAt, Instant updatedAt) {}
public record TaskResponse(UUID id, UUID projectId, String title, String description,
                           WorkflowState state, Priority priority, int position, Instant updatedAt) {}
public record BoardResponse(UUID projectId, String projectName,
                            Map<WorkflowState, List<TaskResponse>> columns) {}
```

Services map entities to these DTOs; controllers never import JPA entities, and services never import Jackson.

## Error format (RFC 9457)

`RestExceptionHandler`, a `@RestControllerAdvice(assignableTypes = {ProjectController.class,
TaskController.class, BoardController.class})`, returns `ProblemDetail`:

```json
{
  "type": "https://kanban.example/errors/not-found",
  "title": "Not Found",
  "status": 404,
  "detail": "Task 6f1c... was not found in project 2b9e...",
  "instance": "/api/projects/2b9e.../tasks/6f1c..."
}
```

Validation errors add an `errors` array of `{ "field": "...", "message": "..." }` and use
`type: https://kanban.example/errors/validation`. Exception messages never include stack traces or SQL.

## MockMvc assertions

- Assert `status().isOk()`, `isCreated()`, `isNoContent()`, `isBadRequest()`, `isNotFound()`.
- Assert `content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)` for success.
- Assert `content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)` for errors.
- Assert `header().exists("Location")` on `201` creates.
- Assert `jsonPath("$.id")`, `jsonPath("$.state")`, `jsonPath("$.priority")` on response bodies.
- Assert no `3xx` and no HTML on `/api`.
- Cross-project task access → `404`, same as a missing task.
- Unsupported media type → `415`.
- Validation failure → `400 application/problem+json` with `errors` array.

## Common mistakes

- Using `/update`, `/delete`, `/move`, or `/create` under `/api` — use HTTP verbs on resources.
- Returning `200` on create or `200` with an empty body on delete — use `201`/`204`.
- Returning entities instead of DTOs — services return DTOs; controllers never see entities.
- Forgetting `Content-Type: application/json` on `POST`/`PUT` → `415`.
- Unscoped `@RestControllerAdvice` — browser gets JSON instead of HTML error pages.
- Scoping the REST advice with `basePackages` while page controllers share `controller` — use
  `assignableTypes` instead.
- Task routes without the project id in the path — breaks project scoping.
