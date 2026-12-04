cat > README.md <<'EOF'
# Project SITUATION

## Distributed Real-Time Situational Awareness Platform

Project SITUATION is an experimental software platform
for real-time situational awareness, distributed systems
and event-driven architecture.

The platform is designed for civilian emergency response,
infrastructure monitoring and operational coordination
using synthetic and simulated data.

## Project Objectives

- Distributed and event-driven architecture
- Real-time telemetry processing
- Interactive geospatial visualization
- Asynchronous communication
- Resilience and fault tolerance
- On-premises deployment
- Maintainable software architecture
- Automated testing and continuous integration

## Current Status
Version: 0.3.0
Phase: Early development

### Mobile Unit Simulator

**Status: Implemented and verified**

The Java-based Mobile Unit Simulator generates synthetic mobile unit position telemetry and publishes Protocol Buffers events to NATS JetStream.

Implemented capabilities include:

- Configurable and deterministic geographic simulation.
- Continuous and finite execution.
- Shared Protocol Buffers event contracts.
- JetStream publish acknowledgements.
- Broker-side duplicate detection.
- Graceful shutdown.
- 47 automated unit tests.
- One automated JetStream integration test.

The simulator provides the first operational telemetry producer for the distributed Project SITUATION architecture.

See:

- [Mobile Unit Simulator](simulators/mobile-unit-simulator/README.md)
- [Simulator Verification Report](docs/verification/mobile-unit-simulator-verification.md)


### Implemented Features

- Native desktop operator application
- C++20 and Qt Quick / QML
- Mobile unit domain model
- Reactive C++ data model
- Local mobile unit simulation
- Dynamic position and status updates
- Interactive OpenStreetMap-based visualization
- Mobile unit selection
- Selected unit details
- Map centering on selected units

### Planned Features

- Java and Spring Boot backend
- REST and WebSocket APIs
- NATS JetStream event messaging
- Protocol Buffers event schemas
- PostgreSQL and PostGIS persistence
- Distributed telemetry simulators
- Alert management
- Historical event processing
- Authentication and authorization
- Monitoring and observability

## Technology Stack

| Area | Technology | Status |
| --- | --- | --- |
| Desktop client | C++20, Qt 6, QML | Implemented |
| Build system | CMake, Ninja | Implemented |
| Geospatial UI | Qt Location, OpenStreetMap | Prototype |
| Backend | Java, Spring Boot | Planned |
| Messaging | NATS JetStream | Planned |
| Event schemas | Protocol Buffers | Planned |
| Database | PostgreSQL, PostGIS | Planned |
| Infrastructure | Docker Compose | Planned |
| Architecture | C4 Model, ADR | Planned |
| CI/CD | GitHub Actions | Planned |

## Repository Structure

    project-situation/
    ├── .github/workflows/
    ├── clients/
    │   └── desktop-qt/
    ├── services/
    ├── simulators/
    ├── schemas/
    ├── infrastructure/
    ├── docs/
    │   ├── architecture/
    │   ├── requirements/
    │   ├── adr/
    │   └── diagrams/
    └── tests/

## Getting Started

The desktop client requires:

- C++20 compatible compiler
- Qt 6.10 or later
- Qt Quick
- Qt Location
- Qt Positioning
- CMake
- Ninja

Open clients/desktop-qt/CMakeLists.txt in Qt Creator,
configure the appropriate desktop kit, build and run.

## Known Limitations

- Telemetry is currently simulated locally.
- Distributed backend services are not yet implemented.
- Map tile provider configuration requires further work.
- Offline map support is not yet implemented.

## Architecture Documentation

Architecture documentation will be maintained using
the C4 model and Architecture Decision Records (ADRs).

## Disclaimer

This project is an experimental software engineering
and architecture project. All operational data is
synthetic. It is not intended for operational use
in safety-critical environments.

## License

To be determined.
EOF
