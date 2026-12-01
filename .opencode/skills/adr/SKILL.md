---
name: Architecture Decision Records
description: When and how to write ADRs for this project, numbering, status, template usage, and how to supersede decisions.
---

# Architecture Decision Records

## When to write one

Write an ADR when a decision is:

- architectural (boundaries, dependency direction, transaction model, persistence strategy, delivery style),
- hard to reverse (schema shape, enum vs table, project/board ownership),
- a deviation from `PLAN.md` or `kanban-plan.pdf`, or
- something a future reader will ask "why is it like this?" about.

Do **not** write one for naming, formatting, or a single class's internals.

## Location and format

- Directory: `docs/architecture/`
- Filename: `ADR-000N-kebab-case-title.md`, zero-padded, monotonically increasing.
- Template: `docs/architecture/template.md`.
- Nygard structure: Context → Decision → Consequences. Add `Alternatives considered` when the rejection is not
  obvious.
- Status: `proposed`, `accepted`, `superseded by ADR-000N`, or `deprecated`.

## Rules

- One decision per ADR.
- ADRs are append-only. Never rewrite an accepted ADR to change its meaning; supersede it.
- The consequences section must include the bad parts (cost, limitations, deferred work).
- Link new ADRs from `docs/architecture/README.md`.
- If implementation contradicts an ADR, stop: either change the code or supersede the ADR.

## Existing records

| ADR | Decision |
| --- | --- |
| 0001 | Clean Architecture with inward dependencies |
| 0002 | Single Gradle module |
| 0003 | Enum-based workflow states |
| 0004 | Separate JPA entity and domain model |
| 0005 | Transaction boundary via `TransactionTemplate` decorators |
| 0006 | Local PostgreSQL test profile + tagged Testcontainers |
| 0007 | Project owns an implicit board; tasks are project-scoped |
| 0008 | Priority enum persisted as a string |
| 0009 | Explicit application-level project deletion |
| 0010 | JSON REST API replaces the server-rendered UI (superseded by 0011) |
| 0011 | Thymeleaf UI plus JSON REST API over one core |

## Checklist

- [ ] Number is next in sequence.
- [ ] Context explains the forces, not the solution.
- [ ] Decision is one or two sentences, active voice.
- [ ] Consequences list both benefits and costs.
- [ ] Status is set.
- [ ] README index updated.
- [ ] `PLAN.md` reflects the decision.
