---
name: REST API Conventions
description: Resource-oriented routes, HTTP verbs, status codes, JSON DTOs, validation, RFC 9457 ProblemDetail errors, and MockMvc assertions for this project's JSON API.
---

# REST API Conventions

The app has two delivery surfaces. This skill covers only the `/api` JSON surface in `adapter/in/rest`.
Thymeleaf pages live in `adapter/in/web` and follow the `thymeleaf` skill.

Consequence: a `3xx` or an HTML body under `/api` is a bug; on a page route it is normal.

## Base path and resources

- Base path: `/api`.
- Resources are plural nouns: `projects`, `tasks`, `board`, `state`.
- Never put verbs in a path (`/create`, `/update`, `/delete`, `/move`).
- Task resources are nested under their project: `/api/projects/{projectId}/tasks/{taskId}`.
- A task id without a project id is never a valid route.

| Method | Path | Use case | Success |
| --- | --- | --- | --- |
| GET | `/api/projects` | `ListProjects` | 200 |
| POST | `/api/projects` | `CreateProject` | 201 + `Location` + id |
| GET | `/api/projects/{p}` | `GetProject` | 200 |
| PUT | `/api/projects/{p}` | `UpdateProject` | 200 |
| DELETE | `/api/projects/{p}` | `DeleteProject` | 204 |
| GET | `/api/projects/{p}/board` | `GetBoard` | 200 |
| GET | `/api/projects/{p}/tasks` | `ListTasks` | 200 |
| POST | `/api/projects/{p}/tasks` | `CreateTask` | 201 + `Location` + id |
| GET | `/api/projects/{p}/tasks/{t}` | `GetTask` | 200 |
| PUT | `/api/projects/{p}/tasks/{t}` | `UpdateTask` | 200 |
| PUT | `/api/projects/{p}/tasks/{t}/state` | `MoveTask` | 200 |
| DELETE | `/api/projects/{p}/tasks/{t}` | `DeleteTask` | 204 |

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

## DTOs and validation

- Request DTOs live in `adapter/in/rest/request`; response DTOs in `adapter/in/rest/response`.
- DTOs are records. No JPA entities, no domain objects in the API contract.
- Create returns `CreatedResponse(UUID id)` with `201` and `Location`; clients can `GET` the location.
- Validation uses Jakarta Bean Validation (`@NotBlank`, `@Size`, `@NotNull`) and `@Valid`.
- `priority` is optional on create and defaults to `MEDIUM`; it is required on update.
- `state` is required on the move request.
- Unknown enum strings are rejected by Jackson with `400`.
- The adapter maps DTOs to commands and views to responses; the core never imports Jackson.

```java
public record CreateTaskRequest(@NotBlank @Size(max = 150) String title,
                                String description,
                                Priority priority) {}

public record MoveTaskRequest(@NotNull WorkflowState state) {}
```

## JSON conventions

- Enums are names: `BACKLOG`, `IN_PROGRESS`, `REVIEW`, `DONE`, `LOW`, `MEDIUM`, `HIGH`, `URGENT`.
- Timestamps are ISO-8601 UTC `Instant` values, e.g. `2026-12-01T10:15:30Z`.
- IDs are UUID strings.
- Do not expose enum ordinals or database column names.
- Nulls are omitted only when the contract says so; otherwise keep fields stable.

## Errors

One `@RestControllerAdvice` (`RestExceptionHandler`) returns `ProblemDetail`:

```json
{
  "type": "https://kanban.example/errors/not-found",
  "title": "Not Found",
  "status": 404,
  "detail": "Task 6f1c... was not found in project 2b9e...",
  "instance": "/api/projects/2b9e.../tasks/6f1c..."
}
```

- Validation adds `errors: [{ "field": "name", "message": "must not be blank" }]`.
- `type` values: `/errors/not-found`, `/errors/validation`, `/errors/bad-request`.
- `detail` is safe for clients: no stack traces, SQL, class names, or internal ids beyond the path ids.
- Map `HttpMessageNotReadableException` and `MethodArgumentTypeMismatchException` to `400`.
- Map `ProjectNotFoundException` and `TaskNotFoundException` to `404`.

## Idempotency and concurrency

- `GET`, `PUT`, and `DELETE` are idempotent; `POST` is not.
- `PUT .../state` to the current state is a no-op (`200`, unchanged `updatedAt`).
- Last-write-wins in the MVP; optimistic locking is deferred.

## Deferred (do not build now)

API versioning (`/v1`), pagination, filtering, sorting, CORS, authentication, rate limiting, ETags,
`If-Match`, and HATEOAS. Document them as future work instead of half-implementing them.

## Testing

- `@WebMvcTest` + `@MockitoBean` inbound ports + MockMvc.
- Assert `status()`, `header().string("Location", ...)`, `content().contentTypeCompatibleWith(...)`, and
  `jsonPath(...)`.
- Assert error responses use `application/problem+json` and contain `status`, `title`, `detail`.
- Assert cross-project task access is `404`, never `403`.
- Assert no `3xx` and no HTML on `/api`.

```java
mvc.perform(post("/api/projects")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"Demo\"}"))
   .andExpect(status().isCreated())
   .andExpect(header().exists("Location"))
   .andExpect(jsonPath("$.id").isNotEmpty());
```

## Review checklist

- [ ] Paths are plural nouns under `/api`; no verbs.
- [ ] Task routes include the project id.
- [ ] Correct verb: `GET`, `POST`, `PUT`, `DELETE`.
- [ ] Create returns `201` + `Location`; delete returns `204`.
- [ ] Updates return `200` with the updated DTO.
- [ ] Validation returns `400`; missing/cross-project returns `404`; bad media type returns `415`.
- [ ] Errors are `ProblemDetail` with `application/problem+json`.
- [ ] No HTML, templates, redirects, cookies, or CSRF under `/api`.
- [ ] DTO mapping stays in `adapter/in/rest`; the core has no Jackson imports.
