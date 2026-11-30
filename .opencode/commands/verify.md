---
description: Run the project quality gates and report failures with file references
---

Run the following, in order, and report the result of each. Do not fix anything unless the user asks.

1. `./scripts/verify-architecture.sh`
2. `./gradlew check`
3. `./gradlew test --tests '*ArchitectureTest'` if that test exists
4. `./gradlew integrationTest` only if Docker is available (`docker info` succeeds); otherwise say it was
   skipped and why.

Then summarize:

- Pass/fail per gate, with the first actionable error for failures.
- Any domain/application package that imports framework code (file + line).
- Any test that was skipped implicitly rather than explicitly.

Focus on: $ARGUMENTS
