# ADR-0012: Adopt Flyway for Database Schema Migrations

## Status

Accepted

Date: 2026-12-18

## Context

Project SITUATION requires a persistent operational state foundation
based on PostgreSQL and PostGIS.

ADR-0006 defines database ownership and service-specific access
boundaries. ADR-0008 defines Docker Compose as the foundation for
local infrastructure.

Database schema changes must be reproducible, version-controlled
and independently verifiable. Manual schema modification would
introduce configuration drift and reduce confidence in the
consistency of development and test environments.

The migration mechanism must support incremental delivery without
introducing unnecessary infrastructure or recurring service costs.

## Decision

Flyway Community Edition is adopted as the database schema
migration tool for Project SITUATION.

### Versioned SQL Migrations

Database schema changes shall be implemented as versioned SQL
migration files stored in the repository.

Migration files are located in:

`infrastructure/postgresql/migrations/`

The initial migration is:

`V1__initial_operational_schema.sql`

Applied migrations shall remain immutable. Corrections and further
schema changes shall be introduced through new migration versions.

Migration validation and checksum verification shall be used to
detect unexpected changes to previously applied migrations.

Transactional migrations shall be preferred where supported by
PostgreSQL and the migration operations involved.

### Independent Migration Execution

Flyway shall be executed as an independent, on-demand Docker
Compose service.

The migration container image shall be identified by an explicit
version and immutable repository digest.

Database migrations shall not be executed automatically during
Telemetry Processing Service startup.

The migration runner shall expose the following operations:

- `migrate`
- `validate`
- `info`

Destructive or administrative migration operations, including
`clean`, `repair`, `baseline` and `undo`, are not exposed through
the standard migration runner.

Flyway clean is explicitly disabled.

Automatic baseline creation and automatic schema creation are
also disabled.

### Database Bootstrap

Administrative database bootstrap shall be separated from
versioned application schema migrations.

Bootstrap shall establish the required database roles, schemas,
access boundaries and default privilege restrictions.

The following roles are introduced:

| Role | Responsibility |
|---|---|
| `situation_admin` | Local database administration and bootstrap |
| `situation_migrator` | Schema migration and application object ownership |
| `situation_telemetry` | Telemetry Processing Service runtime access |

The migration and runtime roles shall not have superuser,
database creation or role administration privileges.

Runtime services shall not own database schema objects.

Bootstrap shall support both newly initialized databases and
existing database volumes.

Repeated bootstrap execution shall not implicitly rotate
existing database credentials.

Authentication shall be verified using the configured
application role credentials.

Authentication verification occurs after the bootstrap SQL
transaction has committed. An authentication failure prevents
successful bootstrap completion but does not roll back
previously committed privilege changes.

### Credential Handling

Database credentials shall remain outside version control.

The local credential configuration shall use restricted
file permissions.

Application role passwords shall be converted into
PostgreSQL-compatible SCRAM-SHA-256 verifiers before being
included in role creation statements.

Passwords and SCRAM verifiers shall be treated as sensitive
information.

The administrative password is still required for database
authentication during bootstrap.

### Migration History

Flyway migration history shall be maintained in the dedicated
`migration` schema.

Application runtime roles shall not have access to migration
history.

The initial operational tables shall reside in the `telemetry`
schema and shall be owned by the migration role.

### Verification

Database migration verification shall be automated and executed
against isolated PostgreSQL infrastructure.

Verification shall cover:

- Bootstrap repeatability and credential handling.
- Migration execution, validation and checksum integrity.
- Database schema ownership and integrity constraints.
- Runtime access boundaries.
- Spatial and temporal data representation.
- Persistence across database container recreation.
- Isolation and cleanup of temporary infrastructure.

Verification shall not modify the development database.

The verification script is located at:

`infrastructure/postgresql/scripts/verify-migrations.sh`

### Cost Constraints

The migration solution shall not require additional paid
services or commercial Flyway features.

Additional commercial capabilities may only be introduced
following an explicit project decision.

## Alternatives Considered

### Manual SQL Execution

Manual SQL execution would avoid an additional migration tool,
but would require custom migration history, ordering and
checksum management.

This alternative was rejected because it would increase
maintenance effort and the risk of schema drift.

### Liquibase

Liquibase provides an established database migration mechanism
with structured changelogs and additional migration capabilities.

Flyway was selected because versioned SQL files provide a
straightforward fit for the current PostgreSQL-specific schema
requirements and the project's incremental delivery approach.

### Application-Managed Migrations

Executing migrations during Spring Boot startup would simplify
some deployment workflows.

This alternative was rejected for the current architecture
because independent migration execution provides a clearer
separation between schema administration and runtime access.

## Consequences

### Positive

- Reproducible and version-controlled schema evolution.
- Explicit separation of administrative and runtime privileges.
- Independent migration validation and execution.
- Detection of modified applied migrations.
- Automated database regression verification.
- No additional continuously running migration service.

### Trade-offs

- An additional container image must be maintained.
- Bootstrap and migration execution require explicit
  operational steps.
- Database credentials must be managed separately for
  administrative, migration and runtime roles.
- Applied migration files must remain immutable.
- Migration compatibility and recovery must be considered
  when introducing future schema changes.

## Scope and Limitations

This decision establishes the database schema migration
foundation.

It does not implement application-level persistence,
transactional event processing, duplicate event handling
or stale telemetry protection.

Production database deployment, backup and recovery,
credential rotation procedures and migration strategies
for production availability require further work.

The current implementation is intended for local development
and isolated verification environments.

## Related Decisions

- [ADR-0006: Database Ownership and Access Boundaries](0006-database-ownership.md)
- [ADR-0007: At-Least-Once Delivery](0007-at-least-once-delivery.md)
- [ADR-0008: Docker Compose](0008-docker-compose.md)
