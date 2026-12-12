# Project SITUATION – Infrastructure

## Overview
This directory contains the local development infrastructure for Project SITUATION.
Infrastructure components are managed using Docker Compose to provide a reproducible and isolated development environment.
Application services may initially run natively on the development workstation to minimize resource consumption.

## Infrastructure Components
| Component | Technology | Version | Status |
|---|---|---|---|
| Event Broker | NATS JetStream | 2.15.3 | Operational |
| Operational Database | PostgreSQL / PostGIS | TBD | Planned |
| Monitoring | TBD | TBD | Planned |

## Prerequisites
- Docker Engine or Docker Desktop.
- Docker Compose v2 or later.
- Available local TCP ports 4222 and 8222.

## Directory Structure

```text
infrastructure/
├── README.md
├── docker-compose.yml
└── nats/
    └── nats-server.conf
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

Execute the following command from the project root:

```bash
docker compose -f infrastructure/docker-compose.yml up -d
```

## Checking Infrastructure Status

```bash
docker compose -f infrastructure/docker-compose.yml ps
```

## Viewing Logs

```bash
docker compose -f infrastructure/docker-compose.yml logs -f nats
```

## Stopping the Infrastructure

```bash
docker compose -f infrastructure/docker-compose.yml stop
```

## Removing Infrastructure Containers

```bash
docker compose -f infrastructure/docker-compose.yml down
```

Persistent data volumes are retained by default.

**Warning:** Using `docker compose down -v` removes the associated named volumes and their stored data.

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

## Security Considerations
The current infrastructure configuration is intended exclusively for local development.
Published ports are bound to the host loopback interface.
Authentication, authorization, TLS encryption, production-grade monitoring, backup procedures, and high-availability deployment are not yet implemented.
The standalone NATS server represents a single point of failure.
This configuration must not be used unchanged in production environments.

## Related Architecture Decisions
- [ADR-0002 – Adopt NATS JetStream for Event Messaging](../docs/adr/decisions/0002-nats-jetstream.md)
- [ADR-0003 – Use Protocol Buffers for Event Serialization](../docs/adr/decisions/0003-protocol-buffers.md)
- [ADR-0008 – Adopt Docker Compose for Local Infrastructure](../docs/adr/decisions/0008-docker-compose.md)

## References
- https://docs.nats.io/
- https://docs.docker.com/compose/
