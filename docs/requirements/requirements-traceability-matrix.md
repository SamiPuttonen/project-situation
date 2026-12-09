# Project SITUATION — Requirements Traceability Matrix

## 1. Document Information

| Attribute | Value |
|---|---|
| Project | Project SITUATION |
| Version | 0.1.0 |
| Created | 2026-12-08 |
| Last updated | 2026-12-08 |
| Status | Active |
| Implementation baseline | Sprint 2 — Event Messaging Foundation |
| Functional requirements | 14 |
| Non-functional requirements | 16 |
| Total requirements | 30 |

## 2. Purpose

This document establishes traceability between Project SITUATION requirements, architecture, implementation, verification evidence and future development activities.

The initial traceability matrix was established during the Sprint 2 final acceptance review.

The original functional and non-functional requirements remain unchanged. This document records their implementation and verification status at the current development baseline.

Acceptance of an individual sprint does not imply acceptance of the complete system or its MVP requirements.

## 3. Requirement Status Definitions

| Status | Definition |
|---|---|
| Verified | All applicable requirement acceptance criteria have been satisfied and supported by verification evidence. |
| Partial | One or more implementation or verification activities have been completed, but the complete requirement has not been satisfied. |
| Planned | Implementation of the requirement remains a future development activity. |
| Not Verified | The requirement has not been demonstrated against its defined acceptance criteria. |

A partially implemented requirement shall not be classified as fully verified solely because its implemented components have passed their respective tests.

## 4. Functional Requirements Traceability

| ID | Requirement | Status | Current implementation and evidence | Remaining work |
|---|---|---|---|---|
| FR-001 | Telemetry Collection | Partial | Mobile unit position event contracts, simulator, persistent messaging, deserialization and validation | Sensor telemetry and additional independent telemetry producers |
| FR-002 | Mobile Unit Tracking | Partial | Local Qt visualization and mobile unit position telemetry | Persistent operational state, backend integration and stale event handling |
| FR-003 | Asynchronous Event Processing | Partial | NATS JetStream, independent producer and consumer, explicit acknowledgements and redelivery verification | Concurrent processing verification and persistent idempotency |
| FR-004 | Current Operational State | Planned | Architectural foundation established | Persistent state model, database integration and state retrieval |
| FR-005 | Threshold-Based Alerts | Planned | Target architecture and event catalogue defined | Threshold evaluation, alert generation and persistence |
| FR-006 | Connectivity Loss Detection | Planned | Messaging connectivity monitoring available | Operational unit and sensor connectivity loss detection |
| FR-007 | Historical Event Retrieval | Partial | Persistent JetStream storage and bounded event retention | Historical database storage and source/time-based retrieval |
| FR-008 | Alert Acknowledgement | Planned | Target architecture defined | Alert acknowledgement workflow, API and persistent state |
| FR-009 | Interactive Map Visualization | Partial | Local Qt map prototype | Integration with backend operational state and sensor visualization |
| FR-010 | Mobile Unit Selection | Partial | Local Qt mobile unit selection | Backend-driven operational information and integrated verification |
| FR-011 | Telemetry Simulation | Partial | Configurable mobile unit position simulator and synthetic movement | Sensor simulation, additional telemetry types and operational failure scenarios |
| FR-012 | Sensor Visualization | Planned | Target architecture defined | Sensor data processing and operator client visualization |
| FR-013 | Operational Filtering | Planned | Target architecture defined | Operational filtering in backend and operator client |
| FR-014 | System Health Monitoring | Partial | Spring Boot Actuator, NATS health monitoring and telemetry worker health | Database health and integrated system monitoring |

## 5. Non-Functional Requirements Traceability

| ID | Requirement | Status | Current implementation and evidence | Remaining work |
|---|---|---|---|---|
| NFR-001 | Throughput | Not Verified | Functional event processing demonstrated | Sustained processing of 1,000 events/s for 10 minutes against defined acceptance criteria |
| NFR-002 | Backend Processing Latency | Not Verified | Functional telemetry processing demonstrated | Backend latency measurement, including p95 ≤ 100 ms |
| NFR-003 | End-to-End Latency | Not Verified | Independent messaging and local operator client prototypes | Integrated publication-to-visualization measurement, including p95 ≤ 500 ms |
| NFR-004 | Scalability | Partial | Decoupled event-driven architecture and durable pull consumption | Concurrent consumers, scaling experiments and measured workload capacity |
| NFR-005 | Event Delivery Reliability | Partial | Persistent messaging, explicit ACK, delayed NAK, TERM, redelivery and maximum delivery attempt verification | Transactional idempotency, persistent quarantine and failure-window verification |
| NFR-006 | Fault Tolerance and Recovery | Partial | Controlled broker interruption, automatic reconnection, durable consumer restart and readiness recovery verified | Recovery under reference workload, in-flight processing interruption and integrated component recovery |
| NFR-007 | Data Consistency | Partial | Stable event identifiers, event timestamps and validation | Transactional persistence, duplicate processing protection, event ordering and alert consistency |
| NFR-008 | Security | Partial | Loopback-bound development infrastructure and input validation | Authentication, authorization, TLS, auditing and security verification |
| NFR-009 | On-Premises Deployment | Partial | Local Docker Compose infrastructure and native application execution | Complete integrated deployment and offline operation verification |
| NFR-010 | Interoperability | Partial | Versioned Protobuf event contracts and shared Java artifacts | Cross-language and cross-version compatibility, REST and WebSocket contracts |
| NFR-011 | Maintainability | Partial | Modular implementation, ADRs, C4 documentation and verification documentation | Continued architecture maintenance, automated CI and integrated system evolution |
| NFR-012 | Testability | Partial | 341 successful automated tests and enforced service-level coverage quality gates | Automated CI, integrated system tests and quantitative performance verification |
| NFR-013 | Observability | Partial | Application logging, processing statistics, Actuator health and broker monitoring | Integrated structured logging, correlation and processing latency metrics |
| NFR-014 | Resource Efficiency | Partial | Lightweight local messaging infrastructure demonstrated on an 8 GB development workstation | Resource measurements under the defined reference workload |
| NFR-015 | Usability | Partial | Interactive local Qt operator client prototype | Integrated operator workflows and usability verification |
| NFR-016 | Portability | Partial | Native Java execution on macOS and Linux-based container infrastructure | Verification across supported target operating systems and deployment environments |

## 6. Requirements Status Summary

| Status | Functional | Non-functional | Total |
|---|---:|---:|---:|
| Verified | 0 | 0 | 0 |
| Partial | 8 | 13 | 21 |
| Planned | 6 | 0 | 6 |
| Not Verified | 0 | 3 | 3 |
| **Total** | **14** | **16** | **30** |

The absence of fully verified system-level requirements reflects the current incremental implementation baseline.

Sprint 2 establishes the event messaging foundation and provides verified component-level capabilities. Complete system-level acceptance remains dependent on subsequent development and integration activities.

## 7. Sprint 2 Verification Baseline

Final automated regression completed on 2026-12-08.

| Component | Unit tests | Integration tests | Total passed |
|---|---:|---:|---:|
| Shared Event Contracts | 14 | 0 | 14 |
| Mobile Unit Simulator | 47 | 1 | 48 |
| Telemetry Processing Service | 249 | 24 | 273 |
| **Total** | **310** | **25** | **335** |

All four Maven builds completed successfully.

All 335 distinct automated tests passed across the final regression executions. The simulator integration test was intentionally skipped during its default build and successfully executed separately.

The original Sprint 2 acceptance regression established
a baseline of 335 successful automated tests.

Following the AI-assisted code review, six additional
simulation engine regression tests were introduced.

The subsequent regression verification successfully
executed all 341 automated tests, comprising 316 unit
tests and 25 integration tests.

All enforced service-level coverage quality gates
remained satisfied.

See the [Sprint 2 Code Review Verification](../verification/sprint-02-code-review-verification.md).

The additional verification does not change the
system-level requirement implementation statuses.

### 7.1. Telemetry Processing Service Coverage

| Metric | Covered | Total | Coverage | Quality gate |
|---|---:|---:|---:|---|
| Instruction | 1286 | 1374 | 93.60% | PASS — minimum 90% |
| Branch | 125 | 128 | 97.66% | PASS — minimum 95% |
| Line | 399 | 433 | 92.15% | PASS — minimum 90% |
| Complexity | 126 | 138 | 91.30% | Not enforced |
| Method | 64 | 73 | 87.67% | Not enforced |
| Class | 18 | 20 | 90.00% | Not enforced |

These coverage measurements apply to the Telemetry Processing Service unit test execution.

They do not represent complete system-level coverage.

### 7.2. Infrastructure Verification

The final regression verified:

- Availability of all three isolated NATS JetStream environments.
- Preservation of stream and durable consumer configurations.
- Preservation of existing stream sequence and acknowledgement state.
- Expected test event storage in the isolated test environments.
- Unchanged observed development environment state.
- Removal of temporary integration test consumers.
- Controlled shutdown of test containers.
- Preservation of persistent volumes.

### 7.3. Verification Limitations

The Sprint 2 verification baseline does not demonstrate:

- Complete integrated MVP functionality.
- Persistent operational state.
- Transactional idempotency or exactly-once processing.
- Quantitative system throughput or latency acceptance.
- Production-grade security or high availability.
- Complete integrated Qt operator client operation.

The controlled broker interruption verification was performed after the initial event batch had been acknowledged. It does not demonstrate recovery during in-flight transactional processing.

## 8. Architecture Traceability

| Architecture decision | Related requirements |
|---|---|
| ADR-0001 — Monorepo | NFR-011, NFR-012 |
| ADR-0002 — NATS JetStream | FR-001, FR-003, FR-007, NFR-004, NFR-005, NFR-006 |
| ADR-0003 — Protocol Buffers | FR-001, FR-003, NFR-010 |
| ADR-0007 — At-Least-Once Delivery and Idempotent Processing | FR-003, NFR-005, NFR-007 |
| ADR-0008 — Docker Compose | NFR-009, NFR-012, NFR-014, NFR-016 |

Architecture decisions establish implementation principles. Acceptance of an architecture decision does not constitute verification of its related requirements.

## 9. Future Development Traceability

Remaining implementation and verification activities are maintained in the [Development Backlog](../planning/development-backlog.md).

Particularly important development dependencies include:

| Backlog reference | Development area | Related requirements |
|---|---|---|
| ARCH-001, FEAT-001, FEAT-002 | Database architecture and persistent operational state | FR-002, FR-004, FR-007 |
| ARCH-002, ARCH-005 | Transactional idempotency and event ordering | FR-003, NFR-005, NFR-007 |
| ARCH-004 | Permanent failure and quarantine strategy | NFR-005 |
| TD-008, VER-001 | Messaging capacity and throughput | NFR-001, NFR-004 |
| VER-002, VER-003 | Processing and end-to-end latency | NFR-002, NFR-003 |
| VER-004, VER-005 | Recovery verification | NFR-006 |
| FEAT-004, FEAT-005 | Sensor simulation and processing | FR-001, FR-011 |
| FEAT-007, FEAT-008 | Operational API and integrated operator client | FR-002, FR-004, FR-009, FR-010 |
| FEAT-009, FEAT-010, FEAT-012 | Alerts and connectivity monitoring | FR-005, FR-006, FR-008 |
| FEAT-011 | Historical event retrieval | FR-007 |
| FEAT-013 | Operational filtering and sensor visualization | FR-012, FR-013 |
| ARCH-009, VER-011 | Security architecture and verification | NFR-008 |
| TD-005, VER-010 | Automated CI and integrated system testing | NFR-011, NFR-012 |
| VER-008, VER-009 | Event contract compatibility | NFR-010 |
| VER-012 | Resource efficiency and portability | NFR-014, NFR-016 |

These mappings identify principal development dependencies and are not intended to be exhaustive.

## 10. Related Documentation

### Requirements

- [Project Vision](vision.md)
- [Functional Requirements](functional-requirements.md)
- [Non-functional Requirements](non-functional-requirements.md)

### Architecture

- [Software Architecture](../architecture/README.md)
- [Messaging Architecture](../architecture/messaging-architecture.md)
- [Architecture Decision Records](../adr/README.md)

### Verification Evidence

- [Messaging Infrastructure Verification](../verification/messaging-infrastructure-verification.md)
- [Event Contracts Verification](../verification/event-contracts-verification.md)
- [Mobile Unit Simulator Verification](../verification/mobile-unit-simulator-verification.md)
- [Telemetry Processing Unit Test Verification](../verification/telemetry-processing-unit-test-verification.md)
- [Telemetry Processing Integration Test Verification](../verification/telemetry-processing-integration-test-verification.md)
- [Telemetry Processing Broker Interruption Verification](../verification/telemetry-processing-broker-interruption-verification.md)

### Planning

- [Development Backlog](../planning/development-backlog.md)

## 11. Maintenance

This traceability matrix shall be reviewed and updated during each sprint acceptance activity.

Requirement status changes shall be supported by implementation and verification evidence.

Requirements shall retain their original identifiers and acceptance criteria unless formally revised.

Newly identified development and verification activities shall be recorded in the development backlog.

A requirement shall be classified as Verified only when all applicable acceptance criteria have been satisfied.

## 12. Revision History

| Version | Date | Description |
|---|---|---|
| 0.1.0 | 2026-12-08 | Initial requirements traceability matrix established during Sprint 2 final acceptance. |
