---
description: Implement one roadmap phase (domain, application, persistence, web, frontend, quality) and run its gates
---

Load the `plan` skill first, then the skills for the phase you are about to implement.

Target phase: $ARGUMENTS

If no phase is given, read the status table in the plan skill, state the next incomplete phase, and ask for
confirmation before changing files.

Rules:

1. Implement **only** the target phase. Do not start the next phase in the same change set.
2. Follow the phase checklist and gate from the plan skill, and the detailed checklist in the layer skill.
3. Write tests together with the code, at the level the testing skill prescribes.
4. Run `./gradlew check` and `./scripts/verify-architecture.sh`.
5. Report: what changed, which gate commands passed or failed, and any deviation that needs an ADR.
6. Update the plan skill status table only after the gate passes.
7. If the phase cannot be completed, stop and report the blocker instead of broadening scope.
