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
| Latest tagged version | v0.3.0 |
| Development phase | Sprint 2 — Event Messaging Foundation |
| Architecture foundation | Completed |
| Event messaging foundation | In progress |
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

### Mobile Unit Simulator

**Status: Implemented and verified**

The Java-based Mobile Unit Simulator generates synthetic mobile unit position telemetry and publishes Protocol Buffers events to NATS JetStream.

Implemented capabilities include:

- Configurable and deterministic geographic simulation.
- Continuous and finite execution.
- Shared Protocol Buffers event contracts.
- JetStream publish acknowledgments.
- Broker-side duplicate detection.
- Graceful shutdown.
- 47 automated unit tests.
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

### Java Module Regression Baseline

Verification date: December 6, 2026.

| Component | Unit tests | Integration tests | Total |
|---|---:|---:|---:|
| Shared Event Contracts | 14 | 0 | 14 |
| Mobile Unit Simulator | 47 | 1 | 48 |
| Telemetry Processing Service | 249 | 24 | 273 |
| **Total** | **310** | **25** | **335** |

All 335 planned automated tests passed.

### Telemetry Processing Service Code Coverage

| Metric | Coverage | Required minimum |
|---|---:|---:|
| Instruction coverage | 93.60% | 90% |
| Line coverage | 92.15% | 90% |
| Branch coverage | 97.66% | 95% |

All mandatory coverage quality gates passed.

The reported coverage represents unit test execution.

### Resilience Verification

The telemetry processing pipeline has been verified against controlled broker interruption.

Verified behavior includes:

- Automatic NATS reconnection.
- Durable consumer state preservation.
- Continued application process availability.
- Recovery of active telemetry consumption.
- Correct liveness and readiness behavior.
- Successful processing and acknowledgment of 100 telemetry events across the interruption and recovery scenario.
- Graceful application shutdown.

These results establish a functional messaging foundation. They do not constitute production high-availability certification or exactly-once processing guarantees.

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
| Database | PostgreSQL, PostGIS | Planned |
| Infrastructure | Docker, Docker Compose | Implemented |
| Architecture | C4 Model, ADRs | In use |
| Monitoring | Spring Boot Actuator | Initial implementation |
| CI/CD | GitHub Actions | Planned |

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
- Verification evidence.

Documentation directories:

- [Architecture](docs/architecture/)
- [Requirements](docs/requirements/)
- [Architecture Decision Records](docs/adr/)
- [Verification Reports](docs/verification/)

## Planned Development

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
- Persistent telemetry storage is not implemented.
- Persistent event deduplication and transactional idempotency are not implemented.
- Exactly-once processing is not guaranteed.
- Automatic dead-letter queue processing is not implemented.
- Messaging infrastructure currently uses local single-node NATS environments.
- Production-scale performance and high availability have not been verified.
- Map tile provider configuration requires further work.
- Offline map support is not implemented.
- Automated CI/CD integration is planned.

## Disclaimer

This project is an experimental software engineering and architecture project.

All operational data is synthetic.

It is not intended for operational use in safety-critical environments.

## License

To be determined.
