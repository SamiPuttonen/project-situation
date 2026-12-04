# Project SITUATION – Software Architecture

## Overview

Project SITUATION follows the C4 model for structured software architecture documentation.

The architecture model is maintained as code using Structurizr DSL.

## Architecture Model

The primary architecture model is defined in [workspace.dsl](workspace.dsl).

The model describes the target architecture of Project SITUATION. It does not imply that all architectural elements have already been implemented.

## Architecture Views

| Level | View | Status |
|---|---|---|
| C1 | System Context | Rendered |
| C2 | Container | Rendered |
| C3 | Component | Planned |
| C4 | Code | Planned, where applicable |

Additional dynamic and deployment views will be introduced when required.

## Architecture Principles

- Event-driven communication.
- Loose coupling.
- Separation of concerns.
- Explicit and versioned interfaces.
- Independent component deployment.
- Reliability and observability.
- Security by design.
- Incremental architecture evolution.

## Related Documentation

- [Project Vision](../requirements/vision.md)
- [Functional Requirements](../requirements/functional-requirements.md)
- [Non-functional Requirements](../requirements/non-functional-requirements.md)
- [Architecture Decision Records](../adr/)

## Architecture Maintenance

Architecture changes shall be maintained alongside implementation changes.

Significant architectural decisions shall be documented using Architecture Decision Records (ADRs).

Changes to the architecture model shall be reviewed through the project's version control workflow.

## References

- C4 Model: https://c4model.com/
- Structurizr DSL: https://docs.structurizr.com/dsl

## Messaging Architecture

The messaging architecture defines the event communication
principles, subject naming conventions, JetStream streams,
durable consumers and event delivery semantics.

- [Messaging Architecture](messaging-architecture.md)
- [Messaging Infrastructure Verification Report](../verification/messaging-infrastructure-verification.md)

