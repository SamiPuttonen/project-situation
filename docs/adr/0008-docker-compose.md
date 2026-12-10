# ADR-0008 – Adopt Docker Compose for Local Infrastructure

## Status
Accepted

## Date
2026-12-04

## Context
Project SITUATION requires multiple infrastructure components to support its distributed, event-driven architecture.
The initial infrastructure includes NATS JetStream. Future components may include PostgreSQL, PostGIS, and observability services.
The development environment must be reproducible, maintainable, and suitable for workstations with limited computational resources.
Application services must remain independently buildable and deployable.

## Decision Drivers
- Reproducible local development environments.
- Declarative infrastructure configuration.
- Infrastructure component isolation.
- Controlled dependency versions.
- Persistent data storage.
- Simplified startup and shutdown procedures.
- Support for automated integration testing.
- Moderate resource requirements.
- Minimal operational complexity.
- Support for future infrastructure expansion.

## Considered Options

### Option 1 – Native Installation

Install infrastructure components directly on the development workstation.
Advantages:
- Potentially lower virtualization overhead.
- Direct access to local system resources.
- Simple for individual infrastructure components.

Disadvantages:
- Environment-specific installation procedures.
- Potential dependency and version conflicts.
- Reduced isolation.
- More difficult environment reproduction.

### Option 2 – Docker Compose

Manage infrastructure components as containers using declarative Compose configuration.
Advantages:
- Reproducible infrastructure configuration.
- Component isolation.
- Explicit dependency versions.
- Dedicated container networks.
- Persistent named volumes.
- Simplified infrastructure lifecycle management.
- Suitable for local development and integration testing.

Disadvantages:
- Requires a functioning Docker environment.
- Virtualization overhead on macOS and Windows.
- Limited orchestration and high-availability capabilities.
- Container images require local storage.

### Option 3 – Kubernetes

Deploy infrastructure components using Kubernetes orchestration.

Advantages:
- Declarative infrastructure management.
- Advanced orchestration capabilities.
- Health management and automated recovery.
- Support for scalable deployment topologies.
- Alignment with cloud-native production environments.

Disadvantages:
- Increased operational complexity.
- Additional resource requirements.
- More extensive configuration and tooling.
- Disproportionate complexity for the initial development scope.

## Decision
Project SITUATION adopts Docker Compose for local development infrastructure.
Infrastructure configuration shall be maintained under the infrastructure directory in the project monorepo.
Infrastructure components shall use explicitly versioned container images.
Persistent infrastructure data shall be stored in named Docker volumes where appropriate.
Configuration files shall be maintained in version control and mounted read-only where practical.
Published infrastructure ports shall be restricted to the host loopback interface unless external access is explicitly required.
Application services may initially run natively on development workstations.
Application containerization may be introduced incrementally.
Docker Compose is selected for local development and integration testing. Production deployment topology shall be defined separately.

## Rationale
Docker Compose provides an appropriate balance between reproducibility, infrastructure isolation, operational simplicity, and development resource requirements.
The approach enables infrastructure components to be introduced incrementally without requiring a full container orchestration platform.
The initial NATS JetStream deployment demonstrated successful startup, health monitoring, and low idle-state container resource consumption.

## Consequences

### Positive Consequences
- Reproducible local infrastructure.
- Simplified developer onboarding.
- Explicit infrastructure dependencies.
- Isolated infrastructure components.
- Persistent data across container recreation.
- Simplified integration test environment provisioning.
- Incremental infrastructure expansion.

### Negative Consequences
- Dependency on Docker availability.
- Additional virtualization overhead.
- Potential container networking and storage issues.
- Limited support for production-grade orchestration.
- Infrastructure data may be lost if volumes are explicitly removed.

### Mitigation Measures
- Document infrastructure lifecycle commands.
- Pin container image versions.
- Use named volumes for persistent data.
- Restrict published ports.
- Document destructive operations.
- Monitor infrastructure resource consumption.
- Introduce automated infrastructure verification.
- Define production deployment requirements separately.

## Related Architecture Decisions
- ADR-0001 – Adopt a Monorepo Structure.
- ADR-0002 – Adopt NATS JetStream for Event Messaging.

## Related Documentation
- [Infrastructure Documentation](../../infrastructure/README.md)
- [Software Architecture](../architecture/README.md)
- [C4 Architecture Model](../architecture/workspace.dsl)
- [Non-functional Requirements](../requirements/non-functional-requirements.md)

## Review Conditions
This decision shall be reconsidered if:
- Local infrastructure complexity exceeds practical Docker Compose capabilities.
- Development resource requirements become unacceptable.
- Integration testing requires advanced orchestration.
- Production deployment requirements justify another platform.
- Infrastructure availability or scalability requirements cannot be satisfied.

Any replacement decision shall be documented in a new ADR that supersedes this record.

## References
- Docker Compose Documentation: https://docs.docker.com/compose/
- Kubernetes Documentation: https://kubernetes.io/docs/
