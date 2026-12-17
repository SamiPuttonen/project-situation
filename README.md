# Project SITUATION

## Distributed Real-Time Situational Awareness Platform

Project SITUATION is an experimental software platform for real-time situational awareness, distributed systems and event-driven architecture.

The platform is designed for civilian emergency response, infrastructure monitoring and operational coordination using synthetic and simulated data.

The project explores modern software architecture through practical implementation, architectural decision-making, automated verification and incremental development.

## Project Objectives

- Distributed and event-driven architecture.
- Real-time telemetry processing.
- Interactive geospatial visualization.
- Asynchronous communication.
- Resilience and fault tolerance.
- On-premises deployment.
- Maintainable software architecture.
- Automated testing and continuous integration.

## Current Status

| Attribute | Value |
|---|---|
| Release version | v0.4.0 |
| Previous release | v0.3.0 |
| Development phase | Sprint 2 — Event Messaging Foundation |
| Architecture foundation | Completed |
| Event messaging foundation | Implemented and verified |
| Sprint 2 technical acceptance | Accepted — 2026-12-08 |
| AI-assisted code review | Completed — 3 findings corrected |
| Post-code-review regression | Passed — 341 automated tests |
| Repository integration | Completed — 2026-12-10 |
| Pull request | #2 — Merged |
| Sprint 2 merge commit | `5fde139` |
| Next proposed sprint | Operational State and Persistence Foundation |
| Development approach | Incremental and architecture-driven |

## System Overview

The current implementation establishes the foundation for a distributed telemetry processing platform.

```text
IMPLEMENTED TELEMETRY PIPELINE

Mobile Unit Simulator
        |
        | Protocol Buffers events
        v
NATS JetStream
        |
        | Durable pull consumer
        v
Telemetry Processing Service


EXISTING DESKTOP PROTOTYPE

Local Mobile Unit Simulation
        |
        v
Qt Operator Client
        |
        v
Interactive Geospatial Visualization
```

The distributed telemetry pipeline and the desktop operator prototype currently operate independently.

Future development will connect these components through backend state management and application APIs.

## Implemented Components

### Qt Operator Client

**Status: Prototype implemented**

A native desktop application providing interactive geospatial visualization of simulated mobile units.

Implemented capabilities include:

- C++20 and Qt Quick / QML.
- Mobile unit domain model.
- Reactive C++ data model.
- Local mobile unit simulation.
- Dynamic position and status updates.
- Interactive OpenStreetMap-based visualization.
- Mobile unit selection.
- Selected unit details.
- Map centering on selected units.

### NATS JetStream Infrastructure

**Status: Implemented and verified**

The asynchronous messaging foundation provides persistent event streams and durable consumer support.

Implemented capabilities include:

- Docker Compose-based local infrastructure.
- Persistent JetStream storage.
- Configurable telemetry streams.
- Durable pull consumers.
- Explicit message acknowledgment.
- Message redelivery.
- Broker-side duplicate detection within the configured deduplication window.
- Stream retention policies.
- Infrastructure bootstrap scripts.
- Isolated integration test environments.

### PostgreSQL and PostGIS Infrastructure

**Status: Infrastructure implemented and verified**

The local operational database foundation provides:

- PostgreSQL 18.7 and PostGIS 3.7.0.
- Optional Docker Compose database profile.
- Version- and digest-pinned container image.
- Persistent database storage.
- Local SCRAM-SHA-256 password authentication.
- Geographic data processing capabilities.
- Automated, isolated infrastructure verification.
- Independent NATS operation without database credentials.

Database connectivity, spatial functionality and data
persistence across container recreation have been verified.

Application schemas, migrations, service-specific database
roles and persistent telemetry processing remain planned.

See [Infrastructure Documentation](infrastructure/README.md)
for configuration, startup and verification instructions.

### Shared Event Contracts

**Status: Implemented and verified**

Protocol Buffers provide versioned event contracts for distributed communication.

Implemented capabilities include:

- Shared event metadata.
- Unique event identifiers.
- Event timestamps and source identification.
- Versioned telemetry event schemas.
- Mobile unit position, status and battery events.
- Sensor temperature and status events.
- Generated Java event classes.
- 14 automated unit tests.

The shared event contracts cover five telemetry event types.
The current distributed telemetry pipeline implements mobile
unit position telemetry only.

### Mobile Unit Simulator

**Status: Implemented and verified**

The Java-based Mobile Unit Simulator generates synthetic mobile unit position telemetry and publishes Protocol Buffers events to NATS JetStream.

Implemented capabilities include:

- Configurable and deterministic geographic simulation.
- Adaptive substep movement for small simulation areas.
- Geographic boundary handling.
- Bounded simulation workload with pre-update validation.
- Continuous and finite execution.
- Shared Protocol Buffers event contracts.
- JetStream publish acknowledgments.
- Broker-side duplicate detection.
- Graceful shutdown.
- 53 automated unit tests.
- One automated JetStream integration test.

The simulator provides the first operational telemetry producer for the distributed Project SITUATION architecture.

See:

- [Mobile Unit Simulator](simulators/mobile-unit-simulator/README.md)
- [Simulator Verification Report](docs/verification/mobile-unit-simulator-verification.md)

### Telemetry Processing Service

**Status: Implemented and verified**

A Java and Spring Boot backend service responsible for asynchronous telemetry consumption and processing.

Implemented capabilities include:

- Durable JetStream pull consumption.
- Protocol Buffers deserialization.
- Event metadata and telemetry validation.
- Mobile unit position event processing.
- Explicit message acknowledgment.
- Delayed negative acknowledgment.
- Invalid message termination.
- Controlled message redelivery.
- Durable consumer recovery.
- Automatic broker reconnection.
- Application health and readiness endpoints.
- Runtime processing statistics.
- Graceful shutdown.
- 249 automated unit tests.
- 24 automated integration tests.
- Automated code coverage quality gates.

The current processing implementation logs validated telemetry events. Persistent database-backed processing is planned for future development.

See:

- [Telemetry Processing Service](services/telemetry-processing-service/README.md)
- [Unit Test Verification](docs/verification/telemetry-processing-unit-test-verification.md)
- [Integration Test Verification](docs/verification/telemetry-processing-integration-test-verification.md)
- [Broker Interruption Verification](docs/verification/telemetry-processing-broker-interruption-verification.md)

## Automated Testing and Quality

### Java Module Regression Verification

Latest regression verification date: December 8, 2026.

The original Sprint 2 acceptance regression successfully verified 335 automated tests.

Following an AI-assisted code review, six additional simulation engine tests were introduced, and the complete Java module regression suite was executed again.

| Component | Unit tests | Integration tests | Total |
|---|---:|---:|---:|
| Shared Event Contracts | 14 | 0 | 14 |
| Mobile Unit Simulator | 53 | 1 | 54 |
| Telemetry Processing Service | 249 | 24 | 273 |
| **Total** | **316** | **25** | **341** |

All 341 distinct automated tests passed across four successful Maven builds, with no failures or errors.

The simulator integration test was intentionally skipped during the default simulator build and successfully executed separately.

All three isolated messaging environments were verified.

The observed development environment state remained unchanged, original durable consumer states were preserved, and no temporary test consumers remained.

The isolated test containers were stopped successfully while retaining their persistent data volumes for future regression verification.

All Telemetry Processing Service code coverage metrics remained unchanged following the code review corrections.

Verification reports:

- [Sprint 2 Final Regression Verification](docs/verification/sprint-02-final-regression-verification.md) — original 335-test acceptance baseline.
- [Sprint 2 Code Review Verification](docs/verification/sprint-02-code-review-verification.md) — post-review 341-test regression verification.

### Telemetry Processing Service Code Coverage

| Metric | Coverage | Required minimum |
|---|---:|---:|
| Instruction coverage | 93.60% | 90% |
| Line coverage | 92.15% | 90% |
| Branch coverage | 97.66% | 95% |

All mandatory coverage quality gates passed.

The reported coverage represents unit test execution.

### Resilience Verification

The telemetry processing pipeline was verified against
controlled broker interruption on December 6, 2026.

Verified behavior includes:

- Automatic NATS reconnection.
- Durable consumer state preservation.
- Continued application process availability.
- Recovery of active telemetry consumption.
- Correct liveness and readiness behavior.
- Successful processing and acknowledgment of 100 telemetry events across the interruption and recovery scenario.
- Graceful application shutdown.

The broker interruption was initiated after the initial
event batch had been acknowledged.

Recovery during in-flight transactional processing remains
unverified.

These results establish a functional messaging foundation.
They do not constitute production high-availability
certification or exactly-once processing guarantees.

### AI-Assisted Code Review and Verification

Project SITUATION explores AI-assisted software engineering as part of a structured, architecture-driven development process.

AI assistance supports architectural analysis, implementation, documentation, test design, troubleshooting and code review.

Engineering decisions, acceptance criteria and final verification remain under human responsibility.

During the Sprint 2 pull request review, GitHub Copilot identified three implementation issues:

- Two XML declaration compatibility defects in Maven project files.
- One simulation movement edge case affecting small geographic simulation areas.

All three findings were independently investigated, reproduced and corrected.

The simulation movement correction followed a test-driven defect resolution process:

1. Analyze the reported defect.
2. Reproduce the defect using a deterministic regression test.
3. Implement an initial correction.
4. Investigate remaining failures.
5. Refine the implementation.
6. Verify the corrected behavior.
7. Extend regression test coverage.
8. Execute the complete Java module regression suite.
9. Verify code coverage and infrastructure state.
10. Document the results and remaining limitations.

The first simulation correction did not fully resolve the reported behavior. Further diagnostic analysis revealed repetitive boundary movement patterns, which were addressed through an additional refinement of the movement algorithm.

The final verification results were:

| Verification | Result |
|---|---:|
| Code review findings corrected | 3/3 |
| Additional regression tests | 6 |
| Automated tests passed | 341/341 |
| Successful Maven builds | 4/4 |
| Code coverage quality gates | 3/3 |
| Infrastructure verification checks | 12/12 |
| Environment cleanup checks | 6/6 |

AI-generated findings and proposed corrections are treated as engineering hypotheses that require independent verification rather than automatically accepted solutions.

The complete review process, including unsuccessful intermediate results, corrective actions, verification evidence and known limitations, is documented in the [Sprint 2 Code Review Verification Report](docs/verification/sprint-02-code-review-verification.md).

## Technology Stack

| Area | Technology | Status |
|---|---|---|
| Desktop client | C++20, Qt 6, QML | Prototype implemented |
| Desktop build system | CMake, Ninja | Implemented |
| Geospatial UI | Qt Location, OpenStreetMap | Prototype |
| Backend | Java 21, Spring Boot | Initial implementation |
| Messaging | NATS JetStream | Implemented |
| Event schemas | Protocol Buffers | Implemented |
| Java build system | Apache Maven | Implemented |
| Automated testing | JUnit, Mockito, Maven Failsafe | Implemented |
| Code coverage | JaCoCo | Implemented |
| Database | PostgreSQL 18.7, PostGIS 3.7.0 | Infrastructure implemented and verified |
| Infrastructure | Docker, Docker Compose | Implemented |
| Architecture | C4 Model, ADRs | In use |
| Monitoring | Spring Boot Actuator | Initial implementation |
| CI/CD | GitHub Actions | Initial Maven CI implemented |

## Repository Structure

```text
project-situation/
├── clients/
│   └── desktop-qt/
├── services/
│   └── telemetry-processing-service/
├── simulators/
│   └── mobile-unit-simulator/
├── schemas/
│   ├── proto/
│   └── pom.xml
├── infrastructure/
│   ├── docker-compose.yml
│   └── nats/
├── docs/
│   ├── architecture/
│   ├── requirements/
│   ├── adr/
│   ├── diagrams/
│   ├── planning/
│   └── verification/
└── README.md
```

## Getting Started

### Desktop Operator Client

The desktop client requires:

- C++20 compatible compiler.
- Qt 6.10 or later.
- Qt Quick.
- Qt Location.
- Qt Positioning.
- CMake.
- Ninja.

Open `clients/desktop-qt/CMakeLists.txt` in Qt Creator, configure the appropriate desktop kit, build and run.

### Distributed Telemetry Pipeline

The Java-based telemetry pipeline requires:

- Java Development Kit 21.
- Apache Maven.
- Docker and Docker Compose.
- NATS CLI.

All commands below assume execution from the repository root unless otherwise specified.

#### 1. Start Messaging Infrastructure

```bash
docker compose -f infrastructure/docker-compose.yml up -d
```

Initialize JetStream resources:

```bash
bash infrastructure/nats/scripts/bootstrap.sh
```

Verify JetStream health:

```bash
curl -fsS \
  'http://127.0.0.1:8222/healthz?js-enabled-only=true'
```

#### 2. Build Shared Event Contracts

```bash
mvn -f schemas/pom.xml clean install
```

#### 3. Start Telemetry Processing Service

```bash
RUNTIME_AUTO_STARTUP=true \
TELEMETRY_LOG_LEVEL=DEBUG \
mvn -f services/telemetry-processing-service/pom.xml spring-boot:run
```

The application exposes its health endpoint at:

`http://127.0.0.1:8081/actuator/health`

#### 4. Start Mobile Unit Simulator

Using a separate terminal from the repository root:

```bash
MOBILE_UNIT_COUNT=10 \
UPDATE_INTERVAL_MS=1000 \
MAX_TICKS=5 \
mvn -f simulators/mobile-unit-simulator/pom.xml compile exec:java
```

The simulator publishes 50 synthetic mobile unit position events.

The Telemetry Processing Service consumes, validates, processes and acknowledges the published events.

Existing unprocessed telemetry events may also be consumed.

For detailed configuration, testing and troubleshooting instructions, refer to the component-specific documentation.

## Architecture Documentation

Project SITUATION follows an architecture-driven development approach.

Architecture documentation is maintained using the C4 model and Architecture Decision Records.

The documentation includes:

- Project vision and scope.
- Functional requirements.
- Non-functional requirements.
- Quality attributes.
- System context and container architecture.
- Architecture Decision Records.
- Messaging architecture.
- Requirements traceability.
- Sprint completion reports.
- Development backlog.
- Verification evidence.

Documentation directories:

- [Architecture](docs/architecture/)
- [Requirements](docs/requirements/)
- [Architecture Decision Records](docs/adr/)
- [Verification Reports](docs/verification/)
- [Planning](docs/planning/)

### Sprint 2 Acceptance Documentation

Sprint 2 was technically accepted on December 8, 2026.

- [Sprint 2 Completion Report](docs/planning/sprint-02-completion-report.md)
- [Final Regression Verification](docs/verification/sprint-02-final-regression-verification.md)
- [Code Review Verification](docs/verification/sprint-02-code-review-verification.md)
- [Requirements Traceability Matrix](docs/requirements/requirements-traceability-matrix.md)
- [Development Backlog](docs/planning/development-backlog.md)

The subsequent AI-assisted code review and post-review
regression verification were completed on December 8, 2026.

All identified review findings were corrected, and all
341 automated Java module tests passed.

The requirements traceability matrix covers 30 system-level
requirements. The development backlog contains 52 identified
development and verification activities.

Technical acceptance applies to the implemented event messaging
foundation, not the complete system or MVP.

Sprint 2 was successfully integrated into the main branch
on December 10, 2026, through pull request #2.

All ten sprint development commits were preserved through
merge commit `5fde139`.

The resulting main branch was verified to contain the same
repository content as the accepted development branch.

The release version for the completed event messaging
foundation is `v0.4.0`.

## Planned Development

### Proposed Sprint 3 — Operational State and Persistence Foundation

The proposed next sprint extends the verified event messaging
pipeline with persistent operational state.

Potential development objectives include:

- PostgreSQL and PostGIS infrastructure (completed).
- Database ownership and access boundaries (completed).
- Operational state data model.
- Transactional event processing.
- Persistent event identifier tracking.
- Transactional idempotency.
- Mobile unit state persistence.
- Event ordering and stale telemetry protection.
- Database integration and failure recovery verification.

The final Sprint 3 scope and acceptance criteria will be
established before implementation.

### Longer-Term Development

Future development areas include:

- PostgreSQL and PostGIS persistence.
- Persistent telemetry processing.
- Transactional event deduplication and idempotency.
- Situational state management.
- REST and WebSocket APIs.
- Distributed backend integration with the Qt Operator Client.
- Additional telemetry event processing.
- Distributed sensor simulators.
- Alert management.
- Historical event processing.
- Authentication and authorization.
- Extended monitoring and observability.
- Automated CI/CD pipelines.
- Performance and resilience verification.

## Known Limitations

- The Qt Operator Client currently uses local simulation.
- The distributed telemetry pipeline is not yet connected to the desktop client.
- Persistent JetStream event storage is implemented with bounded retention.
- Database-backed telemetry history and persistent operational state are not implemented.
- The current telemetry processor validates and logs accepted position events.
- Only mobile unit position telemetry is implemented throughout the distributed pipeline.
- Persistent event deduplication and transactional idempotency are not implemented.
- Exactly-once processing is not guaranteed.
- Automatic dead-letter queue processing is not implemented.
- Messaging infrastructure currently uses local single-node NATS environments.
- Recovery during in-flight transactional processing has not been verified.
- System-level throughput and latency requirements have not been verified.
- Production authentication, authorization and TLS are not implemented.
- Production-scale performance and high availability have not been verified.
- Map tile provider configuration requires further work.
- Offline map support is not implemented.
- Automated CI/CD integration is planned.
- Simulator boundary handling uses a heuristic movement algorithm.
- Nonzero displacement between consecutive simulated position observations is not guaranteed.
- Simulation movement is limited to 1,000 substeps per mobile unit per tick.
- Extremely small simulation areas may introduce numerical precision limitations.
- Worst-case aggregate simulation workload has not been benchmarked.

## Disclaimer

This project is an experimental software engineering and architecture project.

All operational data is synthetic.

It is not intended for operational use in safety-critical environments.

## License

Copyright © 2026 Sami Puttonen.

**All rights reserved.**

Project SITUATION is an independently maintained personal software
engineering and architecture portfolio project.

The source code and documentation are made available for inspection
and evaluation. Public availability does not constitute the granting
of an open-source license.

Third-party software, libraries, tools, services, and data remain
subject to their respective licenses and applicable terms.

For further information, see:

- [Project Copyright and Usage Notice](LICENSE.md)
- [Third-Party Notices and Attribution](THIRD-PARTY-NOTICES.md)
