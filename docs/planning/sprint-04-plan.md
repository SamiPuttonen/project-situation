# Project SITUATION — Sprint 4 Plan

## 1. Document Information

| Attribute | Value |
|---|---|
| Project | Project SITUATION |
| Sprint | Sprint 4 |
| Name | Operational State and Persistence Foundation |
| Planning date | 2026-12-15 |
| Status | Planned |
| Release baseline | v0.4.0 |
| Repository baseline | `950a9ef` |
| Target release | v0.5.0 |
| Development approach | Incremental, issue-driven development |
| Additional recurring service cost target | EUR 0/month |

## 2. Sprint Goal

Establish a reliable and persistent operational state
foundation for Project SITUATION by integrating PostgreSQL
and PostGIS with the existing event-driven telemetry
processing architecture, ensuring transactional consistency,
idempotency and correct event ordering.

The sprint shall establish a lightweight continuous
integration foundation before the main persistence
implementation activities.

## 3. Expected Functional Outcome

Validated mobile unit position telemetry shall establish
persistent operational state in the database.

The existing event messaging foundation shall be extended
with reliable transactional database processing.

The intended processing chain is:

    Mobile Unit Simulator
            |
            v
    NATS JetStream
            |
            v
    Telemetry Processing Service
            |
            v
    PostgreSQL / PostGIS

The implementation shall preserve the established
at-least-once delivery semantics.

The desktop operator client shall remain outside the
backend integration scope of this sprint.

## 4. Sprint Backlog

| ID | Work package | Backlog references | Size |
|---|---|---|---|
| S4-01 | Lightweight CI Foundation | TD-005 (partial) | S |
| S4-02 | Database Architecture and Ownership | ARCH-001 | S |
| S4-03 | PostgreSQL and PostGIS Infrastructure | FEAT-001 | M |
| S4-04 | Database Schema and Migrations | FEAT-002 (partial) | M |
| S4-05 | Persistent Mobile Unit State | FEAT-002 | M |
| S4-06 | Transactional Idempotency | ARCH-002, VER-006, VER-007 | M |
| S4-07 | Event Ordering and Stale Telemetry | ARCH-005 | M |
| S4-08 | Integration and Regression Verification | VER-006, VER-007 | M |

Work packages are listed in the intended implementation
order.

Sprint-specific identifiers do not replace the original
development backlog identifiers.

Size estimates are preliminary:

- S: Small, focused implementation.
- M: Medium implementation, divisible into smaller changes.
- L: Large implementation requiring decomposition.

No fixed duration or effort estimate is established.

## 5. Work Package Acceptance Criteria

### 5.1. S4-01 — Lightweight CI Foundation

- GitHub Actions provides automated Maven build and test
  verification.
- Relevant pull requests and pushes to main trigger
  verification.
- A failing test causes the corresponding CI check to fail.
- Build results are visible through GitHub Checks.
- Dependency caching and execution time limits are configured.
- Superseded runs are cancelled where appropriate.
- Workflow permissions follow least-privilege principles.
- No paid infrastructure is introduced.
- Remaining TD-005 requirements are retained in the backlog.

### 5.2. S4-02 — Database Architecture and Ownership

- Database ownership and access boundaries are documented.
- Service responsibilities are clearly defined.
- ADR-0006 is reviewed and updated where necessary.
- Transactional processing requirements are considered.
- Architecture decisions guide subsequent implementation.

### 5.3. S4-03 — PostgreSQL and PostGIS Infrastructure

- Local database infrastructure starts reproducibly.
- Database connectivity is verified.
- PostGIS availability is verified.
- Database data survives normal container recreation.
- Configuration and credential handling are documented.
- Credentials are not committed to version control.

### 5.4. S4-04 — Database Schema and Migrations

- Database schema changes are version-controlled.
- Migrations are reproducible against an empty database.
- Application or infrastructure restarts do not incorrectly
  reapply completed migrations.
- Schema design considers transactional idempotency,
  event ordering and geographic data requirements.
- Migration tooling and implementation rationale are documented.

### 5.5. S4-05 — Persistent Mobile Unit State

- Validated position telemetry establishes persistent
  mobile unit operational state.
- State is associated with the correct mobile unit identity.
- Invalid telemetry does not modify operational state.
- Database persistence is covered by automated tests.
- Persistent state survives service restarts.

### 5.6. S4-06 — Transactional Idempotency

- Duplicate event processing does not cause incorrect
  operational state changes.
- Concurrent duplicate processing is verified.
- Event processing and associated database state changes
  maintain transactional consistency.
- Successfully processed events are acknowledged only
  after the required database transaction has committed.
- Failure between database commit and message acknowledgement
  is verified.
- Redelivery after a committed transaction is safe.
- Implementation follows ADR-0007.

### 5.7. S4-07 — Event Ordering and Stale Telemetry

- Event ordering semantics are explicitly defined.
- Stale telemetry cannot overwrite newer operational state.
- Equal ordering values and ambiguous ordering cases have
  documented handling rules.
- Out-of-order and concurrent processing are verified
  through automated tests.

### 5.8. S4-08 — Integration and Regression Verification

- The integrated telemetry-to-database processing chain
  is verified.
- Transactional consistency and duplicate event protection
  are verified.
- Stale event protection is verified.
- Relevant failure and recovery scenarios are verified.
- Existing applicable regression tests pass.
- Verification evidence and known limitations are documented.
- Sprint acceptance is explicitly recorded.

## 6. Development Workflow

Each work package shall follow an incremental development
workflow:

1. Create a GitHub Issue with backlog references and
   acceptance criteria.
2. Create a focused development branch.
3. Implement and verify the change.
4. Commit and push the change.
5. Create a Pull Request.
6. Review the change and resolve blocking findings.
7. Merge the accepted change into main.
8. Verify the merged result and update the issue and
   relevant backlog information.

Work packages may be divided into smaller pull requests
when justified by implementation complexity or risk.

Human review and acceptance remain mandatory for
AI-assisted engineering decisions.

## 7. Definition of Done

A work package is Done when:

- Its acceptance criteria are satisfied.
- The implementation follows accepted architecture decisions.
- Necessary automated tests have been implemented.
- Applicable existing tests pass.
- Applicable CI checks pass.
- Security and licensing implications have been considered.
- Necessary documentation has been updated.
- The Pull Request has been reviewed and accepted.
- Blocking review findings have been resolved.
- The change has been merged into main and verified.
- The associated issue and relevant backlog information
  have been updated.

Verification depth shall be proportional to the scope,
impact and risk of the change.

The initial CI work package shall establish its own
verification evidence where an existing CI check is
not yet available.

Partial completion of a development backlog item shall
not be recorded as full completion.

## 8. Cost and Infrastructure Constraints

The target for additional recurring service costs is
EUR 0/month.

The initial CI implementation shall use standard
GitHub-hosted Linux runners, subject to verification
of applicable public repository usage and billing terms.

The following constraints apply:

- No paid runners or external CI services.
- No dedicated CI server.
- No unnecessary cloud infrastructure.
- Prefer local container-based development infrastructure.
- Use dependency caching and bounded execution times.
- Additional paid services require explicit maintainer approval.

The cost target excludes existing subscriptions,
local hardware and electricity consumption.

## 9. Out of Scope

The following development areas are not committed
to Sprint 4:

- Transactional outbox implementation (ARCH-003).
- API and telemetry service separation (ARCH-007).
- REST and WebSocket communication (ARCH-008).
- Additional status, battery and sensor telemetry
  (FEAT-003 through FEAT-005).
- Processed operational event publication (FEAT-006).
- Situation API Service (FEAT-007).
- Qt Operator Client backend integration (FEAT-008).
- Alerts, historical retrieval and additional operator
  functionality (FEAT-009 through FEAT-014).
- Full automated software composition analysis (TD-013).
- Automated container image vulnerability management (TD-017).
- Structurizr documentation hyperlink transformation (TD-019).

ARCH-012 is not a mandatory sprint deliverable.

New findings shall normally be recorded in the development
backlog rather than automatically expanding sprint scope.

Critical security findings may require separate remediation
or explicit reprioritization.

## 10. Risks and Open Decisions

| Area | Risk or open decision | Planned handling |
|---|---|---|
| CI | Usage and billing conditions | Verify before enabling workflows |
| Database | PostgreSQL and PostGIS versions | Evaluate compatibility and security |
| Migrations | Migration tooling selection | Decide during schema development |
| Transactions | Database commit and message acknowledgement | Verify failure and redelivery behavior |
| Event ordering | Ordering semantics and concurrency | Define before final implementation |
| Security | TD-016 assessment disposition | Verify previous assessment evidence |
| Scope | Unplanned development activities | Maintain controlled sprint scope |

Implementation-level technology decisions shall be made
within the relevant work packages.

Intermediate implementation states shall not be represented
as satisfying the final sprint reliability requirements.

## 11. Sprint Acceptance and Release

Sprint acceptance requires successful completion and
verification of the committed work packages.

The final acceptance shall demonstrate:

- Persistent mobile unit operational state.
- Transactional consistency.
- Duplicate event protection.
- Stale event protection.
- Restart and recovery behavior.
- Automated build and test verification.

The proposed release milestone is v0.5.0.

The release tag shall be created only after successful
sprint acceptance.

Project-wide versioning conventions remain subject to TD-009.

The effectiveness of the agreed Sprint 3 retrospective
improvements shall be evaluated during the Sprint 4
retrospective.

## 12. Engineering Principles

Maintain engineering quality while reducing unnecessary
process overhead through incremental delivery, automation
and risk-based verification.

Prefer simple, maintainable and cost-effective engineering
solutions. Introduce additional infrastructure only when
justified by actual project requirements.

## 13. Related Documentation

- [Sprint 3 Retrospective](sprint-03-retrospective.md)
- [Development Backlog](development-backlog.md)
- [Sprint 2 Completion Report](sprint-02-completion-report.md)
- [Software Architecture](../architecture/README.md)
- [Messaging Architecture](../architecture/messaging-architecture.md)
- [Architecture Decision Records](../adr/README.md)
- [Functional Requirements](../requirements/functional-requirements.md)
- [Non-functional Requirements](../requirements/non-functional-requirements.md)
