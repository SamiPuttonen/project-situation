# ADR-0006: Define Database Ownership and Access Boundaries

## Status
Accepted

Date: 2026-12-16

## Context

Project SITUATION is an event-driven situational awareness
platform with independently deployable application services.

The target architecture includes a PostgreSQL/PostGIS
operational database, a Telemetry Processing Service and
a Situation API Service.

Persistent operational state requires explicit data ownership,
transactional consistency and controlled database access.

Although application services share a physical database,
their responsibilities and write ownership must remain
clearly separated.

## Decision Drivers

- Consistency of operational state.
- Support for geospatial data and queries.
- Transactional idempotency.
- Explicit logical data ownership.
- Least-privilege database access.
- Independently deployable application services.
- Reasonable operational and implementation complexity.
- Cost-effective infrastructure.
- Support for future architectural evolution.

## Considered Options

### Option 1: Shared Database with Unrestricted Service Access

Application services share a database and may directly
read and modify each other's data.

Advantages:

- Simple initial implementation.
- Minimal database administration.
- Straightforward relational queries.

Disadvantages:

- Unclear data ownership.
- Increased coupling between application services.
- Risk of conflicting business state changes.
- Weak security and access boundaries.

### Option 2: Shared Database with Explicit Logical Ownership

Application services share a PostgreSQL/PostGIS database,
but data ownership and database permissions are explicitly
defined for each service.

Advantages:

- Clear service responsibilities.
- Database-enforced access boundaries.
- Support for local ACID transactions.
- Efficient relational and geospatial queries.
- Moderate operational complexity.
- Supports incremental architectural evolution.

Disadvantages:

- Shared database availability and resource dependencies.
- Requires coordinated database schema evolution.
- Requires careful management of database roles.
- Read access introduces schema-level coupling.

### Option 3: Separate Database per Service

Each application service owns and operates a separate
physical database.

Advantages:

- Stronger infrastructure isolation.
- Independent database lifecycle management.
- Reduced direct schema coupling.
- Independent database scaling opportunities.

Disadvantages:

- Increased infrastructure and operational complexity.
- Additional data synchronization requirements.
- More complex cross-service queries.
- Additional consistency and failure recovery challenges.

## Decision

Project SITUATION shall adopt a shared PostgreSQL/PostGIS
operational database with explicit logical data ownership
and service-specific database access boundaries.

The shared database shall not imply shared write ownership.

### Data Ownership

The Telemetry Processing Service shall own:

- Mobile unit operational state.
- Historical telemetry data.
- Processed telemetry event identifiers.
- Generated alerts.

The Situation API Service shall own:

- Alert acknowledgement records.

The Situation API Service is a planned component.
Its ownership boundaries are defined here in advance
of implementation.

Alert acknowledgement records shall remain logically
separate from telemetry-owned alert data.

### Database Access Boundaries

| Data responsibility | Telemetry Processing Service | Situation API Service |
|---|---|---|
| Mobile unit operational state | Read and write | Read |
| Historical telemetry | Read and write | Read |
| Processed event identifiers | Read and write | No access |
| Generated alerts | Read and write | Read |
| Alert acknowledgements | No default access | Read and write |
| Database schema management | No access | No access |

This matrix defines logical access boundaries rather than
individual SQL privileges.

Only privileges required by implemented operations shall
be granted. Write access shall not automatically imply
permission to delete records.

Any additional cross-service access shall require an
explicitly justified architectural decision.

### Database Roles

- Each application service shall use a dedicated database
  identity with explicitly granted privileges.
- Application services shall not use shared credentials.
- Application runtime roles shall not own database objects.
- Application runtime roles shall not have superuser,
  role administration or schema modification privileges.
- Database schema management shall use a separate,
  controlled migration identity.
- Database administration shall remain separate from
  application runtime access.
- Credentials shall not be stored in version control.
- Default and inherited database privileges, including
  privileges granted to PUBLIC, shall be reviewed and
  restricted to preserve the defined access boundaries.

Database permissions shall enforce ownership boundaries
rather than relying solely on application conventions.

### Transactional Consistency

The Telemetry Processing Service shall persist processed
event identifiers and associated business state changes
within the same database transaction, as defined by ADR-0007.

Message acknowledgement shall occur only after successful
transaction completion.

Database uniqueness constraints shall support concurrent
duplicate detection.

Operational state updates shall prevent stale telemetry
from overwriting newer operational state.

Detailed idempotency and event ordering mechanisms shall
be defined and implemented in their respective work packages.

Persistent telemetry processing shall not be enabled for
operational use until transactional idempotency and stale
event protection have been implemented and verified.

### Service Boundaries

Application services shall not directly modify data owned
by another service.

Cross-service reads shall use explicitly authorized
database interfaces and stable data contracts.

Shared database access shall not be used as an implicit
inter-service command or messaging mechanism.

NATS JetStream shall remain the asynchronous event
messaging infrastructure.

Operator clients and external data sources shall not
directly access the operational database.

### Schema Evolution

Database schema changes shall be version-controlled
and applied through controlled, repeatable migrations.

Schema evolution shall consider compatibility with
existing service versions and authorized read interfaces.

Application runtime identities shall not perform
automatic database schema modifications.

Physical schema organization, table definitions, indexes,
migration tooling and exact SQL grants shall be defined
during subsequent implementation work packages.

## Rationale

A shared PostgreSQL/PostGIS database provides a practical
foundation for persistent operational state, transactional
consistency and geospatial processing.

Explicit logical ownership preserves application service
boundaries without introducing the infrastructure and
distributed consistency complexity of separate physical
databases at the current stage of development.

Service-specific database permissions reduce the risk
of unauthorized or unintended cross-service modifications.

The selected approach supports incremental delivery and
the current cost-effective infrastructure strategy.

## Consequences

### Positive

- Explicit data ownership and service responsibilities.
- Database-enforced least-privilege access.
- Support for transactional idempotency.
- Efficient operational and geospatial queries.
- Reduced initial infrastructure complexity.
- Clear foundation for future persistence development.

### Negative

- Shared database failure and resource contention risks.
- Coordination required for database schema evolution.
- Schema-level coupling through authorized read access.
- Additional database role and privilege management.

### Mitigation

- Maintain explicit ownership and access contracts.
- Use dedicated application database identities.
- Manage schema evolution through versioned migrations.
- Test permitted and prohibited database operations.
- Monitor database resource usage and query performance.
- Define backup and recovery procedures before operational use.
- Reassess physical database separation when justified
  by measured requirements.

## Related Decisions and Documentation

- ADR-0005: Separate API and Telemetry Processing Services
  (Planned).
- [ADR-0007: Adopt At-Least-Once Delivery and Idempotent Processing](0007-at-least-once-delivery.md).
- [ADR-0008: Adopt Docker Compose for Local Infrastructure](0008-docker-compose.md).
- [System Architecture](../../architecture/README.md).
- [Development Backlog](../../planning/development-backlog.md):
  ARCH-001, ARCH-002, ARCH-005, FEAT-001 and FEAT-002.
- [Sprint 4 Plan](../../planning/sprint-04-plan.md).
- [GitHub Issue #7](https://github.com/SamiPuttonen/project-situation/issues/7).

## Review Conditions

This decision shall be reviewed if:

- Shared database resource contention prevents meeting
  performance requirements.
- Services require independent database availability
  or scaling characteristics.
- Security or regulatory requirements demand stronger
  physical data isolation.
- Schema-level coupling prevents independent service
  evolution.
- Data ownership or service responsibilities change.
- Operational requirements justify separate databases.
