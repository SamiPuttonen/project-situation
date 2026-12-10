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
- Adaptive substep movement for small simulation areas.
- Bounded simulation workload with pre-update validation.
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

## Simulation Movement and Boundary Handling

The simulation engine generates deterministic geographic movement using a configurable random seed, initial unit speeds and heading adjustments.

To prevent oversized movement steps from causing stationary mobile units in small simulation areas, movement is divided into smaller substeps when necessary.

### Adaptive Movement Substeps

- The maximum substep distance is 50% of the configured simulation radius.
- The required number of substeps is calculated individually for each mobile unit.
- Movement remains within the configured geographic simulation boundary.
- Boundary crossings trigger a redirection toward the simulation center.
- Multi-substep movement applies an additional 30-degree heading offset during boundary redirection to reduce repetitive movement patterns.
- Normal single-step movement retains its original behavior.

### Simulation Workload Protection

The maximum number of movement substeps is limited to 1,000 per mobile unit per simulation tick.

The required workload is validated for all mobile units before simulation state is modified or random values are consumed.

If the required substep count exceeds the supported limit, the simulation engine rejects the tick with an `IllegalArgumentException`.

This prevents excessive individual movement workloads and preserves simulation state and deterministic behavior when a tick is rejected by workload validation.

The limit applies to individual mobile units rather than the aggregate workload of the entire simulation.

### Movement Guarantees and Limitations

The movement algorithm is intended for synthetic telemetry generation rather than physically accurate mobility modeling.

The boundary redirection strategy is heuristic and does not guarantee nonzero displacement between every pair of consecutive observations.

The original small-area movement defect and the corrected behavior are covered by deterministic regression tests.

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

The unit test suite contains 53 tests covering configuration, domain validation, simulation behavior, event creation and runtime lifecycle management.

### Unit Test Inventory

| Test Class | Tests |
|---|---:|
| SimulatorConfigTest | 10 |
| MobileUnitTest | 8 |
| SimulationEngineTest | 19 |
| TelemetryEventFactoryTest | 9 |
| SimulatorRuntimeTest | 7 |
| **Total** | **53** |

Six additional simulation engine tests were introduced following the Sprint 2 AI-assisted code review.

These tests verify:

- Movement within a small simulation area.
- Geographic boundary preservation across multiple ticks.
- Deterministic substep movement.
- Sustained movement and preservation of unit identifiers and speeds.
- Stationary behavior of zero-speed mobile units.
- Rejection of excessive substep workloads without modifying simulation state or deterministic randomization.

All 53 unit tests passed during the post-code-review regression verification on 2026-12-08.

The integration test is intentionally skipped during ordinary unit test execution and must be enabled separately.

### Integration Test

The integration test uses an isolated NATS JetStream environment to avoid modifying the primary development environment.

| Property | Value |
|---|---|
| Container | situation-nats-e2e |
| Image | nats:2.15.3 |
| Client port | 14222 |
| Monitoring port | 18222 |
| Persistent volume | situation-nats-e2e-data |

#### Initial Environment Provisioning

If the dedicated E2E environment does not already exist, create it from the repository root:

```bash
docker run -d \
  --name situation-nats-e2e \
  -p 127.0.0.1:14222:4222 \
  -p 127.0.0.1:18222:8222 \
  -v "$PWD/infrastructure/nats/nats-server.conf:/etc/nats/nats-server.conf:ro" \
  -v situation-nats-e2e-data:/data \
  nats:2.15.3 \
  -c /etc/nats/nats-server.conf
```

Verify JetStream health:

```bash
curl -fsS \
  'http://localhost:18222/healthz?js-enabled-only=true'
```

Provision JetStream resources:

```bash
NATS_URL=nats://127.0.0.1:14222 \
NATS_MONITOR_URL=http://127.0.0.1:18222 \
bash infrastructure/nats/scripts/bootstrap.sh
```

#### Reusing an Existing Environment

If the E2E environment has already been provisioned and stopped, restart the existing container:

```bash
docker start situation-nats-e2e
```

Verify JetStream health before executing the integration test.

#### Running the Integration Test

```bash
RUN_NATS_INTEGRATION_TESTS=true \
mvn -f simulators/mobile-unit-simulator/pom.xml \
  -Dtest=JetStreamTelemetryPublisherIntegrationTest \
  test
```

The integration test verifies publication acknowledgements, stored Protobuf content, message subjects, headers and duplicate detection.

The integration test passed during the post-code-review regression verification on 2026-12-08.

#### Regression Verification Summary

| Test Category | Passed | Failures | Errors |
|---|---:|---:|---:|
| Unit tests | 53 | 0 | 0 |
| Integration tests | 1 | 0 | 0 |
| **Total** | **54** | **0** | **0** |

All 54 simulator tests passed across the separate unit and integration test executions.

#### Test Environment Cleanup

After testing, stop the dedicated E2E container:

```bash
docker stop situation-nats-e2e
```

Retain the container and its persistent volume for future regression verification.

Test messages remain subject to the configured JetStream retention limits.

Do not remove the primary development environment, the dedicated service integration test environment or their persistent data volumes.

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
- Boundary redirection uses a heuristic movement strategy rather than a physically accurate reflection model.
- Nonzero displacement between every pair of consecutive position observations is not guaranteed.
- Movement is limited to 1,000 substeps per mobile unit per simulation tick.
- Extremely small simulation areas may introduce floating-point precision limitations.
- Aggregate substep workload and worst-case simulation performance have not been benchmarked.

## Related Documentation

- [Shared Event Contracts](../../schemas/README.md)
- [Infrastructure](../../infrastructure/README.md)
- [Messaging Architecture](../../docs/architecture/messaging-architecture.md)
- [Architecture Decision Records](../../docs/adr/README.md)
- [Simulator Verification Report](../../docs/verification/mobile-unit-simulator-verification.md)
- [Sprint 2 Final Regression Verification](../../docs/verification/sprint-02-final-regression-verification.md)
- [Sprint 2 Code Review Verification](../../docs/verification/sprint-02-code-review-verification.md)
