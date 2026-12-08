# ADR-0002 – Adopt NATS JetStream for Event Messaging

## Status
Accepted

## Date
2026-12-04

## Context
Project SITUATION is a distributed, event-driven situational awareness platform that collects, processes, and visualizes real-time operational information.
The system consists of independently deployable applications and services that communicate through asynchronous events.
Mobile unit and sensor simulators generate telemetry events containing position, status, and sensor measurement information.
Backend services consume these events, maintain operational state, generate alerts, and distribute processed operational information.
The messaging infrastructure must support reliable asynchronous communication, temporary consumer unavailability, event persistence, and event replay.
The platform must support on-premises deployment without requiring external cloud services.
The initial development environment has limited computational resources.

## Decision Drivers
- Support asynchronous event-driven communication.
- Minimize coupling between event producers and consumers.
- Support near-real-time telemetry processing.
- Support durable event persistence.
- Support event replay and recovery.
- Support at-least-once message delivery.
- Support independently deployable services.
- Support on-premises deployment.
- Minimize infrastructure and operational complexity.
- Provide suitable client libraries for Java and native applications.
- Support incremental development and automated integration testing.

## Considered Options

### Option 1 – NATS Core
NATS Core provides lightweight subject-based publish/subscribe messaging.

Advantages:
- Low operational complexity.
- Lightweight messaging infrastructure.
- Flexible subject-based routing.
- Suitable for transient real-time communication.

Disadvantages:
- No built-in persistent event streams.
- At-most-once delivery semantics.
- No durable consumer state.
- No historical event replay.

NATS Core alone does not satisfy the durable messaging requirements of Project SITUATION.

### Option 2 – NATS JetStream
NATS JetStream extends NATS with persistent streams, durable consumers, acknowledgements, and event replay.

Advantages:
- Persistent event streams.
- Durable consumer state.
- At-least-once delivery support.
- Configurable message retention.
- Event replay and redelivery.
- Subject-based routing.
- Relatively lightweight infrastructure.
- Support for standalone and clustered deployments.
- Suitable Java client library.

Disadvantages:
- Requires explicit stream and consumer configuration.
- Duplicate event delivery must be considered.
- Retention policies require careful configuration.
- Production-grade availability requires additional infrastructure.
- Less extensive stream-processing ecosystem than Apache Kafka.

### Option 3 – Apache Kafka
Apache Kafka provides distributed event streaming with persistent partitioned logs.

Advantages:
- High-throughput event streaming.
- Durable event storage and replay.
- Mature Java ecosystem.
- Extensive stream-processing and integration capabilities.
- Strong scalability characteristics.

Disadvantages:
- Greater operational complexity for the initial project scope.
- Additional partitioning and consumer-group design considerations.
- Potentially higher resource requirements in the local development environment.

Apache Kafka remains a viable alternative if future scalability or event-processing requirements justify its adoption.

### Option 4 – RabbitMQ
RabbitMQ provides message-oriented middleware with flexible routing, queues, acknowledgements, and stream capabilities.
Advantages:
- Mature messaging ecosystem.
- Flexible message routing.
- Reliable queue-based communication.
- Consumer acknowledgements.
- Persistent messages and stream support.
- Extensive client library support.

Disadvantages:
- Additional topology and routing configuration.
- Queue and stream semantics require separate design considerations.
- Less direct alignment with the proposed subject-based event architecture.

### Option 5 – MQTT-Based Messaging
MQTT is a lightweight publish/subscribe protocol commonly used in IoT environments.
Advantages:
- Lightweight communication protocol.
- Suitable for constrained devices and networks.
- Multiple quality-of-service levels.
- Broad device and broker support.

Disadvantages:
- Historical event replay is not a standard MQTT capability.
- Persistence and recovery capabilities depend on the selected broker.
- Additional infrastructure may be required for backend event-stream processing.

MQTT may be introduced later as an integration protocol for external sensor devices.

## Decision
Project SITUATION adopts NATS JetStream as its primary asynchronous event messaging infrastructure.

NATS JetStream shall provide:
- Subject-based event routing.
- Persistent event streams.
- Durable consumers.
- Explicit consumer acknowledgements.
- Message redelivery.
- Configurable retention policies.
- Event replay capabilities.

Durable events shall be published using the JetStream publishing interface, with publication acknowledgements verified by producers.
Consumers shall acknowledge events only after successful processing.
The initial implementation shall use at-least-once delivery semantics.
Consumers shall be designed to tolerate duplicate event delivery.
The initial development environment shall use a standalone NATS server with JetStream enabled and persistent file storage.
Messaging infrastructure shall be managed through Docker Compose.
Production deployment topology, clustering, replication, authentication, and authorization shall be defined separately.

## Rationale
NATS JetStream provides an appropriate balance between reliable event delivery, architectural flexibility, operational simplicity, and local development resource requirements.
Its subject-based messaging model aligns with the event-driven architecture defined in the Project SITUATION C4 container model.
Persistent streams and durable consumers support recovery from temporary consumer unavailability without requiring direct communication between event producers and consumers.
The initial project does not require the scale or extensive stream-processing ecosystem that would justify the additional complexity of Apache Kafka.
NATS JetStream enables incremental implementation while preserving the option to introduce clustering and additional messaging capabilities as the system evolves.

## Consequences

### Positive Consequences
- Reduced coupling between distributed components.
- Independent producer and consumer lifecycles.
- Persistent telemetry event storage within configured retention limits.
- Support for event replay and consumer recovery.
- Simplified local infrastructure deployment.
- Support for asynchronous integration testing.
- Clear separation between event production and event processing.

### Negative Consequences
- Duplicate event delivery is possible.
- Consumers require idempotent processing strategies.
- Stream retention and storage limits must be explicitly configured.
- Messaging infrastructure becomes a critical system dependency.
- A standalone broker represents a single point of failure.
- Operational monitoring and recovery procedures are required.

### Mitigation Measures
- Assign unique identifiers to events.
- Use explicit consumer acknowledgements.
- Implement idempotent event processing.
- Configure bounded retention and storage limits.
- Define retry and redelivery policies.
- Monitor stream and consumer health.
- Test temporary consumer and broker unavailability.
- Evaluate clustered deployment when availability requirements justify it.
- Define authentication, authorization, and encrypted communication before production deployment.

## Related Architecture Decisions
- [ADR-0001 – Adopt a Monorepo Structure](0001-monorepo.md)
- [ADR-0003 – Use Protocol Buffers for Event Serialization](0003-protocol-buffers.md)
- [ADR-0007 – Adopt At-Least-Once Delivery and Idempotent Processing](0007-at-least-once-delivery.md)
- [ADR-0008 – Adopt Docker Compose for Local Infrastructure](0008-docker-compose.md)

## Related Documentation
- [Software Architecture](../architecture/README.md)
- [C4 Architecture Model](../architecture/workspace.dsl)
- [Functional Requirements](../requirements/functional-requirements.md)
- [Non-functional Requirements](../requirements/non-functional-requirements.md)

## Review Conditions
This decision shall be reconsidered if:

- Measured messaging performance fails to satisfy system requirements.
- Event retention requirements exceed practical JetStream storage capabilities.
- Availability requirements cannot be satisfied by the selected deployment topology.
- Advanced stream-processing requirements justify alternative infrastructure.
- Integration requirements introduce incompatible messaging constraints.
- Operational complexity becomes disproportionate to the benefits.

Any replacement decision shall be documented in a new ADR that supersedes this record.

## References
- NATS Documentation: https://docs.nats.io/
- NATS JetStream: https://docs.nats.io/nats-concepts/jetstream
- Apache Kafka: https://kafka.apache.org/
- RabbitMQ: https://www.rabbitmq.com/
- MQTT: https://mqtt.org/
