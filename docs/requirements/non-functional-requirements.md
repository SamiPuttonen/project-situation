# Project SITUATION – Non-functional Requirements

| Document information | |
|---|---|
| Version | 0.1.0 |
| Status | Draft |
| Created | 2026-12-02 |
| Project | SITUATION |
| Related documents | [Project Vision](vision.md), [Functional Requirements](functional-requirements.md) |

## 1. Purpose

This document defines the non-functional requirements and quality attributes of Project SITUATION.

The requirements establish measurable targets for performance, scalability, reliability, security, maintainability, interoperability, and operational characteristics.

These requirements guide architectural decisions, technology selection, implementation, and system verification.

All quantitative targets are preliminary engineering objectives until validated through testing.

## 2. System Classification

Project SITUATION is classified as a distributed, event-driven, soft real-time information system.

The system aims to provide timely operational information without requiring deterministic hard real-time execution guarantees.

The initial implementation is not intended for safety-critical production use.

## 3. Requirement Prioritization

Requirements are prioritized using the MoSCoW method:

- **Must:** Essential for the initial MVP.
- **Should:** Important but not essential for the initial MVP.
- **Could:** Desirable for future development.
- **Won't:** Excluded from the current scope.

## 4. Performance Requirements

### NFR-001 – Event Processing Throughput

**Priority:** Must

**Description:**

The system shall support continuous processing of operational telemetry events.

**Acceptance Criteria:**

- The backend supports a sustained throughput of at least 1,000 telemetry events per second.
- The target throughput can be maintained for at least 10 consecutive minutes.
- No durably accepted events are lost during the benchmark.
- Processing backlogs do not grow continuously under the target workload.
- Benchmark results include hardware configuration, software configuration, event size, and workload characteristics.

**Related functional requirements:** FR-001, FR-003, FR-011.

### NFR-002 – Backend Processing Latency

**Priority:** Must

**Description:**

The backend shall process incoming operational events within defined latency targets.

**Acceptance Criteria:**

- The 95th percentile processing latency shall not exceed 100 milliseconds under the reference workload.
- Processing latency is measured from durable event acceptance by the messaging infrastructure to successful operational state update.
- Latency measurements include p50, p95, and p99 percentiles.
- Measurement results are documented together with the corresponding workload and hardware configuration.

**Related functional requirements:** FR-002, FR-003, FR-004.

### NFR-003 – End-to-End Latency

**Priority:** Must

**Description:**

Operational state changes shall become visible to operators within an acceptable time interval.

**Acceptance Criteria:**

- The 95th percentile end-to-end latency shall not exceed 500 milliseconds under the reference operational workload.
- Latency is measured from event publication by the telemetry producer to the corresponding operator client UI state update.
- Measurements use synchronized clocks or a controlled measurement environment.
- Client-side update mechanisms shall prevent uncontrolled accumulation of pending UI updates.

**Related functional requirements:** FR-004, FR-009, FR-010, FR-012.

## 5. Scalability Requirements

### NFR-004 – Scalability

**Priority:** Should

**Description:**

The architecture should support increasing workloads without requiring fundamental architectural redesign.

**Acceptance Criteria:**

- The initial system supports at least 10 mobile units and 50 distributed sensors.
- The number of simulated telemetry sources can be increased through configuration.
- Backend processing components can be deployed independently.
- Suitable stateless processing components can support multiple instances.
- Scalability limitations and stateful processing constraints are documented.

**Related functional requirements:** FR-001, FR-003, FR-011.

## 6. Reliability Requirements

### NFR-005 – Event Delivery Reliability

**Priority:** Must

**Description:**

The system shall provide reliable delivery and processing of operational events.

**Acceptance Criteria:**

- Critical operational events support at-least-once delivery semantics.
- Durably accepted events remain available for processing after temporary consumer failures, within configured retention and storage limits.
- Event consumers handle duplicate deliveries without unintended state changes or duplicate side effects.
- Failed event processing supports controlled retry mechanisms.
- Permanently unprocessable events can be isolated for investigation.
- Event delivery guarantees and failure boundaries are documented.

**Related functional requirements:** FR-001, FR-003, FR-005, FR-007.

### NFR-006 – Fault Tolerance and Recovery

**Priority:** Must

**Description:**

The system shall tolerate temporary component failures and communication interruptions.

**Acceptance Criteria:**

- Failure of an individual telemetry producer does not interrupt processing of other producers.
- Backend components can recover from temporary messaging infrastructure disconnections.
- Operator clients can reconnect after temporary backend communication failures.
- Following reconnection, operator clients can obtain an updated operational state snapshot.
- Under the reference operational workload, normal processing resumes within 30 seconds after the required dependencies become available.
- Recovery behaviour is verified through controlled failure scenarios.

**Related functional requirements:** FR-003, FR-004, FR-006, FR-007.

### NFR-007 – Data Consistency

**Priority:** Must

**Description:**

The system shall maintain consistent operational information across distributed components.

**Acceptance Criteria:**

- Operational events have unique identifiers.
- Duplicate event processing does not produce unintended changes.
- Older telemetry events do not overwrite newer operational state.
- Eventual consistency is supported where immediate distributed consistency is not required.
- Alert acknowledgement information is persisted reliably.
- Event ordering, timestamp semantics, and consistency boundaries are documented.

**Related functional requirements:** FR-002, FR-004, FR-005, FR-007, FR-008.

## 7. Security Requirements

### NFR-008 – Security

**Priority:** Must

**Description:**

The system shall protect operational information and system interfaces against unauthorized access.

**Acceptance Criteria:**

- Operational interfaces require authentication in the integrated MVP deployment.
- Authorization distinguishes operator and administrative capabilities.
- Communication crossing defined trust boundaries is encrypted.
- Credentials and secrets are not stored in source code or committed to version control.
- External input is validated.
- Database access follows the principle of least privilege.
- Security-relevant operations are recorded in audit logs.
- Dependency vulnerabilities are monitored and evaluated.
- Security assumptions and trust boundaries are documented.

**Related functional requirements:** FR-001, FR-007, FR-008, FR-014.

## 8. Deployment Requirements

### NFR-009 – On-Premises Deployment

**Priority:** Must

**Description:**

The system shall support deployment within controlled local infrastructure.

**Acceptance Criteria:**

- Core backend services, messaging infrastructure, and persistence components can operate within a local network.
- Core operational functionality does not require public cloud services.
- Deployment configuration is version-controlled.
- Deployment procedures are documented and reproducible.
- External runtime dependencies are explicitly identified.
- An offline-capable map data solution is available for disconnected operational environments.
- The integrated MVP can be demonstrated without public internet connectivity after required software and map data have been provisioned.

**Related functional requirements:** FR-001, FR-003, FR-004, FR-009, FR-014.

## 9. Interoperability Requirements

### NFR-010 – Interoperability

**Priority:** Must

**Description:**

Distributed components shall communicate through explicitly defined and versioned interfaces.

**Acceptance Criteria:**

- Event schemas are documented and version-controlled.
- Service interfaces have explicit contracts.
- Interface contracts are independent of implementation programming languages.
- Backward-compatible schema evolution is supported.
- Breaking interface changes require an explicit versioning and migration strategy.
- Interface compatibility is verified through automated tests.

**Related functional requirements:** FR-001, FR-003, FR-004, FR-007.

## 10. Maintainability Requirements

### NFR-011 – Maintainability

**Priority:** Must

**Description:**

The system shall support long-term maintenance and incremental development.

**Acceptance Criteria:**

- Components have clearly defined responsibilities.
- Source code follows consistent coding conventions.
- Architectural boundaries are documented.
- Significant architectural decisions are recorded using Architecture Decision Records.
- Architecture documentation follows the C4 model where applicable.
- Build and deployment instructions are maintained.
- Code changes are reviewed before integration into the main branch.
- Requirements remain traceable to implementation and verification activities.

### NFR-012 – Testability

**Priority:** Must

**Description:**

The system shall support automated and repeatable verification.

**Acceptance Criteria:**

- Core domain logic is covered by automated unit tests.
- Component communication is verified through integration tests.
- Interface contracts are verified through contract tests.
- Critical operational workflows are covered by end-to-end tests.
- Backend business logic targets at least 80% line coverage.
- Performance tests can be executed using repeatable workloads.
- Failure and recovery scenarios can be simulated.
- Automated builds and tests are integrated into a continuous integration pipeline.

## 11. Operational Requirements

### NFR-013 – Observability

**Priority:** Must

**Description:**

The system shall provide sufficient operational information for monitoring, troubleshooting, and performance analysis.

**Acceptance Criteria:**

- Backend components produce structured logs.
- Operational events can be correlated across distributed components.
- Component health and readiness information is available.
- Event throughput and processing latency can be measured.
- Processing failures and retry attempts can be monitored.
- Messaging backlogs can be monitored.
- Sensitive information is excluded from operational logs.

**Related functional requirements:** FR-003, FR-014.

### NFR-014 – Resource Efficiency

**Priority:** Should

**Description:**

The system should operate efficiently on limited development hardware.

**Acceptance Criteria:**

- The initial development environment supports an Intel x86-64 workstation with 8 GB of RAM.
- A reduced local deployment profile supports development and functional testing.
- CPU and memory consumption are measured during performance tests.
- Uncontrolled memory growth is not observed during a 60-minute reference workload test.
- Resource-intensive optional infrastructure can be disabled during local development.

## 12. Usability Requirements

### NFR-015 – Usability

**Priority:** Must

**Description:**

The operator interface shall provide clear and responsive access to operational information.

**Acceptance Criteria:**

- The interface remains responsive during continuous telemetry processing under the reference operational workload.
- Operational status and alert severity are distinguishable without relying exclusively on colour.
- Selected operational entities are clearly identifiable.
- Stale or unavailable operational information is visibly indicated.
- Common operator interactions do not require restarting or reloading the application.
- Operator interface behaviour is verified through documented usability scenarios.

**Related functional requirements:** FR-004, FR-005, FR-009, FR-010, FR-012.

## 13. Portability Requirements

### NFR-016 – Portability

**Priority:** Should

**Description:**

The architecture should minimize unnecessary dependencies on individual operating systems and hardware platforms.

**Acceptance Criteria:**

- The initial operator client supports macOS on Intel x86-64.
- Linux x86-64 is identified as a target platform for backend deployment.
- Platform-specific dependencies are documented.
- Build and deployment configurations are reproducible.
- Future support for ARM64 and additional desktop operating systems does not require fundamental architectural redesign.

## 14. Reference Workloads

Performance and reliability requirements shall be evaluated against explicitly defined reference workloads.

### 14.1. Operational Workload

| Parameter | Initial target |
|---|---|
| Mobile units | 10 |
| Distributed sensors | 50 |
| Telemetry interval | 1 second per source |
| Nominal event rate | 60 events per second |
| Concurrent operator clients | 1 |
| Test duration | 60 minutes |

The operational workload is used for end-to-end latency, recovery, resource consumption, and operator interface responsiveness testing.

### 14.2. Throughput Workload

| Parameter | Initial target |
|---|---|
| Telemetry throughput | 1,000 events per second |
| Test duration | 10 minutes |
| Total published events | 600,000 |
| Backend p95 processing latency | ≤ 100 ms |

The throughput workload is used to evaluate backend event processing capacity and latency.

The final event payload distribution, persistence configuration, event retention policy, and benchmark hardware shall be defined in a separate performance test specification.

## 15. Verification Strategy

Non-functional requirements shall be verified using appropriate methods, including:

- Performance benchmarking.
- Load testing.
- Integration testing.
- Contract testing.
- Failure injection and recovery testing.
- Security testing.
- Resource consumption monitoring.
- Deployment verification.
- Architecture and code reviews.

Verification results shall be recorded against individual requirement identifiers.

## 16. Open Questions

The following topics require further architectural specification:

- Messaging delivery and acknowledgement mechanisms.
- Event retention and storage capacity.
- Retry policies and failed event isolation.
- Event ordering and clock synchronization.
- Database consistency and transaction boundaries.
- Authentication and authorization mechanisms.
- Offline map data provisioning and licensing.
- Production availability and disaster recovery objectives.
- Reference benchmark hardware and event payload characteristics.
- Maximum supported number of concurrent operator clients.

## 17. Revision History

| Version | Date | Description |
|---|---|---|
| 0.1.0 | 2026-12-02 | Initial non-functional requirements definition |

