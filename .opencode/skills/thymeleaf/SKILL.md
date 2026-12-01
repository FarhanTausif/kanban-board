---
name: Thymeleaf UI
description: All-projects page, per-project board, fragments, project and task forms, priority badges, validation errors, and route conventions for the server-rendered UI.
---

# Thymeleaf UI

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
    ├── 404.html
    └── 400.html
```

- `projects.html` iterates `ProjectSummary` items and shows an empty state when none exist.
- `board.html` renders four columns from `BoardView.columns`, an `EnumMap` in enum order.
- `task-card.html` shows title, short description, priority badge, updated date, edit/move/delete controls.
- `task-modal.html` is shared by create and edit; opened by `board.js` or by a model flag after validation
  failure.
- Do not sort in templates. Column order comes from the `EnumMap`; card order comes from `position`.
- No business rules in templates.

## Routes

| Method | Route | Purpose |
| --- | --- | --- |
| GET | `/` | Redirect to `/projects` |
| GET | `/projects` | All projects |
| POST | `/projects` | Create project |
| POST | `/projects/{p}/update` | Update project |
| POST | `/projects/{p}/delete` | Delete project + tasks |
| GET | `/projects/{p}/board` | Project board |
| GET | `/projects/{p}/tasks/{t}` | Task detail |
| POST | `/projects/{p}/tasks` | Create task |
| POST | `/projects/{p}/tasks/{t}/update` | Update title/description/priority |
| POST | `/projects/{p}/tasks/{t}/move` | Move state |
| POST | `/projects/{p}/tasks/{t}/delete` | Delete task |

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
- Move control: a `<select>` with the four states inside a small POST form. Same-state selection is harmless
  (the service no-ops).
- Priority badges: `LOW` secondary, `MEDIUM` info, `HIGH` warning, `URGENT` danger.

## Forms

Project form:

```html
<form th:action="@{/projects}" th:object="${createProjectForm}" method="post">
  <label for="project-name">Name</label>
  <input id="project-name" type="text" th:field="*{name}" maxlength="120"
         th:classappend="${#fields.hasErrors('name')} ? 'is-invalid'">
  <div class="invalid-feedback" th:if="${#fields.hasErrors('name')}"
       th:errors="*{name}">Invalid name</div>
  <button type="submit">Create project</button>
</form>
```

Task form:

- `title` (required, max 150), `description`, `priority` select.
- Create form action: `/projects/{p}/tasks`.
- Edit form action: `/projects/{p}/tasks/{t}/update`.
- Move is a separate form; state is not part of update.
- Use `th:field` so values survive a failed submit.
- Escape user content with `th:text`; `th:utext` is forbidden.

## Model contract

- `List<ProjectSummary>` for the projects page.
- `BoardView` for the board: `projectId`, `projectName`, `EnumMap<WorkflowState, List<TaskView>>`.
- `TaskView` contains `id`, `title`, `description`, `state`, `priority`, `position`, `updatedAt`.
- No JPA entities, no Spring types, no Thymeleaf types in the application views.

## Static assets

- Vendor Bootstrap 5 under `src/main/static/vendor/bootstrap/`; reference via `@{/vendor/...}`. No CDN.
- `static/css/style.css` for board layout and badges.
- `static/js/board.js` only for opening/closing modals and delete confirmation. Mutations stay as form POSTs.
- Drag-and-drop is out of scope.

## Accessibility and UX

- Every input has a `<label for>`; icon-only buttons have `aria-label`.
- Columns are labelled headings; cards are keyboard reachable.
- Task updated date uses `<time datetime=...>`.
- Empty states for no projects, empty columns, and no tasks.
- Narrow screens: horizontal scroll for columns rather than stacking them confusingly.
- Delete actions always use POST + confirmation, never a GET link.
- Priority is conveyed by text, not colour alone.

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
