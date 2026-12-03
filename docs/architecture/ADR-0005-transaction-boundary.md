# ADR-0005: Transaction boundary via decorators

- **Status:** superseded by ADR-0012
- **Date:** 2026-11-30
- **Deciders:** project author

## Context

Write use cases load, mutate, and save a task. These steps must happen in one transaction. Putting
`@Transactional` on application services would import Spring into the core and make the service depend on a
proxy-based mechanism. Manually constructed services also bypass proxy advice, so annotation placement is
fragile.

## Decision

We will keep application services annotation-free and wrap each write use case in a decorator that owns a
Spring `TransactionTemplate`. Decorators live in `infrastructure/config` (or `infrastructure/transaction`) and
are created as beans in `UseCaseConfig`. Read use cases use a read-only `TransactionTemplate`.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| `@Transactional` on services | Framework leak; requires proxying; breaks when services are constructed manually |
| Transaction management in controllers | Transaction scope tied to HTTP; leaks policy into the inbound adapter |
| Adapter-level transactions | A use case may touch multiple port calls; the boundary belongs to the use case |
| `TransactionTemplate` inside each service | Still imports Spring into the application layer |

## Consequences

**Positive**

- Business services remain framework-free and unit-testable.
- Transaction scope is explicit and visible in the composition root.
- No proxy/self-invocation surprises; decorators can be composed.

**Negative / costs**

- One extra class and bean per write use case.
- The decorator must be the outermost bean; wrapping in the wrong order loses the transaction.
- Nested decorators need care to avoid duplicate transactions.

**Neutral / follow-up**

- Keep one transaction per `execute` call.
- Add an integration test proving rollback on failure once persistence exists.

## Compliance

- No `@Transactional` in `domain` or `application` (grep guard).
- `UseCaseConfig` is the only place that constructs services.
- Review checklist in `.opencode/skills/clean-architecture/SKILL.md`.

## Superseded

Superseded on 2026-12-02 by [ADR-0012](ADR-0012-layered-architecture.md). Transactions are now declared with
`@Transactional` on service methods; there are no `TransactionTemplate` decorators.
