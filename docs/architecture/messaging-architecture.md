# Messaging Architecture

## 1. Purpose
This document defines the messaging architecture, subject naming conventions and event communication principles for Project SITUATION.
The architecture supports asynchronous communication between independently deployable components using NATS JetStream and Protocol Buffers.

## 2. Architectural Principles
- Asynchronous communication between backend components.
- Persistent delivery of operational events.
- Explicit producer and consumer acknowledgements.
- At-least-once delivery with idempotent processing.
- Versioned event contracts.
- Loose coupling between producers and consumers.
- Independently deployable services.
- Observable messaging infrastructure.
- Support for on-premises deployment.

## 3. Messaging Technology
NATS JetStream provides persistent event messaging.

Protocol Buffers provides the serialization format for application events.

Core NATS may be used for explicitly defined non-persistent communication where message loss is acceptable.

Operational telemetry shall be published through JetStream.

## 4. Subject Naming Convention
Subjects shall follow this structure:

`situation.<domain>.<entity>.<event>.v<major>`

### Subject Components
| Component | Description |
|---|---|
| Namespace | Project SITUATION namespace |
| Domain | Functional event domain |
| Entity | Entity type associated with the event |
| Event | Event type |
| Version | Major version of the event contract |

### Naming Rules
- Use lowercase ASCII characters.
- Separate subject tokens using periods.
- Use stable and descriptive domain and entity names.
- Do not include spaces.
- Do not include sensitive information.
- Do not include individual entity identifiers in subjects unless explicitly justified by an architectural decision.
- Include the major event contract version as the final token.
- Wildcards shall be used for subscriptions and stream filters, not concrete published subjects.

## 5. Event Domains
| Domain | Responsibility |
|---|---|
| telemetry | Raw observations from mobile units and sensors |
| state | Processed operational state changes |
| alert | Operational alert lifecycle events |

Additional domains shall be introduced when justified by functional requirements.

## 6. Initial Subject Catalogue
| Subject | Description |
|---|---|
| situation.telemetry.mobileunit.position.v1 | Mobile unit position observation |
| situation.telemetry.mobileunit.status.v1 | Mobile unit status observation |
| situation.telemetry.mobileunit.battery.v1 | Mobile unit battery observation |
| situation.telemetry.sensor.temperature.v1 | Sensor temperature observation |
| situation.telemetry.sensor.status.v1 | Sensor status observation |
| situation.state.mobileunit.updated.v1 | Processed mobile unit state update |
| situation.state.sensor.updated.v1 | Processed sensor state update |
| situation.alert.threshold.raised.v1 | Threshold violation alert |
| situation.alert.connectivity.raised.v1 | Connectivity alert |
| situation.alert.incident.acknowledged.v1 | Alert acknowledgement |

The catalogue represents the initial target architecture. Individual event contracts shall be finalized during schema design.

## 7. JetStream Streams

### TELEMETRY

Status: Provisioned and manually verified.
| Parameter | Value |
|---|---|
| Stream name | TELEMETRY |
| Subject filter | situation.telemetry.> |
| Storage | File |
| Retention | Limits |
| Discard policy | Old |
| Maximum age | 24 hours |
| Maximum storage | 256 MiB |
| Replicas | 1 |
| Duplicate window | 2 minutes |

### Planned Streams

| Stream | Subject filter | Status |
|---|---|---|
| STATE | situation.state.> | Planned |
| ALERTS | situation.alert.> | Planned |

Retention and delivery requirements for planned streams shall be defined separately.

Stream subject filters shall not overlap unintentionally.

## 8. Consumers

### TELEMETRY_PROCESSOR

Status: Provisioned and manually verified.
| Parameter | Value |
|---|---|
| Stream | TELEMETRY |
| Consumer name | TELEMETRY_PROCESSOR |
| Consumer mode | Durable Pull |
| Filter subject | situation.telemetry.> |
| Deliver policy | All |
| Acknowledgement policy | Explicit |
| Acknowledgement timeout | 30 seconds |
| Maximum delivery attempts | 5 |
| Maximum pending acknowledgements | 1000 |
| Replay policy | Instant |

Independent logical consumers requiring their own copy of an event shall use separate durable consumers.

Replicas of the same logical processing service may share a durable pull consumer.

## 9. Event Contracts
Application events shall use Protocol Buffers.

Event contracts shall define:
- Globally unique event identifier.
- Event type.
- Event contract version.
- Event occurrence timestamp.
- Event source.
- Relevant entity identifier.
- Domain-specific payload.

Correlation identifiers and additional metadata shall be introduced where required.

The exact schema structure shall be defined during Protocol Buffers schema design.

## 10. Event Versioning
Backward-compatible schema changes should retain the existing subject major version.
Breaking event contract changes shall introduce a new major version.
Producers and consumers shall support an explicitly defined migration strategy when incompatible event versions coexist.
Removed Protocol Buffers field numbers and names shall be reserved where applicable.

## 11. Delivery and Processing Semantics
Persistent events shall use JetStream publish acknowledgements.
Producers shall preserve event identifiers across retries and should use the Nats-Msg-Id header for broker-side deduplication.
Consumers shall acknowledge events only after successful processing.
Database-backed consumers shall implement transactional idempotency as defined in ADR-0007.
Global event ordering is not guaranteed. Consumers shall tolerate duplicate deliveries and relevant out-of-order events.
At-least-once delivery is subject to configured retention, storage and delivery limits.

## 12. Failure Management
Transient failures shall be eligible for retry or redelivery.
Permanently failed events and exhausted delivery attempts shall be observable.
The detailed retry, quarantine and recovery policies remain to be defined.
Maximum delivery attempts do not automatically move failed events to a dead-letter stream.
Reliable publication of derived events following database transactions requires a separately defined consistency mechanism.

## 13. Infrastructure Provisioning
Stream and consumer configurations are maintained as version-controlled JSON files under `infrastructure/nats`.
The bootstrap script provisions missing resources without intentionally replacing existing streams or consumers.
Existing resource configurations are not automatically reconciled with version-controlled configuration files.

## 14. Development Limitations
The initial development environment uses a single NATS server with file-backed storage.
The current configuration does not provide high availability, production authentication, transport encryption or disaster recovery.
Initial retention, acknowledgement and delivery settings are development defaults rather than validated production capacity limits.
Temporary JSON smoke-test payloads are not part of the application event contract.

## 15. Related Architecture Decisions
- ADR-0002: Adopt NATS JetStream for Event Messaging
- ADR-0003: Use Protocol Buffers for Event Serialization
- ADR-0007: Adopt At-Least-Once Delivery and Idempotent Processing
- ADR-0008: Adopt Docker Compose for Local Infrastructure

## 16. Open Architecture Questions
- Derived event publication and transactional outbox.
- Failed event quarantine and recovery.
- Event ordering and stale state prevention.
- Production stream retention and storage sizing.
- Authentication and subject-level authorization.
- Transport encryption.
- High availability and disaster recovery.
- Event replay and processed event identifier retention.

## Producer Implementation Status

The initial Mobile Unit Simulator has been implemented using Java 21, the NATS Java Client and shared Protocol Buffers event contracts.

The simulator publishes binary position observations to:

```text
situation.telemetry.mobileunit.position.v1
```

Each publication includes:

- A globally unique event identifier.
- Event type and schema version.
- Observation timestamp.
- Source identifier.
- Mobile unit identifier.
- Geographic coordinates.
- Content-Type header.
- Nats-Msg-Id header derived from the event identifier.

Successful publication is confirmed through a synchronous JetStream publish acknowledgement.

Broker-side duplicate detection has been verified through an automated integration test that publishes the same event twice and confirms that only one message is persisted.

The producer currently uses a fail-fast strategy when publication fails. Automatic retries and durable local buffering are planned improvements.

The current implementation does not guarantee delivery of observations that fail before receiving a publish acknowledgement.

Consumer-side idempotency and transactional processing remain separate architectural responsibilities.

### Verification References

- [Mobile Unit Simulator](../../simulators/mobile-unit-simulator/README.md)
- [Simulator Verification Report](../verification/mobile-unit-simulator-verification.md)
