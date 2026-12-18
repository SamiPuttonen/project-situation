# Project SITUATION – Architecture Decision Records

## Purpose

This directory contains Architecture Decision Records (ADRs) documenting significant architectural and technical decisions made within Project SITUATION.

ADRs capture the context, considered alternatives, rationale, and consequences of architectural decisions.

## Decision Register

| ID | Decision | Status |
|---|---|---|
| [ADR-0001](decisions/0001-monorepo.md) | Adopt a Monorepo Structure | Accepted |
| [ADR-0002](decisions/0002-nats-jetstream.md) | Adopt NATS JetStream for Event Messaging | Accepted |
| [ADR-0003](decisions/0003-protocol-buffers.md) | Use Protocol Buffers for Event Serialization | Accepted |
| ADR-0004 | Use Qt Quick and QML for the Operator Client | Planned |
| ADR-0005 | Separate API and Telemetry Processing Services | Planned |
| [ADR-0006](decisions/0006-database-ownership.md) | Define Database Ownership and Access Boundaries | Accepted |
| [ADR-0007](decisions/0007-at-least-once-delivery.md) | Adopt At-Least-Once Delivery and Idempotent Processing | Accepted |
| [ADR-0008](decisions/0008-docker-compose.md) | Adopt Docker Compose for Local Infrastructure | Accepted |
| ADR-0009 | Use REST and WebSocket for Client Communication | Planned |
| ADR-0010 | Adopt C4 and Structurizr DSL for Architecture Documentation | Planned |
| ADR-0011 | Ensure Offline-Capable Map Visualization | Planned |
| ADR-0012 | [Adopt Flyway for Database Schema Migrations](decisions/0012-flyway-database-migrations.md) | Accepted |


## ADR Status Definitions
- **Planned:** A decision topic has been identified, but an ADR has not yet been created.
- **Proposed:** A decision has been documented and is awaiting acceptance.
- **Accepted:** The decision has been approved.
- **Rejected:** The proposed decision has not been accepted.
- **Deprecated:** The decision is no longer applicable.
- **Superseded:** The decision has been replaced by another ADR.

## Naming Convention

ADR files follow the naming convention:

    NNNN-short-decision-title.md

Identifiers are sequential and shall not be reused.

## Decision Record Structure

Each ADR should contain:

- Title.
- Status.
- Date.
- Context.
- Decision drivers.
- Considered options.
- Decision.
- Rationale.
- Consequences.
- Related requirements and documentation.
- Review conditions, where applicable.

## Maintenance Principles

- Significant architectural decisions shall be documented.
- ADRs shall be maintained in version control.
- Proposed decisions shall be reviewed before acceptance.
- Historical decision records shall be preserved.
- Replaced decisions shall reference their superseding ADR.
- Architectural decisions shall remain traceable to relevant requirements.

## References

- Michael Nygard – Documenting Architecture Decisions: https://cognitect.com/blog/2011/11/15/documenting-architecture-decisions
- Architecture Decision Records: https://adr.github.io/

