---
description: Draft the next Architecture Decision Record from the project template
---

Load the `adr` skill.

Decision to record: $ARGUMENTS

Steps:

1. Read `docs/architecture/` and find the highest existing ADR number.
2. Create `docs/architecture/ADR-<next>-<kebab-case-title>.md` from `docs/architecture/template.md`.
3. Fill Context, Decision, Consequences (including costs), Alternatives considered.
4. Set status to `proposed` unless the user says it is already accepted.
5. Add the record to the index table in `docs/architecture/README.md`.
6. Do not change application code in this command.
