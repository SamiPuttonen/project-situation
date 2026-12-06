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

The catalogue represents the initial target architecture.

Protocol Buffers contracts have been implemented for the five telemetry event types. Mobile unit position events are currently supported by both the producer and consumer implementations.

The state and alert event domains remain part of the planned architecture.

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
| STATE | situation.state.> |  Provisioned and verified through manual and automated integration testing. |
| ALERTS | situation.alert.> |  Provisioned and verified through manual and automated integration testing. |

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

The initial Protocol Buffers event contracts have been implemented under `schemas/proto/situation/`.

The shared event metadata includes an optional correlation identifier.

The implemented contracts provide the foundation for versioned telemetry communication between independently deployable producers and consumers.

See the [Shared Event Contracts](../../schemas/) for the current schema definitions.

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

## Consumer Implementation Status

The initial Telemetry Processing Service has been implemented using Java 21, Spring Boot, the NATS Java Client and shared Protocol Buffers event contracts.

The service binds to the existing `TELEMETRY_PROCESSOR` durable pull consumer on the `TELEMETRY` stream.

The current implementation supports the following subject:

```text
situation.telemetry.mobileunit.position.v1
```

### Processing Responsibilities

The consumer implementation separates the following responsibilities:

- JetStream message retrieval.
- Protocol Buffers event deserialization.
- Event metadata and telemetry validation.
- Telemetry processing.
- Message acknowledgment and failure handling.
- Consumer worker lifecycle management.
- Runtime statistics.
- Application health and readiness monitoring.

The current processing implementation logs validated telemetry events without modifying persistent application state.

### Message Settlement

| Processing outcome | JetStream action |
|---|---|
| Successful processing | ACK |
| Malformed event payload | TERM |
| Invalid event metadata or telemetry data | TERM |
| Unsupported event subject | TERM |
| Processing failure | Delayed NAK |

Successful processing is followed by explicit message acknowledgment.

Processing failures request redelivery using a five-second delay.

Invalid and unsupported messages are terminated for the relevant durable consumer. The original messages remain subject to the configured stream retention policy.

The current implementation does not automatically transfer permanently failed events to a quarantine or dead-letter stream.

Message settlement failures are not treated as successful processing confirmations. Local acknowledgment invocation does not independently guarantee broker-confirmed acknowledgment.

### Consumer Lifecycle

The consumer worker uses bounded pull batches and configurable fetch timeouts.

Automatic worker startup is disabled by default and can be enabled through application configuration.

The application supports graceful consumer shutdown and automatic NATS reconnection following interruption of an established connection.

Initial NATS connection establishment follows a fail-fast strategy.

### Resilience and Operational Behavior

The following messaging scenarios have been verified:

- Successful message processing and acknowledgment.
- Invalid message termination.
- Transient processing failure and delayed redelivery.
- Unacknowledged message redelivery.
- Maximum delivery attempts.
- Durable consumer restart and recovery.
- Controlled broker interruption.
- Automatic reconnection and subscription recovery.
- Application liveness and readiness behavior.
- Graceful application shutdown.

During controlled broker interruption, the application process and consumer worker remained running.

Application readiness correctly reported the unavailable broker dependency while application liveness remained healthy.

Telemetry consumption resumed automatically after broker recovery.

### Delivery Guarantees and Limitations

The current implementation follows the at-least-once delivery principles defined in ADR-0007.

Persistent event deduplication and transactional idempotency are not yet implemented.

Broker-side duplicate detection does not replace consumer-side idempotency.

Exactly-once processing is not guaranteed.

The current consumer uses a broad telemetry subject filter but supports only mobile unit position events. Additional telemetry subjects require corresponding processing implementations.

Controlled broker interruption was verified after the initial event batch had been acknowledged. Recovery from interruption during in-flight processing remains outside the verified scope.

### Verification Baseline

Verification date: December 6, 2026.

| Metric | Result |
|---|---:|
| Unit tests passed | 249 |
| Integration tests passed | 24 |
| Instruction coverage | 93.60% |
| Line coverage | 92.15% |
| Branch coverage | 97.66% |

All mandatory code coverage quality gates passed.

The reported coverage represents unit test execution.

### Verification References

- [Telemetry Processing Service](../../services/telemetry-processing-service/README.md)
- [Unit Test Verification](../verification/telemetry-processing-unit-test-verification.md)
- [Integration Test Verification](../verification/telemetry-processing-integration-test-verification.md)
- [Broker Interruption Verification](../verification/telemetry-processing-broker-interruption-verification.md)
