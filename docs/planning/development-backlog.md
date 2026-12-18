# Project SITUATION — Development Backlog

## 1. Document Information

| Attribute | Value |
|---|---|
| Project | Project SITUATION |
| Version | 0.4.0 |
| Created | 2026-12-08 |
| Last updated | 2026-12-18 |
| Status | Active |
| Baseline | Sprint 2 — Event Messaging Foundation |
| Total backlog items | 62 |
| Open items | 59 |
| Completed items | 3 |

## 2. Purpose

This document maintains the technical debt, architectural development, functional development and future verification backlog of Project SITUATION.

The initial backlog was established during the Sprint 2 final acceptance review.

Backlog items represent identified development needs and known implementation limitations. They do not automatically constitute defects or release blockers.

The backlog was extended following the Sprint 2 AI-assisted
code review and post-review regression verification.

The additional items address source code formatting,
simulation numerical precision, aggregate simulation
workload and extended movement verification.

The public repository preparation review introduced nine additional items and completed TD-010. The release baseline remains Sprint 2; these changes do not define a new sprint commitment.

The subsequent architecture visualization and documentation integration verification introduced TD-019 to address known Structurizr hyperlink compatibility limitations.

## 3. Backlog Management

Backlog identifiers shall remain stable throughout the project lifecycle.

Priority definitions:

- **High:** Important architectural prerequisite, reliability improvement or significant development enabler.
- **Medium:** Valuable improvement that should be scheduled according to dependencies and development capacity.
- **Low:** Improvement with limited immediate impact.
- **Deferred:** Development intentionally postponed until justified by project requirements.

Items are Open unless explicitly marked Completed. Completed items retain their identifiers and implementation and verification evidence. Priorities shall be reviewed during sprint planning. Public repository readiness decisions are separate from Sprint 2 acceptance.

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
| TD-009 | Define component and project release versioning conventions and centralized component version management | Medium |
| TD-010 | Resolve Qt map tile provider watermark issue — **Completed** | Low |
| TD-011 | Establish IDE-independent source code formatting | Medium |
| TD-012 | Improve numerical robustness of small-area simulation movement | Low |
| TD-013 | Introduce automated software composition analysis using OWASP Dependency-Check | High |
| TD-014 | Centralize Maven dependency and plugin version management | Medium |
| TD-015 | Prevent external repository lookups for internal Maven SNAPSHOT artifacts | Low |
| TD-016 | Assess and update Bouncy Castle LTS dependency | High |
| TD-017 | Establish container image integrity and vulnerability management | High |
| TD-018 | Introduce automated dependency license compliance verification | Medium |
| TD-019 | Introduce automated Structurizr documentation hyperlink transformation | Low |

Expected failure logging improvements shall preserve meaningful production diagnostics and unexpected test failure information.

Stream capacity and retention shall be evaluated against measured event sizes, throughput and supported replay requirements.

Source code formatting shall be standardized independently of individual development environments and IDE configurations.

Potential tooling includes:

- Spotless Maven Plugin for Java source code.
- ClangFormat for C++ source code.
- qmlformat for QML source code.
- EditorConfig for shared editor configuration.

Formatting rules and tool versions shall be documented and evaluated for integration into the future continuous integration pipeline.

Numerical robustness improvements shall evaluate floating-point precision limitations, extremely small simulation radii and geographic coordinate calculations.

The objective is to establish predictable simulation behavior within a documented and supported numerical operating range.

### 4.1. Public Repository Review Follow-up

TD-009 shall distinguish project release versions from component versions and evaluate centralized management across the desktop client and backend modules.

TD-010 is Completed. Commit `b2a2d713c419bb4915b62b717f08c6706f175a88` configures the OpenStreetMap tile service, application identification and attribution. Manual desktop client verification on December 11, 2026 confirmed removal of the API key watermark, visible attribution, working attribution link and basic map and simulation behavior. Runtime tile policy compliance remains open under VER-015.

TD-005 remains Open. The initial Maven CI foundation was
implemented through [S4-01 / GitHub Issue #5](https://github.com/SamiPuttonen/project-situation/issues/5)
and [Pull Request #6](https://github.com/SamiPuttonen/project-situation/pull/6).

The GitHub Actions workflow builds and verifies all three Maven
modules, including NATS integration tests and existing JaCoCo
quality gates. The successful main-branch CI run on December 15,
2026 verified 341 automated tests. Intentional test failure
verification confirmed that the workflow rejects failing tests.

Additional CI and quality gate capabilities remain open under
TD-005.

TD-013 shall introduce a pinned OWASP Dependency-Check plugin version across all three Maven modules, covering direct and transitive dependencies. CI/CD shall retain machine-readable and human-readable reports, support a configurable CVSS threshold, reviewed and documented suppressions, cached vulnerability data updates, secure NVD API key handling if needed, scheduled scans and verification of the failing quality gate. The threshold remains to be decided. This extends TD-005.

TD-014 shall evaluate a shared Maven parent, dependencyManagement and pluginManagement while preserving compatibility with Spring Boot dependency management.

TD-015 shall investigate external metadata lookups for internal SNAPSHOT artifacts and establish controlled artifact resolution. No source code upload has been established.

TD-016 shall assess Bouncy Castle LTS 2.73.7 against applicable security advisories and evaluate a compatible corrected version. Any update shall be followed by regression verification. Applicability of the reported vulnerabilities remains unverified. Complete the assessment before the public repository visibility decision; record remediation or explicit risk acceptance as appropriate.

TD-017 shall evaluate digest pinning, image provenance and integrity verification, automated vulnerability scanning and controlled image updates. No image integrity or vulnerability audit is implied by the existing license review.

TD-018 shall establish reproducible dependency license reports, missing or ambiguous license detection, a reviewed license policy and maintenance of Third-Party Notices. License compliance verification is distinct from vulnerability assessment.

TD-019 shall evaluate and introduce an automated documentation preparation process that transforms repository-relative hyperlinks into Structurizr-compatible navigation links where supported. Canonical Markdown source files shall remain unchanged, and repository-relative hyperlinks shall remain valid. Transformation shall be deterministic and reproducible, supported internal navigation links shall resolve correctly, and unsupported destinations shall be handled explicitly. Generated documentation artifacts shall remain outside version control. Automated hyperlink regression verification shall be available. The known navigation limitations are accepted for the current development phase. No specific sprint commitment is established.

## 5. Architecture Development

| ID | Description | Priority |
|---|---|---|
| ARCH-001 | Database ownership and access boundaries — [ADR-0006](../adr/decisions/0006-database-ownership.md) — **Completed** | High |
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
| ARCH-014 | Establish Qt binary distribution license compliance strategy | Medium |

ARCH-001 is Completed. [ADR-0006](../adr/decisions/0006-database-ownership.md)
was reviewed and accepted on December 16, 2026 as part of
[S4-02 / GitHub Issue #7](https://github.com/SamiPuttonen/project-situation/issues/7).

The decision establishes shared PostgreSQL/PostGIS infrastructure,
explicit logical data ownership, service-specific access boundaries,
least-privilege database identities and separate migration privileges.

Verification confirmed 32 valid local documentation links,
successful import of six accepted ADRs, correct rendering of the
database ownership and access matrices, and 110 Structurizr
inspections with zero errors, warnings, information or ignored
findings using Structurizr v2026.10.26.

Physical database infrastructure, schema migrations, persistence,
transactional idempotency and event ordering remain separate
implementation activities.

Persistent idempotency shall follow the transactional processing principles defined in ADR-0007.

Production deployment and security requirements shall be addressed before exposing the system beyond controlled development environments.

ARCH-012 shall complete retrospective Qt and C4 architecture decisions using implementation evidence and documented rationale.

ARCH-013 shall evaluate offline and self-hosted map services, external service privacy, operational geographic information exposure and restricted-network deployment.

ARCH-014 shall assess applicable Qt binary distribution obligations before distributing compiled packages, including license notices, source availability, library replacement or relinking, and packaging requirements. The current source publication review does not certify binary distribution.

## 6. Functional Development

| ID | Description |
|---|---|
| FEAT-001 | PostgreSQL and PostGIS infrastructure - **Completed** |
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
| FEAT-014 | Improve operator map zoom controls and input handling |

Functional development priorities shall be determined during sprint planning based on architectural dependencies and MVP requirements.

FEAT-014 has a proposed Low priority and shall evaluate mouse and trackpad zoom behavior and explicit zoom-in and zoom-out controls.

FEAT-001 is Completed through Sprint 4 work package
S4-03 ([GitHub Issue #9](https://github.com/SamiPuttonen/project-situation/issues/9)).

The local database infrastructure provides PostgreSQL 18.7
and PostGIS 3.7.0 through an optional Docker Compose profile,
a version- and digest-pinned container image, persistent
storage and SCRAM-SHA-256 password authentication.

Infrastructure verification on December 17, 2026 confirmed:

- Reproducible database initialization and startup.
- Authenticated SQL connectivity and invalid password rejection.
- Missing password rejection for new and initialized databases.
- PostGIS spatial functionality.
- Relational and geographic data persistence across
  container removal and recreation.
- Preservation of the existing development infrastructure.
- Independent NATS startup without database credentials.
- Complete cleanup of isolated verification resources.

The final automated database infrastructure regression
verification completed successfully in 19 seconds.

Configuration, credential handling, lifecycle management,
verification instructions and verification boundaries are
documented in the
[Infrastructure Documentation](../../infrastructure/README.md).

Application schemas, migrations, service-specific database
roles, persistent telemetry processing, transactional
idempotency and stale event protection remain outside
the completed FEAT-001 scope.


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
| VER-013 | Aggregate simulation workload and worst-case performance benchmarking | NFR-014 |
| VER-014 | Extended simulation movement and geographic boundary verification | FR-011, NFR-012 |
| VER-015 | Verify runtime map tile service policy compliance | NFR-008, NFR-016 (related; provisional) |

Quantitative acceptance criteria shall remain aligned with the non-functional requirements baseline.

Verification activities shall document their environment, workload, acceptance criteria, observed results and limitations.

Aggregate simulation workload verification shall evaluate:

- Simulation tick execution time.
- CPU and memory consumption.
- Increasing mobile unit counts.
- Increasing movement substep counts.
- Combined high-unit-count and high-substep workloads.
- Workload rejection behavior.
- Potential aggregate workload protection mechanisms.

The current limit of 1,000 substeps per mobile unit per simulation tick does not establish an aggregate simulation workload limit.

Extended simulation movement verification shall evaluate:

- Multiple deterministic random seeds.
- Different simulation radii.
- Different movement speeds and update intervals.
- Long-running multi-substep simulations.
- Geographic boundary preservation.
- Geographic coordinate edge cases.
- Repetitive movement patterns.
- Numerical precision limitations.

The simulation algorithm is intended for synthetic telemetry generation rather than physically accurate mobility modeling.

Verification shall establish documented operating limits without assuming that every pair of consecutive position observations must exhibit nonzero displacement.

VER-015 has a proposed Medium priority and shall verify actual tile request destinations, application User-Agent, caching, prefetching behavior and attribution against the applicable tile service policy. The requirement references are provisional and do not establish that the policy is fully covered by existing requirements. Coordinate this activity with ARCH-013.

## 8. Backlog Summary

| Category | Total items | Open | Completed |
|---|---:|---:|---:|
| Technical debt | 19 | 18 | 1 |
| Architecture development | 14 | 13 | 1 |
| Functional development | 14 | 13 | 1 |
| Future verification | 15 | 15 | 0 |
| **Total** | **62** | **59** | **3** |

The initial backlog contained 48 identified development and verification activities. Four additional items were introduced following the Sprint 2 AI-assisted code review. Nine additional items were introduced during public repository preparation, and TD-010 was completed. One further item was introduced during architecture visualization and documentation integration verification.

None of the original 52 backlog items constituted a known release blocker within the verified Sprint 2 Event Messaging Foundation scope. This historical acceptance does not establish public repository readiness.

### 8.1. Public Repository Review Traceability

| Review finding | Disposition | Evidence or follow-up |
|---|---|---|
| PRR-001 | Resolved | `1ebf3c9` |
| PRR-002 | Resolved | `dc72f51` |
| PRR-003 | Resolved | `1b512d2` |
| PRR-004 | Mitigated for future commits | Local Git noreply configuration; historical email exposure accepted by maintainer |
| PRR-005 / PRR-006 | Resolved | TD-010; `b2a2d71` |
| PRR-OBS-001 | Backlog | TD-009 |
| PRR-OBS-002 | Publication preparation | 306.2–306.3 |
| PRR-OBS-003 | Publication preparation | 306.4 |
| PRR-OBS-004 | Backlog | ARCH-012 |
| PRR-OBS-005 | Publication preparation | 306.6 |
| PRR-OBS-006 | Publication preparation and backlog | 306.6; VER-013 |
| PRR-OBS-007 | Publication preparation | 306.7 |
| PRR-OBS-008 | Resolved | `f647e53` |
| PRR-OBS-009 | Backlog | ARCH-013 |
| PRR-OBS-010 | Backlog | TD-017 |
| PRR-OBS-011 | Backlog | TD-014 |
| PRR-OBS-012 | Resolved | `c87cee3` |
| PRR-OBS-013 | Backlog | TD-015 |
| PRR-OBS-014 | Backlog; pre-publication assessment | TD-016 |
| PRR-OBS-015 | Backlog | ARCH-014 |
| PRR-OBS-016 | Backlog | FEAT-014 |
| PRR-OBS-017 | Backlog | VER-015 |
| Automated software composition analysis | Backlog | TD-013 |
| Automated license compliance verification | Backlog | TD-018 |
| Structurizr documentation hyperlink compatibility | Accepted limitation; backlog | TD-019; [Known Navigation Limitations](../architecture/README.md#known-navigation-limitations) |

## 9. Preliminary Development Roadmap

### Sprint 2 — Event Messaging Foundation

- Persistent asynchronous event messaging.
- Shared Protobuf event contracts.
- Mobile unit position telemetry simulation.
- Initial telemetry processing.
- Delivery reliability and recovery verification.

### Sprint 3 — Public Repository Preparation

Completed development activities:

- Public repository preparation and publication.
- Repository security and licensing review.
- Third-party notices and attribution.
- Current and target C4 architecture models.
- Architecture visualization and documentation verification.
- Development backlog consolidation.

The public repository was published on December 13, 2026.
The functional release baseline remains v0.4.0.

See the [Sprint 3 Retrospective](sprint-03-retrospective.md).

### Sprint 4 — Operational State and Persistence Foundation

Planned development areas:

- Lightweight continuous integration foundation.
- PostgreSQL and PostGIS infrastructure.
- Database ownership and access boundaries.
- Database schema and migration management.
- Persistent mobile unit operational state.
- Transactional idempotency.
- Event ordering and stale telemetry handling.
- Database-backed integration testing.

The Sprint 4 scope, implementation order and acceptance
criteria are defined in the [Sprint 4 Plan](sprint-04-plan.md).

The proposed release milestone is v0.5.0, subject to
successful sprint acceptance.

Development shall proceed through small, focused pull
requests with risk-based verification.

The target for additional recurring service costs is
EUR 0/month.

#### Database Schema Progress

**FEAT-002 - Persistent Mobile Unit Operational State**

Status: Open (partially implemented)

S4-04 implementation progress, 18 December 2026:

- Flyway database migration architecture established
  through [ADR-0012](../adr/decisions/0012-flyway-database-migrations.md).
- Dedicated migration and telemetry runtime roles created.
- Initial operational schema implemented as migration V1.
- Spatial position representation and GiST index implemented.
- Exact event timestamp precision preserved.
- Processed event identifier storage established.
- Database integrity and runtime access boundaries verified.
- All six isolated migration verification groups passed.
- Initial migration applied to the local development database.

The remaining FEAT-002 implementation requires application-level
integration with the Telemetry Processing Service.

Transactional idempotency and stale event protection remain
separate Sprint 4 work packages.

The FEAT-002 backlog item remains open. This update does not
change the backlog item count or priority.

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
- [ADR-0007 — At-Least-Once Delivery and Idempotent Processing](../adr/decisions/0007-at-least-once-delivery.md)
- [Sprint 2 Completion Report](sprint-02-completion-report.md)
- [Sprint 3 Retrospective](sprint-03-retrospective.md)
- [Sprint 4 Plan](sprint-04-plan.md)
- [Sprint 2 Code Review Verification](../verification/sprint-02-code-review-verification.md)
- [Project Copyright and Usage Notice](../../LICENSE.md)
- [Third-Party Notices](../../THIRD-PARTY-NOTICES.md)

## 11. Maintenance

The backlog shall be reviewed during sprint planning, architecture reviews and sprint acceptance activities.

New findings shall be assigned unique identifiers. Completed items shall reference their implementation and verification evidence.

Backlog maintenance shall preserve traceability between requirements, architectural decisions, implementation and verification.

The backlog shall evolve incrementally as Project SITUATION progresses toward its integrated MVP.
