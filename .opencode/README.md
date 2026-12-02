# Project harness

OpenCode reads these automatically; no restart is needed after edits.

```
.opencode/
├── skills/<id>/SKILL.md   # loaded on demand by the agent
├── commands/<id>.md       # /id slash commands
└── agents/<id>.md         # named subagents (read-only here)
```

## Skills

| ID | Use when |
| --- | --- |
| `layered-architecture` | Adding a class, reviewing boundaries, writing dependency rules |
| `project-board` | Changing projects, boards, task scoping, priority, or project deletion |
| `spring-boot` | Wiring beans, transactions, configuration, error handling |
| `persistence` | JPA entities, Spring Data repositories, JPQL, Flyway migrations |
| `thymeleaf` | Board templates, fragments, forms, page routes, rendering tests |
| `rest-api` | REST routes, DTOs, status codes, ProblemDetail errors |
| `testing` | Choosing a test level, Testcontainers tags, local test DB |
| `adr` | Recording an architectural decision |

Load one explicitly with `@project-board` or ask the agent for it. `description` frontmatter controls discovery;
keep IDs lowercase kebab-case and aligned with directory names.

## Commands

- `/phase <n>` — implement exactly one roadmap phase and run its gates.
- `/verify` — run `./gradlew check` and the architecture guard, then report.
- `/adr <title>` — draft the next ADR, no code changes.

## Subagents

- `architect` — design, boundary analysis, ADR drafts; cannot edit or run shell.
- `reviewer` — architecture/correctness review; cannot edit or run shell.

Ask for them explicitly, e.g. "Use the reviewer subagent on the current diff."

## Rules of the road

- `PLAN.md` at the repository root is the roadmap, status, and decision log; it is loaded as an instruction.
- `AGENTS.md` is the short, binding rulebook; docs hold the detail.
- `docs/architecture/README.md` is the layer map; `docs/architecture/ERD.md` is the schema diagram.
- Skills are instructions, not plans to reinvent. Follow their checklists.
- Update `PLAN.md` status only after a phase gate passes.
