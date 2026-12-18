# Project SITUATION – Infrastructure

## Overview
This directory contains the local development infrastructure for Project SITUATION.
Infrastructure components are managed using Docker Compose to provide a reproducible and isolated development environment.
Application services may initially run natively on the development workstation to minimize resource consumption.

## Infrastructure Components
| Component | Technology | Version | Status |
|---|---|---|---|
| Event Broker | NATS JetStream | 2.15.3 | Operational |
| Operational Database | PostgreSQL / PostGIS | 18.7 / 3.7.0 | Infrastructure implemented and verified |
| Monitoring | TBD | TBD | Planned |

## Prerequisites
- Docker Engine or Docker Desktop.
- Docker Compose v2 or later.
- Available local TCP ports 4222 and 8222 for NATS.
- Available local TCP port 5432 when PostgreSQL is enabled.
- Bash and Python 3 for automated database verification.
- Compose support for the `!reset` merge tag and `up --wait`.
- Linux/AMD64 container execution support.

Reference environment: Docker Engine 29.10.1
and Docker Compose 5.8.1.

## Directory Structure

```text
infrastructure/
├── README.md
├── .env.example
├── docker-compose.yml
├── nats/
│   ├── nats-server.conf
│   ├── consumers/
│   │   └── telemetry-processor.json
│   ├── streams/
│   │   └── telemetry.json
│   └── scripts/
│       └── bootstrap.sh
└── postgresql/
    └── scripts/
        └── verify.sh
```

## JetStream Resource Provisioning

### Prerequisites

- Docker with Docker Compose
- NATS CLI
- Bash
- curl

### Start Infrastructure

Run from the repository root:

```bash
docker compose -f infrastructure/docker-compose.yml up -d
```

### Bootstrap Messaging Resources

```bash
./infrastructure/nats/scripts/bootstrap.sh
```

The bootstrap script provisions the following resources if they do not already exist:

- TELEMETRY stream
- TELEMETRY_PROCESSOR durable pull consumer

Existing resources and stored messages are preserved during normal repeated execution.

The script does not automatically reconcile configuration differences.

### Configuration Files

| File | Purpose |
|---|---|
| nats/nats-server.conf | NATS server configuration |
| nats/streams/telemetry.json | TELEMETRY stream configuration |
| nats/consumers/telemetry-processor.json | Durable consumer configuration |
| nats/scripts/bootstrap.sh | Messaging resource provisioning |

### Environment Variables

| Variable | Default |
|---|---|
| NATS_URL | nats://127.0.0.1:4222 |
| NATS_MONITOR_URL | http://127.0.0.1:8222 |

### Verify Messaging Resources

```bash
nats --server nats://127.0.0.1:4222 stream info TELEMETRY

nats --server nats://127.0.0.1:4222 \
  consumer info TELEMETRY TELEMETRY_PROCESSOR
```

### Related Documentation
- [Messaging Architecture](../docs/architecture/messaging-architecture.md)
- [Messaging Infrastructure Verification Report](../docs/verification/messaging-infrastructure-verification.md)
- [ADR-0007: At-Least-Once Delivery and Idempotent Processing](../docs/adr/decisions/0007-at-least-once-delivery.md)


## Starting the Infrastructure

All commands assume execution from the repository root.

### NATS Only

NATS remains the default infrastructure service.
No database credentials are required.

~~~bash
docker compose -f infrastructure/docker-compose.yml up -d
~~~

### PostgreSQL Credential Configuration

Create the local environment file only if it does not
already exist:

~~~bash
if [ ! -e infrastructure/.env ]; then
    cp infrastructure/.env.example infrastructure/.env
fi
chmod 600 infrastructure/.env
~~~

Configure a randomly generated 64-character lowercase
hexadecimal password for `SITUATION_DB_PASSWORD` in
`infrastructure/.env`.

For database bootstrap and schema migrations, configure
the two additional application role credentials as
described in the
[Database Credentials](#database-credentials) section.

Preserve the existing administrative password when
adding credentials to an initialized environment.

The actual environment file is excluded from version control.
Only the credential template is maintained in the repository.

Never commit or expose actual credentials.

An exported shell variable can override the value supplied
through the environment file.

Changing the environment variable does not rotate an
existing database password.

### PostgreSQL Only

~~~bash
unset SITUATION_DB_PASSWORD

docker compose --env-file infrastructure/.env \
  -f infrastructure/docker-compose.yml \
  --profile database up -d --no-deps \
  --wait --wait-timeout 120 postgresql
~~~

### Complete Local Infrastructure

~~~bash
unset SITUATION_DB_PASSWORD

docker compose --env-file infrastructure/.env \
  -f infrastructure/docker-compose.yml \
  --profile database up -d
~~~

Initialize JetStream resources separately using the
existing bootstrap script when required.

## Checking Infrastructure Status

For NATS only:

~~~bash
docker compose -f infrastructure/docker-compose.yml ps
~~~

For the complete infrastructure:

~~~bash
docker compose --env-file infrastructure/.env \
  -f infrastructure/docker-compose.yml \
  --profile database ps
~~~

## Viewing Logs

~~~bash
docker compose -f infrastructure/docker-compose.yml logs -f nats
~~~

~~~bash
docker compose --env-file infrastructure/.env \
  -f infrastructure/docker-compose.yml \
  --profile database logs -f postgresql
~~~

## Stopping the Infrastructure

Stop NATS independently:

~~~bash
docker compose -f infrastructure/docker-compose.yml stop nats
~~~

Stop PostgreSQL independently:

~~~bash
docker compose --env-file infrastructure/.env \
  -f infrastructure/docker-compose.yml \
  --profile database stop postgresql
~~~

Stop both services:

~~~bash
docker compose --env-file infrastructure/.env \
  -f infrastructure/docker-compose.yml \
  --profile database stop
~~~

## Removing Infrastructure Containers

For a NATS-only environment:

~~~bash
docker compose -f infrastructure/docker-compose.yml down
~~~

For the complete infrastructure:

~~~bash
docker compose --env-file infrastructure/.env \
  -f infrastructure/docker-compose.yml \
  --profile database down
~~~

Persistent data volumes are retained by default.

**Warning:** Using `docker compose down -v` removes the
associated named volumes and their stored data.

Persistent volumes are not a substitute for backups.

## NATS JetStream

NATS JetStream provides the asynchronous event messaging infrastructure for Project SITUATION.
### Configuration
| Parameter | Value |
|---|---|
| Server name | situation-nats |
| Server version | 2.15.3 |
| Client endpoint | nats://127.0.0.1:4222 |
| Monitoring endpoint | http://127.0.0.1:8222 |
| JetStream | Enabled |
| Deployment topology | Standalone |
| Maximum memory storage | 64 MiB |
| Maximum file storage | 1 GiB |
| Configured storage directory | /data/jetstream |
| Effective JetStream directory | /data/jetstream/jetstream |
| Persistent volume | nats-data |

### Health Check

```bash
curl -fsS 'http://localhost:8222/healthz?js-enabled-only=true'
```

Expected response:

```json
{"status":"ok"}
```

### Monitoring Endpoints
| Endpoint | Description |
|---|---|
| /healthz | Server health |
| /varz | General server statistics |
| /jsz | JetStream statistics |
| /connz | Client connections |
| /subsz | Subscription statistics |
| /routez | Cluster routing information |

Example:

```bash
curl -fsS http://localhost:8222/jsz | python3 -m json.tool
```

### Resource Monitoring

```bash
docker stats --no-stream situation-nats
```

## Initial Verification
Verification date: 2026-12-04.

The following infrastructure capabilities were verified:
- Successful Docker Compose deployment.
- Dedicated Docker network creation.
- Persistent volume creation.
- NATS Server startup.
- Configuration file loading.
- JetStream initialization.
- Successful health check.
- Monitoring endpoint availability.
- Configured JetStream storage limits.

Event persistence, message delivery, consumer acknowledgements, and recovery behavior will be verified through subsequent integration tests.

## Initial Resource Baseline

Development environment:
- Intel MacBook Pro.
- 8 GB host RAM.
- macOS 15.8.3.
- Docker Desktop.
- NATS Server 2.15.3.
- Idle workload without telemetry streams or consumers.

| Metric | Observed value |
|---|---|
| Container startup | 0.4 seconds |
| JetStream initialization | 576.175 microseconds |
| Container memory usage | 8.512 MiB |
| Container CPU usage | 0.15% |
| Container PIDs | 9 |
| JetStream streams | 0 |
| JetStream consumers | 0 |
| JetStream messages | 0 |
| JetStream API errors | 0 |

These measurements represent an initial idle-state baseline, not a performance benchmark.
Docker Desktop virtual machine overhead is not included in the container resource measurements.

## PostgreSQL and PostGIS

The local database infrastructure provides the foundation
for persistent operational state and geographic data processing.

Application schemas, migrations, service-specific database
roles and telemetry persistence are not yet implemented.

### Configuration

| Parameter | Value |
|---|---|
| PostgreSQL version | 18.7 |
| PostGIS version | 3.7.0 |
| Compose service | postgresql |
| Compose profile | database |
| Container name | situation-postgresql |
| Database name | situation |
| Bootstrap administrator | situation_admin |
| Host endpoint | 127.0.0.1:5432 |
| Docker network endpoint | postgresql:5432 |
| Host authentication | SCRAM-SHA-256 |
| Password encryption | SCRAM-SHA-256 |
| Database encoding | UTF8 |
| Time zone | UTC |
| Persistent volume | postgresql-data |
| Volume mount | /var/lib/postgresql |
| Effective data directory | /var/lib/postgresql/18/docker |
| Container memory limit | 1 GiB |
| Container CPU limit | 2 |
| Shared memory | 128 MiB |

The container image is pinned to an explicit version tag
and immutable repository digest:

~~~text
postgis/postgis:18-3.7@sha256:7ef5be7f9886f2e5d47862ab9beb1f69e773e72d0148efaf77354784ed532142
~~~

The selected image provides a Linux/AMD64 runtime.
Native ARM64 execution has not been verified.

### Credential Handling

The startup guard rejects an empty password before
delegating to the original container entrypoint.
This applies to both new and initialized databases.

The guard verifies that a password is configured,
not that it matches an existing database credential.

Changing the environment variable does not rotate
the password stored in an initialized database.

The bootstrap administrator is intended for local
administration and infrastructure initialization only.
Application services shall use separate restricted
runtime roles in accordance with ADR-0006.

Docker administrators can inspect container environment
variables. This approach is not production secret management.

### Health and Connectivity

The container health check uses `pg_isready`.
Database readiness alone does not establish successful
password authentication.

~~~bash
docker inspect --format '{{.State.Health.Status}}' \
  situation-postgresql
~~~

Expected result: `healthy`.

Verify authenticated connectivity and database versions:

~~~bash
docker exec situation-postgresql sh -ec '
  export PGPASSWORD="$POSTGRES_PASSWORD"
  exec psql -X -h 127.0.0.1 \
    -U "$POSTGRES_USER" -d "$POSTGRES_DB" \
    -w -v ON_ERROR_STOP=1 \
    -c "SELECT version(), postgis_lib_version();"
'
~~~

This command does not print the configured password.

### Persistent Storage

PostgreSQL data is stored in the named volume
`postgresql-data`.

The volume survives normal container stopping,
removal and recreation.

Do not remove the volume unless permanent deletion
of the stored database is intended.

### Automated Infrastructure Verification

Run from the repository root:

~~~bash
./infrastructure/postgresql/scripts/verify.sh
~~~

The tool creates an isolated Compose project with temporary
credentials, a dedicated container, network and database volume.
No database ports are published to the host.

The verification covers:

- Missing password rejection for new and initialized databases.
- Successful database initialization.
- Authenticated SQL connectivity.
- PostgreSQL and PostGIS versions.
- Database encoding, time zone and password encryption.
- Invalid password rejection.
- PostGIS spatial functionality.
- Relational and geographic data persistence.
- Container removal and recreation.
- Verification resource cleanup.

The tool returns a non-zero exit status if verification fails.
No existing development database is required.

### Verification Results

Verification date: 2026-12-17.

| Verification | Result |
|---|---|
| Initial automated verification | Passed, 18 seconds |
| Complete regression verification | Passed, 19 seconds |
| Regression exit code | 0 |
| Missing password rejection | Passed for new and initialized databases |
| Invalid password rejection | Passed |
| Relational and geographic data persistence | Passed |
| Test resource cleanup | Passed |
| Existing development infrastructure preservation | Passed |
| Independent NATS startup without database credentials | Passed |
| Development PostgreSQL container recreation | Passed |
| Original database cluster identity preservation | Passed |
| Host TCP endpoint and SCRAM negotiation | Passed |

Authenticated SQL connectivity was verified through TCP
inside the database container.

The host TCP endpoint and SCRAM authentication negotiation
were verified separately.

Authenticated host-side JDBC integration remains outside
the scope of this infrastructure verification.

### Initial Resource Observations

Measurements after the final development database
container recreation:

| Metric | NATS | PostgreSQL |
|---|---:|---:|
| Container memory usage | 32.22 MiB | 24.99 MiB |
| Container CPU usage | 0.86% | 0.14% |
| Container PIDs | 13 | 9 |

The development PostgreSQL container recreation completed
in approximately 6 seconds.

These are individual local resource observations,
not performance benchmarks or production capacity estimates.
Docker Desktop virtual machine overhead is excluded.

## Database Bootstrap and Schema Migrations

Database schema management follows
[ADR-0012](../docs/adr/decisions/0012-flyway-database-migrations.md)
and the database ownership principles defined in
[ADR-0006](../docs/adr/decisions/0006-database-ownership.md).

Flyway Community Edition 13.15.0 is executed as an
on-demand Docker Compose service using the `migration`
profile.

The container image is pinned to an explicit version
and immutable repository digest.

### Database Credentials

The local `infrastructure/.env` file contains three
independent database credentials:

| Variable | Database role |
|---|---|
| `SITUATION_DB_PASSWORD` | `situation_admin` |
| `SITUATION_DB_MIGRATOR_PASSWORD` | `situation_migrator` |
| `SITUATION_DB_TELEMETRY_PASSWORD` | `situation_telemetry` |

The credential file must:

- Be a regular file, not a symbolic link.
- Have file permissions `0600`.
- Contain each required variable exactly once.
- Use distinct, randomly generated passwords.
- Use 64 lowercase hexadecimal characters per password.
- Remain outside version control.

The tracked `.env.example` file documents the required
variables without containing actual credentials.

For a new environment, copy the example file to `.env`
and configure all three credentials.

A suitable password can be generated using Python's
`secrets.token_hex(32)` function.

Do not overwrite an existing administrative password.
Changing the environment file does not rotate passwords
stored in an existing PostgreSQL database.

Passwords and SCRAM verifiers must not be included in
repository files, issue descriptions or diagnostic output.

Access to the local Docker daemon must also be restricted,
as container configuration and environment variables may
contain sensitive information.

### Database Startup

Run the following commands from the repository root.

After configuring `infrastructure/.env`, start PostgreSQL:

```bash
unset SITUATION_DB_PASSWORD

docker compose \
    --env-file infrastructure/.env \
    -f infrastructure/docker-compose.yml \
    --profile database \
    up -d --no-deps --wait --wait-timeout 120 postgresql
```

The normal NATS-only startup remains independent of
database bootstrap and migration execution.

### Bootstrap Database Roles and Schemas

```bash
./infrastructure/postgresql/scripts/bootstrap.sh
```

Bootstrap establishes:

- Dedicated migration and telemetry runtime roles.
- The `telemetry` and `migration` schemas.
- Database and schema access boundaries.
- Restricted default privileges.
- Explicit role-specific search paths.

Application role credentials are converted to SCRAM-SHA-256
verifiers before role creation.

Bootstrap supports both new databases and existing database
volumes. Repeated execution preserves existing passwords.

Both application role credentials are authenticated after
the bootstrap SQL transaction commits.

If authentication fails, investigate the configured
credentials before continuing. Previously committed
bootstrap changes are not automatically rolled back.

### Apply Database Migrations

```bash
./infrastructure/postgresql/scripts/migrate.sh migrate
```

The migration runner requires a healthy development
PostgreSQL container and valid credential configuration.

Flyway executes using the dedicated migration role,
not the administrative or telemetry runtime role.

The migration container runs as a non-root user,
with Linux capabilities dropped, privilege escalation
disabled and migration files mounted read-only.

The container is removed after execution.

No continuously running Flyway service is required.

### Validate Database Migrations

```bash
./infrastructure/postgresql/scripts/migrate.sh validate
```

Validation detects unexpected changes to applied
migration files, including checksum mismatches.

### Inspect Migration Status

```bash
./infrastructure/postgresql/scripts/migrate.sh info
```

The initial migration is:

`postgresql/migrations/V1__initial_operational_schema.sql`

After successful deployment, the database contains:

| Database object | Owner |
|---|---|
| `telemetry.mobile_unit_state` | `situation_migrator` |
| `telemetry.processed_events` | `situation_migrator` |
| `migration.flyway_schema_history` | `situation_migrator` |

A repeated `migrate` operation reports that the schema
is up to date when no new migrations are available.

Flyway may display a sign-in notification. Authentication
with a Redgate account was not required for the Community
Edition operations verified in this implementation.

### Migration Safety

Applied migration files must not be modified.

Introduce subsequent schema changes through new
versioned SQL migration files.

The standard migration runner only accepts `migrate`,
`validate` and `info`.

Flyway clean is disabled. The runner also rejects
`repair`, `baseline` and `undo`.

Automatic schema creation and baseline-on-migrate
are disabled.

Do not bypass migration safety controls to resolve
validation failures without investigating their cause.

### Automated Migration Verification

Run the complete isolated verification suite:

```bash
./infrastructure/postgresql/scripts/verify-migrations.sh
```

The verification suite requires Docker, Bash and Python 3.

It creates temporary PostgreSQL infrastructure with
independent credentials, an internal Docker network,
a dedicated volume and no published database ports.

The suite covers:

| Group | Verification scope |
|---|---|
| MV-01 | Bootstrap, credentials and database privileges |
| MV-02 | Migration lifecycle and checksum validation |
| MV-03 | Schema ownership and data integrity |
| MV-04 | Runtime access control |
| MV-05 | Spatial and temporal correctness |
| MV-06 | Persistence and infrastructure isolation |

The existing PostgreSQL infrastructure verification
script remains available independently:

```bash
./infrastructure/postgresql/scripts/verify.sh
```

#### Reference Verification Results

The complete migration verification was successfully
executed on 18 December 2026.

| Attribute | Result |
|---|---|
| PostgreSQL version | 18.7 |
| PostGIS version | 3.7.0 |
| Flyway version | 13.15.0 Community Edition |
| Container platform | Linux / AMD64 |
| Verification groups | 6 of 6 passed |
| Negative integrity tests | 13 of 13 passed |
| Denied runtime SQL operations | 10 of 10 passed |
| Captured logs inspected | 16 |
| Credential leakage in inspected logs | None detected |
| Development container identities | Unchanged |
| Temporary resource cleanup | Passed |
| Total execution time | 49.468 seconds |

The verification also confirmed that operational data,
processed event records, migration history and database
credentials survived database container recreation.

The actual Compose-based migration runner was subsequently
verified against the existing development database.

Migration V1 was applied successfully. Validation and
repeated migration execution succeeded without recreating
the PostgreSQL or NATS development containers.

The verification is currently executed locally and is not
part of the existing Maven CI workflow.

### Current Scope

The database schema is available for subsequent
Telemetry Processing Service integration.

Application-level persistence, transactional idempotency
and stale telemetry protection are not yet implemented.

The database infrastructure and migration procedures are
intended for local development and isolated verification.

Production deployment, backup and recovery, credential
rotation and comprehensive container security assessment
remain separate work items.

## Security Considerations
The current infrastructure configuration is intended exclusively for local development.
Published ports are bound to the host loopback interface.
PostgreSQL uses password-based SCRAM-SHA-256 host
authentication. The local NATS configuration does not yet
implement client authentication or authorization.

Application-specific database roles and grants, production
secret management, TLS encryption, production-grade
monitoring, backup procedures and high-availability
deployment are not yet implemented.

Both infrastructure services are standalone deployments.
Host loopback bindings do not isolate services from other
containers attached to the same Docker network.
The standalone NATS server represents a single point of failure.
This configuration must not be used unchanged in production environments.

## Related Architecture Decisions
- [ADR-0006 - Define Database Ownership and Access Boundaries](../docs/adr/decisions/0006-database-ownership.md)
- [ADR-0002 – Adopt NATS JetStream for Event Messaging](../docs/adr/decisions/0002-nats-jetstream.md)
- [ADR-0003 – Use Protocol Buffers for Event Serialization](../docs/adr/decisions/0003-protocol-buffers.md)
- [ADR-0008 – Adopt Docker Compose for Local Infrastructure](../docs/adr/decisions/0008-docker-compose.md)

## References
- https://docs.nats.io/
- https://docs.docker.com/compose/
- https://www.postgresql.org/docs/18/
- https://postgis.net/documentation/
- https://github.com/postgis/docker-postgis
