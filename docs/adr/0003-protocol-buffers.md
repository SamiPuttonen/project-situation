# ADR-0003 – Use Protocol Buffers for Event Serialization

## Status
Accepted

## Date
2026-12-04

## Context
Project SITUATION consists of independently deployable applications and services communicating through asynchronous events.
The target architecture includes Java-based backend services, native C++ applications, telemetry simulators, and shared messaging infrastructure based on NATS JetStream.
A language-independent event serialization mechanism is required to ensure interoperability, maintainability, efficient communication, and controlled schema evolution.
Event producers and consumers may be deployed and upgraded independently. Consequently, event contracts must support backward-compatible evolution.

## Decision Drivers
- Language-independent event contracts.
- Support for Java and C++.
- Strongly typed message definitions.
- Automated source code generation.
- Efficient serialization and deserialization.
- Compact event payloads.
- Backward-compatible schema evolution.
- Independent deployment of distributed components.
- Maintainability and automated verification.
- Suitability for real-time telemetry processing.

## Considered Options

### Option 1 – JSON

JSON provides a widely supported, human-readable serialization format.
Advantages:
- Excellent interoperability.
- Human-readable payloads.
- Simple debugging.
- Broad ecosystem and tooling.
- Optional schema validation through JSON Schema.

Disadvantages:
- Typically larger payloads than compact binary formats.
- Schema enforcement requires additional tooling.
- Strongly typed code generation requires separate tooling.
- Compatibility rules must be explicitly defined and enforced.

### Option 2 – XML
XML provides structured text-based serialization with mature schema validation capabilities.

Advantages:
- Mature enterprise integration ecosystem.
- Strong schema definition through XSD.
- Extensive validation and transformation tooling.
- Broad language support.

Disadvantages:
- Verbose payload representation.
- Additional parsing and transformation complexity.
- Less suitable for compact, frequently transmitted telemetry events.

### Option 3 – Protocol Buffers
Protocol Buffers provides language-independent schema definitions and compact binary serialization.

Advantages:
- Strongly typed message definitions.
- Automated Java and C++ code generation.
- Compact binary representation.
- Efficient serialization and deserialization.
- Established schema evolution mechanisms.
- Mature development tooling.
- Support for independently evolving producers and consumers.

Disadvantages:
- Binary payloads are not directly human-readable.
- Requires schema compilation and generated code.
- Compatibility rules must be actively maintained.
- Debugging requires appropriate decoding tools.
- Producers and consumers must have access to compatible schema definitions.

### Option 4 – Apache Avro
Apache Avro provides schema-based serialization with support for schema evolution.

Advantages:
- Compact binary serialization.
- Strong schema evolution capabilities.
- Mature Java ecosystem.
- Suitable for event streaming and data-processing platforms.

Disadvantages:
- Additional schema management considerations.
- Less direct alignment with the initial Java and C++ development workflow.
- Potentially unnecessary infrastructure and tooling complexity for the initial project scope.

## Decision
Project SITUATION adopts Protocol Buffers as the primary serialization format for asynchronous event communication.
Protocol Buffers schemas shall be maintained under the shared schemas directory in the project monorepo.
The initial implementation shall use proto3 syntax.
Language-specific message classes shall be generated from shared schema definitions as part of the relevant build processes.
Generated source code shall not be manually modified.
Generated source code shall not be committed to version control unless an explicit architectural decision establishes an exception.

Protocol Buffers shall be used for:
- Mobile unit telemetry events.
- Sensor telemetry events.
- Processed operational events.
- Alert-related events.

REST interfaces shall continue to use JSON.
The serialization format for operator-facing WebSocket messages shall be defined separately.

## Schema Evolution Principles
- Existing field numbers shall remain unchanged.
- Removed field numbers and names shall be reserved.
- Removed field numbers shall not be reused.
- New fields shall use previously unused field numbers.
- Field type and semantic changes shall undergo compatibility review.
- Backward-compatible changes shall be preferred.
- Field presence shall be explicitly modeled where absence has semantic meaning.
- Incompatible event contract changes shall introduce a new major schema version.
- Major schema versions shall be reflected in package names and corresponding NATS subjects.
- Schema compatibility shall be verified through automated tests.

## Rationale
Protocol Buffers provides an appropriate balance between interoperability, compact event representation, strong typing, and controlled schema evolution.
Its language-independent schema definitions align with the heterogeneous technology stack of Project SITUATION.
Automated code generation reduces the need to manually maintain equivalent event models across multiple programming languages.
Protocol Buffers supports the incremental development and independent deployment of distributed services while maintaining explicit event contracts.

## Consequences

### Positive Consequences
- Centralized event contract definitions.
- Improved interoperability between Java and C++ applications.
- Reduced manual serialization code.
- Compact event payloads.
- Compile-time type safety in generated message classes.
- Improved support for controlled schema evolution.
- Simplified cross-language integration testing.

### Negative Consequences
- Additional schema compilation steps.
- Binary payloads require decoding tools for inspection.
- Schema compatibility must be actively maintained.
- Build processes depend on compatible compiler and runtime versions.
- Semantic compatibility is not automatically guaranteed.

### Mitigation Measures
- Maintain schemas in version control.
- Pin compatible compiler and runtime dependency versions.
- Automate source code generation.
- Introduce schema compatibility checks.
- Provide event inspection and debugging tools.
- Maintain documented event contracts.
- Test serialization and deserialization across supported versions.

## Related Architecture Decisions
- [ADR-0001 – Adopt a Monorepo Structure](0001-monorepo.md)
- [ADR-0002 – Adopt NATS JetStream for Event Messaging](0002-nats-jetstream.md)
- [ADR-0007 – Adopt At-Least-Once Delivery and Idempotent Processing](0007-at-least-once-delivery.md)
- ADR-0009 – Use REST and WebSocket for Client Communication (planned).

## Related Documentation
- [Software Architecture](../architecture/README.md)
- [C4 Architecture Model](../architecture/workspace.dsl)
- [Functional Requirements](../requirements/functional-requirements.md)
- [Non-functional Requirements](../requirements/non-functional-requirements.md)

## Review Conditions
This decision shall be reconsidered if:
- External integration requirements mandate another serialization format.
- Measured serialization performance fails to satisfy system requirements.
- Schema management complexity becomes disproportionate to its benefits.
- Required programming languages lack suitable tooling.
- Event-processing requirements justify an alternative serialization technology.

Any replacement decision shall be documented in a new ADR that supersedes this record.

## References
- Protocol Buffers Documentation: https://protobuf.dev/
- Proto3 Language Guide: https://protobuf.dev/programming-guides/proto3/
- Protocol Buffers Best Practices: https://protobuf.dev/best-practices/dos-donts/
- Apache Avro: https://avro.apache.org/
- JSON Schema: https://json-schema.org/
