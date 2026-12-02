# ADR-0001 – Adopt a Monorepo Structure

## Status

Accepted

## Date

2026-12-02

## Context

Project SITUATION is a distributed, event-driven situational awareness platform consisting of multiple independently deployable software components.

The target architecture includes:

- A C++ and Qt-based operator client.
- Java and Spring Boot backend services.
- Independent telemetry simulators.
- Shared event schemas and interface contracts.
- Infrastructure and deployment configurations.
- Software architecture and requirements documentation.
- Automated verification and integration tests.

These components use different programming languages, frameworks, build systems, and runtime environments.

A repository strategy is required to support coordinated development, maintainability, interface compatibility, and independent deployment.

The initial project is developed as an independent software engineering and architecture portfolio project with limited development resources.

## Decision Drivers

- Minimize development and repository management overhead.
- Maintain shared interface contracts in a centralized location.
- Support coordinated changes across distributed components.
- Maintain traceability between requirements, architecture, implementation, and tests.
- Support independent component builds and deployments.
- Enable incremental development.
- Support automated continuous integration.
- Avoid unnecessary organizational and operational complexity.

## Considered Options

### Option 1 – Monorepo

Maintain all project source code, documentation, interface contracts, and infrastructure configuration in a single Git repository.

Advantages:

- Centralized project visibility.
- Simplified repository management.
- Atomic commits across multiple components.
- Easier coordination of interface and schema changes.
- Shared architecture documentation.
- Simplified onboarding.

Disadvantages:

- Repository size may increase over time.
- CI/CD pipelines require component-specific change detection.
- Repository-level access control is less granular.
- Architectural boundaries must be actively maintained.

### Option 2 – Polyrepo

Maintain separate Git repositories for individual applications, services, simulators, and shared contracts.

Advantages:

- Clear repository-level ownership.
- Independent repository permissions.
- Independent release management.
- Natural separation of component development workflows.

Disadvantages:

- Increased repository management overhead.
- More complex cross-component changes.
- Additional dependency and contract version management.
- Distributed architecture documentation.
- Increased coordination requirements.

### Option 3 – Hybrid Repository Structure

Maintain related components in a shared repository while separating selected applications, services, or interface contracts into dedicated repositories.

Advantages:

- Flexible ownership boundaries.
- Potentially improved access control.
- Selective repository independence.

Disadvantages:

- Increased complexity compared with a single repository.
- Requires explicit criteria for repository separation.
- Retains cross-repository coordination challenges.

## Decision

Project SITUATION adopts a monorepo repository structure.

The repository contains application source code, backend services, simulators, shared interface contracts, infrastructure configuration, architecture documentation, and system-level tests.

The initial repository structure is:

    project-situation/
    ├── .github/
    │   └── workflows/
    ├── clients/
    │   └── desktop-qt/
    ├── services/
    ├── simulators/
    ├── schemas/
    ├── infrastructure/
    ├── docs/
    │   ├── architecture/
    │   ├── adr/
    │   ├── diagrams/
    │   └── requirements/
    ├── tests/
    ├── .gitignore
    └── README.md

Repository organization does not determine runtime architecture.

Each deployable component shall maintain its own build configuration, dependencies, and runtime responsibilities.

Shared interface contracts shall be maintained under the schemas directory.

## Rationale

The monorepo approach provides the best balance between development efficiency, maintainability, architectural transparency, and operational simplicity for the initial project scope.

The approach enables coordinated changes to event schemas, backend services, operator applications, and architecture documentation without requiring multiple repository transactions.

Independent component deployment remains an architectural requirement.

The monorepo shall not introduce unnecessary source-level coupling between independently deployable services.

## Consequences

### Positive Consequences

- A single source of truth for project documentation and implementation.
- Simplified development environment setup.
- Improved visibility of cross-component dependencies.
- Atomic changes across interface contracts and their consumers.
- Simplified requirements traceability.
- Centralized architecture review.
- Reduced repository administration overhead.

### Negative Consequences

- Repository growth requires ongoing monitoring.
- CI/CD workflows must support component-specific builds and tests.
- Repository-level permissions cannot provide complete component-level isolation.
- Shared repository access may increase the risk of unintended coupling.
- Component-specific release versioning requires explicit conventions.

### Mitigation Measures

- Maintain clearly defined component boundaries.
- Use independent build configurations for deployable components.
- Avoid direct implementation dependencies between independent services.
- Use versioned interface contracts for cross-component communication.
- Introduce path-based CI/CD workflows where appropriate.
- Maintain component-specific release and deployment procedures.
- Review repository organization as the project evolves.

## Related Requirements

- NFR-004 – Scalability.
- NFR-010 – Interoperability.
- NFR-011 – Maintainability.
- NFR-012 – Testability.
- NFR-016 – Portability.

## Related Documentation

- [Project Vision](../requirements/vision.md)
- [Non-functional Requirements](../requirements/non-functional-requirements.md)
- [Software Architecture](../architecture/README.md)
- [C4 Architecture Model](../architecture/workspace.dsl)

## Review Conditions

This decision shall be reconsidered if:

- Repository size significantly affects development productivity.
- Independent organizational teams require separate access permissions.
- Component ownership requires stronger repository isolation.
- CI/CD complexity becomes disproportionate to the benefits of the monorepo.
- Regulatory or security requirements require repository separation.

Any replacement decision shall be documented in a new ADR that supersedes this record.

