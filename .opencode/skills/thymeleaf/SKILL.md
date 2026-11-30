---
name: Thymeleaf UI
description: Board layout, template fragments, form binding, validation errors, routes, and Bootstrap conventions for the server-rendered Kanban UI.
---

# Thymeleaf UI

## Pages and fragments

```
templates/
├── board.html
├── fragments/
│   ├── header.html
│   ├── task-card.html
│   └── task-modal.html
└── error/
    ├── 404.html
    └── 400.html
```

- `board.html` owns the four columns and iterates the application `BoardView`.
- `task-card.html` renders one card: title, short description, updated date, edit, delete, move control.
- `task-modal.html` is shared by create and edit; it is opened by `board.js` or by a model flag on validation
  errors.
- Column order comes from `EnumMap<WorkflowState, List<TaskView>>`; never sort in the template.
- Do not put business rules in templates. Empty title, invalid transitions, etc. are rejected before the view.

## Routes

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/board` | Render the board |
| GET | `/tasks/{id}` | Task detail view |
| POST | `/tasks` | Create |
| POST | `/tasks/{id}/update` | Update |
| POST | `/tasks/{id}/move` | Move to another state |
| POST | `/tasks/{id}/delete` | Delete |

- POST-redirect-GET on success.
- On validation failure, return `board` with the model and open the modal for the offending form.
- Thymeleaf is a detail of the web adapter; use cases never return template names.

## Forms

```html
<form th:action="@{/tasks}" th:object="${createTaskForm}" method="post">
  <label for="title">Title</label>
  <input id="title" type="text" th:field="*{title}"
         th:classappend="${#fields.hasErrors('title')} ? 'is-invalid'">
  <div class="invalid-feedback" th:if="${#fields.hasErrors('title')}"
       th:errors="*{title}">Invalid title</div>
  <button type="submit">Create</button>
</form>
```

- Request DTOs are records/classes in `adapter/in/web/request` with Jakarta validation annotations.
  Validation in the DTO is for shape; domain invariants remain the source of truth.
- Use `th:field` so values survive a failed submit.
- Move control: a `<select>` inside a small POST form (no JavaScript requirement).
- Delete: POST form with `onsubmit="return confirm('Delete this task?')"`; never a GET link.
- Escape output with `th:text`; `th:utext` is forbidden for user content.

## Model contract

`BoardView` (application layer) contains `EnumMap<WorkflowState, List<TaskView>>` (or an ordered list of
columns) and no Thymeleaf/Spring types. `TaskView` is a record with primitives, UUID, `Instant`, and the enum.
The web mapper converts it to presentation objects only if display formatting is needed.

## Static assets

- Vendor Bootstrap 5 CSS/JS under `src/main/static/vendor/bootstrap/`; reference with `@{/vendor/...}`.
  No CDN, so the app works offline.
- Custom styles in `static/css/style.css`; board-specific behavior in `static/js/board.js`.
- Allowed JavaScript in the MVP: opening/closing modals, delete confirmation, preserving scroll/drag
  affordances. Mutations stay as normal form POSTs.
- Drag-and-drop is out of scope; when added, it posts to a reorder route backed by a use case.

## Accessibility and UX

- Every input has a `<label for>`; icon-only buttons have `aria-label`.
- Columns are labelled headings; cards are focusable and reachable by keyboard.
- Show the state name and updated date in a machine-readable format (`<time datetime=...>`).
- Empty columns show an explicit empty state, not a blank area.
- Responsive: horizontal scroll for columns on narrow screens rather than stacking into a confusing list.

## Review checklist

- [ ] No business logic in templates.
- [ ] POST for every mutation; redirect after success.
- [ ] Validation errors re-render with field messages and preserved input.
- [ ] `th:text` only for user content.
- [ ] No CDN dependencies.
- [ ] Column order deterministic from the model.
- [ ] Delete uses confirmation and a POST.
