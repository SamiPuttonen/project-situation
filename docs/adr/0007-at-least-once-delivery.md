# ADR-0007: Adopt At-Least-Once Delivery and Idempotent Processing

## Status
Accepted

## Date
2026-12-04

## Context
Project SITUATION is a distributed, event-driven situational awareness platform. Its services communicate asynchronously through NATS JetStream.
Network interruptions, application failures, service restarts and lost acknowledgements may cause events to be delivered more than once.
The system must tolerate duplicate event deliveries without introducing inconsistent operational state, duplicate database records or unintended duplicate alerts.

## Decision Drivers
- Reliable asynchronous event delivery.
- Recovery from temporary service failures.
- Consistency of operational data.
- Prevention of duplicate business side effects.
- Support for independently deployable services.
- Predictable failure recovery.
- Operational observability.
- Reasonable implementation complexity.

## Considered Options

### Option 1: At-Most-Once Delivery
Events are delivered without persistent acknowledgement-based recovery.

Advantages:
- Simple implementation.
- Low messaging overhead.

Disadvantages:
- Events may be lost during service interruptions.
- Limited recovery capabilities.
- Unsuitable for reliable telemetry processing.

### Option 2: At-Least-Once Delivery with Idempotent Processing
Events are persisted by the message broker and explicitly acknowledged after successful processing.
Duplicate deliveries are handled by application-level idempotency mechanisms.

Advantages:
- Supports recovery from temporary consumer failures.
- Provides persistent event delivery within configured retention and delivery limits.
- Supports independently deployable consumers.
- Prevents duplicate database side effects when correctly implemented.

Disadvantages:
- Requires explicit acknowledgement management.
- Requires stable event identifiers.
- Requires transactional duplicate detection.
- Introduces additional implementation and testing complexity.

### Option 3: End-to-End Exactly-Once Processing
The system attempts to guarantee that each event produces its intended business effects exactly once across all participating components.

Advantages:
- Simplified conceptual processing semantics.

Disadvantages:
- Increased coordination complexity across messaging and database boundaries.
- Additional infrastructure and implementation requirements.
- Broker-level deduplication alone cannot guarantee exactly-once business effects.

## Decision
Project SITUATION shall adopt at-least-once event delivery combined with idempotent application-level processing.
The following principles shall apply:
1. Events shall contain a globally unique and stable event identifier.
2. Producers shall use JetStream publish acknowledgements for persistent events.
3. Retries of the same logical event shall reuse its original event identifier.
4. Producers should use the event identifier as the Nats-Msg-Id header to enable broker-side deduplication.
5. Consumers shall use durable JetStream consumers with explicit acknowledgements.
6. Events shall be acknowledged only after successful processing.
7. Database-backed consumers shall record processed event identifiers and associated business state changes within the same database transaction.
8. Database uniqueness constraints shall prevent concurrent duplicate processing.
9. Previously processed events shall be acknowledged without repeating their business effects.
10. Transient processing failures shall remain eligible for retry or redelivery.
11. Permanently failed events shall be observable and handled through an explicitly defined failure management policy.

For database-backed processing, the event identifier shall be claimed atomically using a database uniqueness constraint before applying business state changes.
If the transaction fails, both the event identifier claim and associated state changes shall be rolled back.
If the transaction succeeds but acknowledgement fails, subsequent deliveries shall be recognized as duplicates.

## Rationale
At-least-once delivery provides a practical balance between reliability, implementation complexity and operational requirements.
NATS JetStream supports persistent streams, durable consumers, explicit acknowledgements and message redelivery.
Application-level idempotency is required because messaging acknowledgements and database transactions do not share a single atomic transaction boundary.
Broker-side deduplication is an additional optimization, not a replacement for application-level idempotency.

## Initial Development Configuration
- Consumer mode: Durable Pull Consumer
- Acknowledgement policy: Explicit
- Acknowledgement timeout: 30 seconds
- Maximum delivery attempts: 5
- Maximum pending acknowledgements: 1000
- Producer deduplication window: 2 minutes
- Stream retention: Limits
- Stream maximum age: 24 hours

These values are initial development defaults and shall be reviewed against measured workload characteristics.

## Verification
The following messaging capabilities were verified manually on 2026-12-04 using NATS Server 2.15.3 and NATS CLI 0.5.2:

- Core NATS publish/subscribe communication.
- Subject-based wildcard filtering.
- Core NATS offline subscriber behavior.
- JetStream persistent event storage.
- Publisher acknowledgements.
- Durable consumer delivery.
- Explicit consumer acknowledgements.
- Message redelivery after a missing acknowledgement.
- Event retention after acknowledgement.
- Stream and consumer recovery after container recreation.
- Isolation between development and temporary test environments.

During the redelivery test, two stored events resulted in three consumer deliveries. Both events were eventually acknowledged.

Application-level idempotency and transactional duplicate prevention remain to be implemented and verified through integration tests.

## Consequences

### Positive
- Improved resilience against temporary service failures.
- Predictable acknowledgement and retry behavior.
- Reduced risk of duplicate business side effects.
- Support for asynchronous and independently deployable services.

### Negative
- Additional database storage for processed event identifiers.
- Increased application implementation complexity.
- Additional failure scenarios requiring integration testing.
- Potential duplicate deliveries and out-of-order processing.

### Mitigation
- Use stable event identifiers and database uniqueness constraints.
- Monitor processing failures, acknowledgement timeouts and redeliveries.
- Define retention policies for processed event identifiers based on the supported replay and retry horizon.
- Introduce a failure management strategy for events exceeding their delivery limit.
- Test concurrent duplicate deliveries and failures occurring between database commit and message acknowledgement.
- Evaluate the transactional outbox pattern for reliable publication of derived events.

## Related Decisions
- ADR-0002: Adopt NATS JetStream for Event Messaging
- ADR-0003: Use Protocol Buffers for Event Serialization
- ADR-0006: Define Database Ownership and Access Boundaries
- ADR-0008: Adopt Docker Compose for Local Infrastructure

## Review Conditions
This decision shall be reviewed if:
- Processing throughput or latency requirements cannot be achieved.
- Duplicate detection introduces unacceptable database overhead.
- Event replay requirements change significantly.
- Stronger ordering guarantees become necessary.
- Stream retention or retry policies no longer meet operational requirements.
- Additional external side effects require stronger consistency mechanisms.
