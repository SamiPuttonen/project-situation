# Project SITUATION – Shared Event Contracts

## Overview

This module defines the language-independent event contracts used by Project SITUATION.

Protocol Buffers schemas are the single source of truth for event structures exchanged between distributed system components.

The module generates Java classes and packages them into a reusable Maven artifact.

## Technology Stack

| Component | Version |
|---|---|
| Java | 21 |
| Protocol Buffers | 4.33.0 |
| Protobuf Maven Plugin | 0.6.1 |
| OS Maven Plugin | 1.7.1 |
| JUnit Jupiter | 5.13.4 |

The Protocol Buffers compiler is managed by Maven. A globally installed `protoc` compiler is not required for Java code generation.

## Maven Coordinates

- Group ID: `com.situation`
- Artifact ID: `situation-event-contracts`
- Version: `0.1.0-SNAPSHOT`
- Packaging: `jar`

## Schema Organization

The schemas are located under the `proto/` directory, independently of any specific programming language.

- `situation/common/v1/` – Common event metadata.
- `situation/telemetry/v1/` – Telemetry event contracts.

Generated Java classes and original Protocol Buffers schemas are included in the Maven artifact.

## Event Catalog

| Event | NATS Subject |
|---|---|
| MobileUnitPositionEvent | `situation.telemetry.mobileunit.position.v1` |
| MobileUnitStatusEvent | `situation.telemetry.mobileunit.status.v1` |
| MobileUnitBatteryEvent | `situation.telemetry.mobileunit.battery.v1` |
| SensorTemperatureEvent | `situation.telemetry.sensor.temperature.v1` |
| SensorStatusEvent | `situation.telemetry.sensor.status.v1` |

## Common Event Metadata

Every telemetry event contains a common metadata structure providing:

- A globally unique and stable event identifier.
- A logical event type.
- A major schema version.
- An occurrence timestamp.
- An originating component identifier.
- An optional correlation identifier.

Event identifiers must remain unchanged when events are retried or redelivered.

## Schema Compatibility Rules

The following rules apply to schema evolution:

1. Existing field numbers must not be changed.
2. Removed field numbers and names must be reserved.
3. Previously used field numbers must not be reused.
4. New fields should use previously unused field numbers.
5. Existing field types and semantics must not be changed incompatibly.
6. Enum numeric values must remain stable.
7. Enum zero values must represent an unspecified state.
8. Consumers must handle unknown enum values appropriately.
9. Breaking changes require a new major contract version, package and corresponding NATS subject version.
10. Compatible changes must preserve interoperability between existing and updated producers and consumers.

Binary compatibility alone does not guarantee application-level compatibility. Changes must also be evaluated against domain semantics and generated APIs.

## Field Presence and Validation

Explicit field presence is used where missing values must be distinguished from valid default values.

Examples include:

- Geographic coordinates.
- Battery charge level.
- Temperature measurements.
- Battery charging status.

Protocol Buffers defines the serialized data structure. Application components remain responsible for semantic validation, required business fields, numeric ranges and event routing consistency.

## Build Instructions

Run the following commands from the repository root.

Generate Java sources:

`mvn -f schemas/pom.xml clean generate-sources`

Execute unit tests:

`mvn -f schemas/pom.xml clean test`

Build and verify the artifact:

`mvn -f schemas/pom.xml clean verify`

Install the artifact into the local Maven repository:

`mvn -f schemas/pom.xml install`

Generated sources and build artifacts are stored under `target/` and must not be committed to version control.

## Automated Testing

The module contains 14 deterministic JUnit tests covering:
- Event metadata serialization.
- Serialization round-trips for all five telemetry event types.
- Explicit field presence.
- Missing and zero-valued measurements.
- Default enumeration values.
- Optional correlation identifiers.
- Missing and false boolean values.

Cross-version compatibility testing, application-level validation and messaging integration testing are outside the current unit test scope.

## Current Limitations
- Java code generation has been verified on macOS x86_64.
- C++ code generation is not yet implemented.
- Automated schema compatibility checks are planned.
- NATS integration is implemented separately from this module.
- Production artifact publishing is not yet configured.

## Related Documentation
- [ADR-0003 – Protocol Buffers](../docs/adr/decisions/0003-protocol-buffers.md)
- [ADR-0007 – At-Least-Once Delivery](../docs/adr/decisions/0007-at-least-once-delivery.md)
- [Messaging Architecture](../docs/architecture/messaging-architecture.md)
