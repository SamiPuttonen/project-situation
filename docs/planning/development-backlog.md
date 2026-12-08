# Project SITUATION — Development Backlog

## 1. Document Information

| Attribute | Value |
|---|---|
| Project | Project SITUATION |
| Version | 0.1.0 |
| Created | 2026-12-08 |
| Status | Active |
| Baseline | Sprint 2 — Event Messaging Foundation |
| Total backlog items | 48 |

## 2. Purpose

This document maintains the technical debt, architectural development, functional development and future verification backlog of Project SITUATION.

The initial backlog was established during the Sprint 2 final acceptance review.

Backlog items represent identified development needs and known implementation limitations. They do not automatically constitute defects or release blockers.

## 3. Backlog Management

Backlog identifiers shall remain stable throughout the project lifecycle.

Priority definitions:

- **High:** Important architectural prerequisite, reliability improvement or significant development enabler.
- **Medium:** Valuable improvement that should be scheduled according to dependencies and development capacity.
- **Low:** Improvement with limited immediate impact.
- **Deferred:** Development intentionally postponed until justified by project requirements.

All initial backlog items are considered open. Priorities shall be reviewed during sprint planning.

Individual backlog items may subsequently be transferred to GitHub Issues while retaining their original identifiers.

## 4. Technical Debt

| ID | Description | Priority |
|---|---|---|
| TD-001 | Unify Maven integration test activation | Medium |
| TD-002 | Externalize integration test broker URLs | Medium |
| TD-003 | Automate isolated test infrastructure provisioning | Medium |
| TD-004 | Improve expected failure logging in automated tests | Low |
| TD-005 | Introduce automated CI builds and quality gates | High |
| TD-006 | Introduce Protobuf schema compatibility checks | Medium |
| TD-007 | Improve consumer lifecycle handling in exceptional shutdown scenarios | Medium |
| TD-008 | Define stream capacity and retention based on measured workloads | High |
| TD-009 | Define component and project release versioning conventions | Medium |
| TD-010 | Resolve Qt map tile provider watermark issue | Low |

Expected failure logging improvements shall preserve meaningful production diagnostics and unexpected test failure information.

Stream capacity and retention shall be evaluated against measured event sizes, throughput and supported replay requirements.

## 5. Architecture Development

| ID | Description | Priority |
|---|---|---|
| ARCH-001 | Database ownership and access boundaries — ADR-0006 | High |
| ARCH-002 | Transactional idempotency | High |
| ARCH-003 | Transactional outbox evaluation | High |
| ARCH-004 | Permanent failure and quarantine strategy | High |
| ARCH-005 | Event ordering and stale telemetry handling | High |
| ARCH-006 | Producer retry and recovery strategy | Medium |
| ARCH-007 | API and telemetry service separation — ADR-0005 | High |
| ARCH-008 | REST and WebSocket communication — ADR-0009 | High |
| ARCH-009 | Authentication, authorization and TLS | High |
| ARCH-010 | High availability and disaster recovery | Deferred |
| ARCH-011 | C3 component architecture documentation | Medium |
| ARCH-012 | Complete Qt and C4 architecture decisions — ADR-0004 and ADR-0010 | Medium |
| ARCH-013 | Offline-capable map architecture — ADR-0011 | Medium |

Persistent idempotency shall follow the transactional processing principles defined in ADR-0007.

Production deployment and security requirements shall be addressed before exposing the system beyond controlled development environments.

## 6. Functional Development

| ID | Description |
|---|---|
| FEAT-001 | PostgreSQL and PostGIS infrastructure |
| FEAT-002 | Persistent mobile unit operational state |
| FEAT-003 | Mobile unit status and battery telemetry |
| FEAT-004 | Sensor Simulator |
| FEAT-005 | Sensor telemetry processing |
| FEAT-006 | Processed operational event publication |
| FEAT-007 | Situation API Service |
| FEAT-008 | Qt Operator Client backend integration |
| FEAT-009 | Threshold-based alert processing |
| FEAT-010 | Connectivity loss detection |
| FEAT-011 | Historical event retrieval |
| FEAT-012 | Alert acknowledgement |
| FEAT-013 | Operational filtering and sensor visualization |

Functional development priorities shall be determined during sprint planning based on architectural dependencies and MVP requirements.

## 7. Future Verification

| ID | Description | Requirement reference |
|---|---|---|
| VER-001 | Sustained throughput — 1,000 events/s | NFR-001 |
| VER-002 | Backend processing latency — p95 ≤ 100 ms | NFR-002 |
| VER-003 | End-to-end latency — p95 ≤ 500 ms | NFR-003 |
| VER-004 | Recovery under reference workload | NFR-006 |
| VER-005 | Broker interruption during in-flight processing | NFR-005, NFR-006 |
| VER-006 | Concurrent duplicate event processing | NFR-005, NFR-007 |
| VER-007 | Failure between database commit and message acknowledgement | NFR-005, NFR-007 |
| VER-008 | Cross-language Protobuf compatibility | NFR-010 |
| VER-009 | Cross-version event contract compatibility | NFR-010 |
| VER-010 | Complete integrated system end-to-end testing | NFR-012 |
| VER-011 | Security verification | NFR-008 |
| VER-012 | Resource efficiency and platform portability | NFR-014, NFR-016 |

Quantitative acceptance criteria shall remain aligned with the non-functional requirements baseline.

Verification activities shall document their environment, workload, acceptance criteria, observed results and limitations.

## 8. Backlog Summary

| Category | Items |
|---|---:|
| Technical debt | 10 |
| Architecture development | 13 |
| Functional development | 13 |
| Future verification | 12 |
| **Total** | **48** |

The initial backlog does not contain identified blockers for Sprint 2 acceptance within its documented messaging foundation scope.

## 9. Preliminary Development Roadmap

### Sprint 2 — Event Messaging Foundation

- Persistent asynchronous event messaging.
- Shared Protobuf event contracts.
- Mobile unit position telemetry simulation.
- Initial telemetry processing.
- Delivery reliability and recovery verification.

### Proposed Sprint 3 — Operational State and Persistence Foundation

Candidate development areas:

- PostgreSQL and PostGIS infrastructure.
- Database ownership and access boundaries.
- Database schema and migration management.
- Persistent mobile unit operational state.
- Transactional idempotency.
- Event ordering and stale telemetry handling.
- Database-backed integration testing.

The final Sprint 3 scope and acceptance criteria shall be established during sprint planning.

### Future Development — Operational API

- Situation API Service.
- Operational state queries.
- REST interfaces.
- Real-time WebSocket updates.
- Reliable publication of processed operational events.

### Future Development — Integrated Operator Client

- Backend connectivity.
- Real-time operational visualization.
- Mobile unit and sensor information.
- Alert visualization and acknowledgement.
- Operational filtering.

The roadmap represents a preliminary architectural development sequence rather than a committed release schedule.

## 10. Related Documentation

- [Project Vision](../requirements/vision.md)
- [Functional Requirements](../requirements/functional-requirements.md)
- [Non-functional Requirements](../requirements/non-functional-requirements.md)
- [Software Architecture](../architecture/README.md)
- [Messaging Architecture](../architecture/messaging-architecture.md)
- [Architecture Decision Records](../adr/README.md)
- [ADR-0007 — At-Least-Once Delivery and Idempotent Processing](../adr/0007-at-least-once-delivery.md)

## 11. Maintenance

The backlog shall be reviewed during sprint planning, architecture reviews and sprint acceptance activities.

New findings shall be assigned unique identifiers. Completed items shall reference their implementation and verification evidence.

Backlog maintenance shall preserve traceability between requirements, architectural decisions, implementation and verification.

The backlog shall evolve incrementally as Project SITUATION progresses toward its integrated MVP.
