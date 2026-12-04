# Mobile Unit Simulator

## Overview

The Mobile Unit Simulator is a lightweight Java application that generates synthetic mobile unit position telemetry for Project SITUATION.

It simulates geographically distributed mobile units moving within a configurable circular area and publishes their position observations to NATS JetStream using shared Protocol Buffers event contracts.

The simulator is intended for local development, integration testing, architecture validation and demonstration purposes.

## Implementation Status

Implemented and verified:

- Configurable mobile unit simulation.
- Deterministic movement using a configurable random seed.
- Geographic simulation boundaries.
- Immutable mobile unit domain model.
- Protocol Buffers event generation.
- Unique event identifiers and observation timestamps.
- Synchronous JetStream publish acknowledgements.
- Broker-side duplicate detection.
- Continuous and finite execution modes.
- Graceful shutdown.
- Automated unit and integration tests.

## Technology Stack

| Technology | Version |
|---|---|
| Java | 21 |
| NATS Java Client | 2.21.1 |
| Protocol Buffers | 4.33.0 |
| SLF4J | 2.0.17 |
| Logback | 1.5.18 |
| JUnit Jupiter | 5.13.4 |
| NATS Server | 2.15.3 |

The simulator intentionally uses plain Java instead of Spring Boot to minimize runtime overhead and infrastructure dependencies.

## Architecture

The application separates simulation logic, event creation, messaging infrastructure and runtime lifecycle management.

```text
MobileUnitSimulatorApplication
              |
       SimulatorRuntime
              |
    +---------+----------+
    |         |          |
Simulation  Event     Telemetry
 Engine     Factory   Publisher
    |                    |
MobileUnit          JetStream
                    Publisher
                         |
                   NATS JetStream
```

### Package Responsibilities

| Package | Responsibility |
|---|---|
| config | Environment-based configuration and validation |
| domain | Immutable mobile unit domain model |
| simulation | Deterministic geographic movement |
| telemetry | Protocol Buffers event creation |
| messaging | Publishing abstraction and JetStream implementation |
| runtime | Simulation execution and lifecycle management |

The runtime depends on the TelemetryPublisher interface rather than a concrete messaging implementation. This enables isolated unit testing without a running NATS server.

## Prerequisites

- Java 21
- Maven
- Docker and Docker Compose
- NATS CLI
- Locally installed shared event contracts

Run the following commands from the repository root.

### Build Shared Event Contracts

```bash
mvn -f schemas/pom.xml clean install
```

### Start Messaging Infrastructure

```bash
docker compose -f infrastructure/docker-compose.yml up -d

./infrastructure/nats/scripts/bootstrap.sh
```

### Build the Simulator

```bash
mvn -f simulators/mobile-unit-simulator/pom.xml clean package
```

## Configuration

Configuration is provided through environment variables.

| Variable | Default | Description |
|---|---|---|
| NATS_URL | nats://127.0.0.1:4222 | NATS server URL |
| SIMULATOR_SOURCE | mobile-unit-simulator | Event source identifier |
| MOBILE_UNIT_COUNT | 10 | Number of simulated mobile units |
| UPDATE_INTERVAL_MS | 1000 | Simulation update interval |
| CENTER_LATITUDE | 62.2426 | Simulation center latitude |
| CENTER_LONGITUDE | 25.7473 | Simulation center longitude |
| SIMULATION_RADIUS_METERS | 3000 | Maximum distance from simulation center |
| MIN_SPEED_KMH | 10 | Minimum initial unit speed |
| MAX_SPEED_KMH | 60 | Maximum initial unit speed |
| RANDOM_SEED | 42 | Deterministic simulation seed |
| MAX_TICKS | 0 | Maximum completed ticks; zero enables continuous execution |
| LOG_LEVEL | INFO | Application logging level |

The default simulation area is located in Jyväskylä, Finland.

All generated observations are synthetic.

## Running the Simulator

### Continuous Execution

```bash
mvn -f simulators/mobile-unit-simulator/pom.xml exec:java
```

Press Ctrl+C to request graceful shutdown.

### Finite Execution

```bash
MOBILE_UNIT_COUNT=10 \
UPDATE_INTERVAL_MS=1000 \
MAX_TICKS=5 \
mvn -f simulators/mobile-unit-simulator/pom.xml exec:java
```

This configuration generates 50 position observations during a successful execution.

### Custom Simulation

```bash
MOBILE_UNIT_COUNT=20 \
UPDATE_INTERVAL_MS=2000 \
RANDOM_SEED=123 \
MAX_TICKS=10 \
mvn -f simulators/mobile-unit-simulator/pom.xml exec:java
```

## Event Publishing

Position observations are published using the following messaging contract.

| Property | Value |
|---|---|
| Stream | TELEMETRY |
| Subject | situation.telemetry.mobileunit.position.v1 |
| Event type | telemetry.mobileunit.position |
| Schema version | 1 |
| Serialization | Protocol Buffers |
| Content-Type | application/x-protobuf |
| Nats-Msg-Id | Event identifier |

Each new observation receives a unique event identifier. Republishing the same event preserves its identifier and allows JetStream to detect duplicates within the configured duplicate detection window.

A successful publication requires a JetStream publish acknowledgement.

Broker-side duplicate detection does not provide end-to-end exactly-once processing.

## Testing

### Unit Tests

```bash
RUN_NATS_INTEGRATION_TESTS=false \
mvn -f simulators/mobile-unit-simulator/pom.xml clean test
```

The unit test suite contains 47 tests covering configuration, domain validation, simulation behavior, event creation and runtime lifecycle management.

The integration test is intentionally skipped during ordinary unit test execution.

### Integration Test

Start an isolated NATS server:

```bash
docker run -d \
  --name situation-nats-integration-test \
  -p 127.0.0.1:14222:4222 \
  -p 127.0.0.1:18222:8222 \
  -v "$PWD/infrastructure/nats/nats-server.conf:/etc/nats/nats-server.conf:ro" \
  -v situation-nats-integration-test-data:/data \
  nats:2.15.3 \
  -c /etc/nats/nats-server.conf
```

Provision JetStream resources:

```bash
NATS_URL=nats://127.0.0.1:14222 \
NATS_MONITOR_URL=http://127.0.0.1:18222 \
./infrastructure/nats/scripts/bootstrap.sh
```

Execute the integration test:

```bash
RUN_NATS_INTEGRATION_TESTS=true \
mvn -f simulators/mobile-unit-simulator/pom.xml \
  -Dtest=JetStreamTelemetryPublisherIntegrationTest \
  test
```

The integration test verifies publication acknowledgements, stored Protobuf content, message subjects, headers and duplicate detection.

After testing, remove only the dedicated integration test resources:

```bash
docker stop situation-nats-integration-test
docker rm situation-nats-integration-test
docker volume rm situation-nats-integration-test-data
```

Do not remove the primary development environment or its data volume.

## Monitoring

Inspect the telemetry stream:

```bash
nats --server nats://127.0.0.1:4222 \
  stream info TELEMETRY
```

Inspect the telemetry processing consumer:

```bash
nats --server nats://127.0.0.1:4222 \
  consumer info TELEMETRY TELEMETRY_PROCESSOR
```

Application logs report completed simulation ticks, acknowledged events, duplicate acknowledgements and lifecycle transitions.

## Known Limitations

- Only mobile unit position telemetry is currently generated.
- Movement is synthetic and does not follow a road network.
- Publishing is synchronous and single-threaded.
- Automatic publication retries and durable local buffering are not implemented.
- Publication failures terminate the current execution.
- Shutdown responsiveness depends on the update interval and ongoing publishing operations.
- Broker duplicate detection is limited to the configured two-minute window.
- Consumer-side idempotency is not implemented by the simulator.
- Network interruption and broker failure scenarios require additional testing.
- Production throughput and latency targets have not been verified.
- Authentication and TLS are not configured in the local development environment.

## Related Documentation

- [Shared Event Contracts](../../schemas/README.md)
- [Infrastructure](../../infrastructure/README.md)
- [Messaging Architecture](../../docs/architecture/messaging-architecture.md)
- [Architecture Decision Records](../../docs/adr/README.md)
- [Simulator Verification Report](../../docs/verification/mobile-unit-simulator-verification.md)
