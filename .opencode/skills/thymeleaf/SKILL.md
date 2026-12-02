---
name: Thymeleaf UI
description: All-projects page, per-project board, fragments, project and task forms, priority badges, validation errors, page routes, and rendering tests for the server-rendered UI.
---

# Thymeleaf UI

The UI is a server-rendered Thymeleaf surface in `controller` (`@Controller` classes). It shares the same
service layer with the JSON API.

## Pages and fragments

```
templates/
├── projects.html                  # all projects
├── board.html                     # one project board
├── fragments/
│   ├── header.html                # nav: All projects
│   ├── project-card.html          # name, description, count, updated, actions
│   ├── project-modal.html         # create/edit project
│   ├── task-card.html             # title, description, priority badge, actions
│   └── task-modal.html            # create/edit task
└── error/
    ├── 400.html
    └── 404.html
```

- `projects.html` iterates `ProjectSummaryResponse` items and shows an empty state when none exist.
- `board.html` renders four columns from `BoardResponse.columns`, a `Map` in enum order.
- `task-card.html` shows title, short description, priority badge, updated date, edit/move/delete controls.
- `task-modal.html` is shared by create and edit; opened by a model flag after validation failure.
- Do not sort in templates. Column order comes from the `Map` (enum order); card order comes from `position`.
- No business rules in templates. `th:text` only for user content; `th:utext` is forbidden.

## Page routes

HTML forms can send only `GET` and `POST`, so page mutations use POST-redirect-GET. The JSON API keeps the full
verb set under `/api`; do not try to mirror `PUT`/`DELETE` here.

| Method | Route | Service method | Result |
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

Every task action includes the project id. Never build a task-only URL.

## Projects page

Each card shows:

- name and description;
- total task count and `updatedAt` (`<time datetime=...>`);
- **Open board**, **Edit**, **Delete**.

Create/edit use a modal with `name` (required, max 120) and `description`. Delete uses a confirmation dialog
that states how many tasks will be deleted, then posts to `/projects/{p}/delete`.

## Board page

- Header: project name, "All projects" link, "New task" button.
- Four columns, each with a heading, task count, and cards.
- Empty columns show an explicit empty state.
- Move control: a `<select>` with the four states inside a small POST form to `.../state`. Same-state selection
  is harmless (the service no-ops).
- Priority badges: `LOW` secondary, `MEDIUM` info, `HIGH` warning, `URGENT` danger, each with visible text.

## Forms

Project form:

```html
<form th:action="@{/projects}" th:object="${createProjectForm}" method="post">
  <label for="project-name">Name</label>
  <input id="project-name" type="text" th:field="*{name}" maxlength="120"
         th:classappend="${#fields.hasErrors('name')} ? 'is-invalid'">
  <div class="invalid-feedback" th:if="${#fields.hasErrors('name')}"
       th:errors="{name}">Invalid name</div>
  <button type="submit">Create project</button>
</form>
```

Task form:

- `title` (required, max 150), `description`, `priority` select (default `MEDIUM`).
- Create action: `/projects/{p}/tasks`.
- Edit action: `/projects/{p}/tasks/{t}`.
- Move is a separate form to `/projects/{p}/tasks/{t}/state`; state is not part of update.
- Use `th:field` so values survive a failed submit.

Controller shape:

```java
@PostMapping("/projects/{projectId}/tasks")
String createTask(@PathVariable UUID projectId,
                  @Valid @ModelAttribute("createTaskForm") TaskForm form,
                  BindingResult binding,
                  Model model) {
    if (binding.hasErrors()) {
        return boardPage(projectId, model, form, true);   // same view, modal open
    }
    taskService.createTask(projectId, form);
    return "redirect:/projects/" + projectId + "/board";
}
```

Bind the form in the model before rendering, or `th:object` fails after a validation error.

## Model contract

- `projects` view: `List<ProjectSummaryResponse>`, plus a create form and the project being edited.
- `board` view: `BoardResponse`, plus create/edit task forms and the selected task.
- Modal flags: `openProjectModal`, `openTaskModal`.
- No JPA entities, no Spring types, no Thymeleaf types in page model attributes.

## Error handling

`PageExceptionHandler` is a `@ControllerAdvice` scoped to the page controllers:

```java
@ControllerAdvice(assignableTypes = {ProjectPageController.class, BoardPageController.class})
public final class PageExceptionHandler {

    @ExceptionHandler({ProjectNotFoundException.class, TaskNotFoundException.class})
    @ResponseStatus(HttpStatus.NOT_FOUND)
    String notFound() {
        return "error/404";
    }
}
```

- Field validation is handled by `BindingResult`, not by the advice.
- Malformed or unreadable request input renders `error/400`.
- Scope is mandatory: `spring.mvc.problemdetails.enabled` is on, so an unscoped `@RestControllerAdvice` would
  return JSON to a browser. Page and REST controllers share `controller`, so scope with `assignableTypes`,
  not `basePackages`.

## Static assets

- Vendor Bootstrap 5 under `src/main/resources/static/vendor/bootstrap/`; reference via `@{/vendor/...}`.
  No CDN.
- `static/css/app.css` for board layout and badges.
- `static/js/app.js` only for opening/closing modals and delete confirmation. Mutations stay as form POSTs.
- Drag-and-drop is out of scope.

## Accessibility and UX

- Every input has a `<label for>`; icon-only buttons have `aria-label`.
- Columns are labelled headings; cards are keyboard reachable.
- Task updated date uses `<time datetime=...>`.
- Empty states for no projects, empty columns, and no tasks.
- Narrow screens: horizontal scroll for columns rather than stacking them confusingly.
- Delete actions always use POST + confirmation, never a GET link.
- Priority is conveyed by text, not colour alone.

## Testing

Use `@WebMvcTest` with `@MockitoBean` for services. `@WebMvcTest` includes Thymeleaf auto-configuration, so
view names resolve without a running server.

- `GET /projects` → `200`, view `projects`, model has the project list.
- `POST /projects` → `3xx` with `redirectedUrl("/projects")`.
- Invalid `POST /projects` → `200`, view `projects`,
  `model().attributeHasFieldErrors("createProjectForm", "name")`.
- `GET /projects/{p}/board` → `200`, view `board`, four columns in model.
- `POST /projects/{p}/tasks` → `3xx` to the board.
- Unknown project → `404`, view `error/404`.
- Rendered page contains the project name and escapes `<script>` in user content.

Assert view names and model attributes, not pixel layout. Do not spin up a browser.

## Review checklist

- [ ] No business logic in templates; no sorting by priority.
- [ ] Every task URL includes the project id.
- [ ] POST for mutations; redirect after success.
- [ ] Validation errors re-render with field messages and preserved input.
- [ ] `th:text` only for user content.
- [ ] No CDN dependencies.
- [ ] Project delete confirmation mentions the task count.
- [ ] Priority badge mapping is consistent.
- [ ] Empty states exist.
- [ ] The page advice is scoped; no JSON reaches a browser.
