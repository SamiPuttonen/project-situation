# Telemetry Processing Service

## 1. Overview

The Telemetry Processing Service is a backend component of Project SITUATION — a distributed real-time situational awareness platform.

The service consumes telemetry events from NATS JetStream, deserializes and validates Protocol Buffers messages, executes telemetry processing logic, and manages message acknowledgment and retry behavior.

The current implementation establishes the event processing foundation for future persistent situational awareness capabilities.

**Current version:** 0.1.0-SNAPSHOT

**Development phase:** Sprint 2 — Event Messaging Foundation

## 2. Responsibilities

The service is responsible for:

- Establishing and maintaining NATS connectivity.
- Consuming telemetry events through a durable JetStream pull consumer.
- Deserializing Protocol Buffers event payloads.
- Validating event metadata and telemetry data.
- Executing telemetry processing logic.
- Acknowledging successfully processed messages.
- Requesting delayed redelivery after processing failures.
- Terminating invalid or unsupported messages.
- Managing the consumer worker lifecycle.
- Providing application health and readiness information.
- Collecting runtime processing statistics.
- Supporting graceful application shutdown.

## 3. Architecture

The service participates in the asynchronous telemetry processing pipeline.

```text
Mobile Unit Simulator
        |
        | Protocol Buffers
        v
NATS JetStream
        |
        | TELEMETRY stream
        | TELEMETRY_PROCESSOR durable consumer
        v
Telemetry Processing Service
        |
        +-- Event Deserialization
        +-- Event Validation
        +-- Event Processing
        +-- Message Acknowledgment
        +-- Runtime Statistics
        +-- Health and Monitoring
```

The current implementation processes mobile unit position events.

Persistent database storage and downstream state event publication are planned for future development.

## 4. Technology Stack

| Technology | Version |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.3 |
| NATS Server | 2.15.3 |
| NATS Java Client | 2.21.1 |
| Protocol Buffers | 4.33.0 |
| JaCoCo | 0.8.14 |
| Build system | Apache Maven |
| Unit testing | JUnit and Mockito |
| Integration testing | Maven Failsafe |
| Infrastructure | Docker and Docker Compose |

## 5. Prerequisites

The following components are required for local service execution:

- Java Development Kit 21.
- Apache Maven.
- Docker and Docker Compose.
- NATS CLI.
- A running NATS JetStream server.
- The shared Project SITUATION event contracts.

Unit tests can be executed without a running NATS server or Docker environment.

Integration tests require the isolated NATS test environments described below.

## 6. Project Structure

```text
telemetry-processing-service/
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/com/situation/telemetry/
    │   │   ├── config/
    │   │   ├── messaging/
    │   │   ├── monitoring/
    │   │   ├── processing/
    │   │   ├── runtime/
    │   │   ├── validation/
    │   │   └── TelemetryProcessingApplication.java
    │   └── resources/
    │       └── application.yml
    └── test/
        └── java/com/situation/telemetry/
            ├── config/
            ├── integration/
            ├── messaging/
            ├── monitoring/
            ├── processing/
            ├── runtime/
            └── validation/
```

### Package Responsibilities

| Package | Responsibility |
|---|---|
| config | Application configuration and NATS connectivity |
| messaging | JetStream consumption, deserialization and message handling |
| monitoring | Health indicators and processing statistics |
| processing | Telemetry processing abstraction and implementation |
| runtime | Consumer worker execution and lifecycle management |
| validation | Event metadata and telemetry validation |

## 7. Configuration

Application configuration is defined in:

`src/main/resources/application.yml`

Configuration values can be overridden using environment variables.

### 7.1. NATS Configuration

| Environment variable | Default value |
|---|---|
| NATS_URL | nats://127.0.0.1:4222 |
| NATS_CONNECTION_NAME | telemetry-processing-service |
| NATS_CONNECTION_TIMEOUT | 5s |
| NATS_RECONNECT_WAIT | 2s |
| NATS_MAX_RECONNECTS | -1 |
| NATS_STREAM | TELEMETRY |
| NATS_CONSUMER | TELEMETRY_PROCESSOR |

A maximum reconnect value of `-1` enables unlimited reconnection attempts after an established connection is interrupted.

Initial NATS connection establishment is fail-fast.

### 7.2. Consumer Configuration

| Environment variable | Default value |
|---|---|
| CONSUMER_BATCH_SIZE | 10 |
| CONSUMER_FETCH_TIMEOUT | 1s |

### 7.3. Runtime Configuration

| Environment variable | Default value |
|---|---|
| RUNTIME_AUTO_STARTUP | false |
| RUNTIME_FAILURE_BACKOFF | 2s |
| RUNTIME_SHUTDOWN_TIMEOUT | 15s |
| SPRING_SHUTDOWN_TIMEOUT | 25s |

Automatic consumer worker startup is disabled by default.

Set `RUNTIME_AUTO_STARTUP=true` to enable active telemetry consumption.

### 7.4. HTTP Server Configuration

| Environment variable | Default value |
|---|---|
| SERVER_ADDRESS | 127.0.0.1 |
| SERVER_PORT | 8081 |

### 7.5. Logging Configuration

| Environment variable | Default value |
|---|---|
| LOG_LEVEL | INFO |
| TELEMETRY_LOG_LEVEL | INFO |

Set `TELEMETRY_LOG_LEVEL=DEBUG` to enable detailed telemetry processing logs.

## 8. Building the Service

### 8.1. Build Shared Event Contracts

From the repository root:

```bash
cd schemas
mvn clean install
cd ..
```

This generates the Java Protocol Buffers classes and installs the shared event contracts into the local Maven repository.

### 8.2. Build the Telemetry Processing Service

From the repository root:

```bash
cd services/telemetry-processing-service
mvn clean verify
```

The verification lifecycle executes unit tests, generates code coverage reports, and enforces the configured quality gates.

## 9. Running the Service

### 9.1. Start Development Infrastructure

From the repository root:

```bash
docker compose -f infrastructure/docker-compose.yml up -d
```

Initialize the required JetStream stream and durable consumer:

```bash
bash infrastructure/nats/scripts/bootstrap.sh
```

Verify JetStream availability:

```bash
curl -fsS \
  'http://127.0.0.1:8222/healthz?js-enabled-only=true'
```

### 9.2. Start the Application

From the service directory:

```bash
mvn spring-boot:run
```

The application starts with automatic telemetry consumption disabled.

### 9.3. Start Active Telemetry Processing

```bash
RUNTIME_AUTO_STARTUP=true \
TELEMETRY_LOG_LEVEL=DEBUG \
mvn spring-boot:run
```

The service connects to the configured NATS server and starts the consumer worker.

### 9.4. Run the Mobile Unit Simulator

From the repository root, using a separate terminal:

```bash
cd simulators/mobile-unit-simulator

MOBILE_UNIT_COUNT=10 \
UPDATE_INTERVAL_MS=1000 \
MAX_TICKS=5 \
mvn compile exec:java
```

The simulator publishes 50 synthetic mobile unit position events to the development NATS environment.

### 9.5. Stop the Application

Press `Ctrl+C` when running the application in the foreground.

During graceful shutdown, the service requests consumer worker termination, waits for runtime shutdown, reports processing statistics, and closes application resources.

## 10. Message Processing

### 10.1. Supported Event

| Attribute | Value |
|---|---|
| Stream | TELEMETRY |
| Durable consumer | TELEMETRY_PROCESSOR |
| Subject | situation.telemetry.mobileunit.position.v1 |
| Event type | telemetry.mobileunit.position |
| Schema version | 1 |
| Serialization | Protocol Buffers |

Additional telemetry event types are defined in the shared event contracts but are not yet supported by the current processing implementation.

### 10.2. Processing Lifecycle

```text
Fetch message
      |
      v
Deserialize event
      |
      v
Validate event
      |
      v
Process event
      |
      v
Acknowledge message
```

### 10.3. Message Handling Outcomes

| Processing outcome | JetStream action |
|---|---|
| Successful processing | ACK |
| Invalid Protobuf payload | TERM |
| Invalid telemetry event | TERM |
| Unsupported event subject | TERM |
| Processing failure | Delayed NAK |

Processing failures request redelivery using a five-second delay.

Acknowledgment is requested only after successful processing.

A successful local acknowledgment invocation does not independently guarantee broker-confirmed acknowledgment.

### 10.4. Delivery Semantics

The service uses JetStream durable consumption with explicit acknowledgment.

The architecture follows at-least-once delivery semantics within the configured retention and delivery limits.

The development durable consumer uses:

| Attribute | Value |
|---|---|
| Delivery policy | All |
| Acknowledgment policy | Explicit |
| Acknowledgment timeout | 30 seconds |
| Maximum delivery attempts | 5 |
| Maximum pending acknowledgments | 1000 |
| Replay policy | Instant |

Invalid or unsupported messages are terminated for the relevant consumer.

Terminated messages may remain in the stream according to its retention policy.

Automatic dead-letter queue processing is not currently implemented.

### 10.5. Current Processing Implementation

The current `LoggingTelemetryEventProcessor` implementation logs validated telemetry events.

It does not persist telemetry data or modify durable application state.

Database-backed processing, persistent event deduplication, and transactional idempotency are planned for future development.

## 11. Health and Monitoring

The service exposes Spring Boot Actuator endpoints.

### 11.1. Available Endpoints

| Endpoint | Purpose |
|---|---|
| /actuator/health | Overall application health |
| /actuator/health/liveness | Application liveness |
| /actuator/health/readiness | Application readiness |
| /actuator/health/nats | NATS connectivity and required resources |
| /actuator/health/telemetryWorker | Consumer worker health |
| /actuator/info | Application information |
| /actuator/metrics | Available application metrics |

Example:

```bash
curl -fsS http://127.0.0.1:8081/actuator/health
```

### 11.2. Broker Interruption Behavior

The following behavior was verified with an active consumer worker:

| Health indicator | Normal | Broker unavailable | Recovered |
|---|---|---|---|
| Overall health | UP | DOWN | UP |
| Liveness | UP | UP | UP |
| Readiness | UP | DOWN | UP |
| NATS health | UP | DOWN | UP |
| Consumer worker | UP | UP | UP |

The application can remain live while temporarily unable to process telemetry events.

Readiness reflects NATS connectivity and consumer worker health.

When automatic consumer startup is disabled, the worker health indicator reports the intentionally disabled state as healthy.

Worker health does not independently guarantee active processing progress.

### 11.3. Processing Statistics

The service collects the following in-memory runtime statistics:

- Fetched batches.
- Received messages.
- Acknowledged messages.
- Retry requests.
- Terminated messages.
- Fetch failures.
- Message handling failures.

A processing statistics snapshot is logged during worker shutdown.

These statistics are not persisted across application restarts and are not currently exposed as dedicated Actuator metrics.

## 12. Testing and Code Quality

The Telemetry Processing Service includes an automated unit test suite covering configuration, event validation, message handling, monitoring, runtime execution and lifecycle management.

### 12.1. Run Unit Tests

```bash
mvn clean test
```

### 12.2. Run Full Build and Coverage Verification

```bash
mvn clean verify
```

The verification lifecycle generates JaCoCo coverage reports and enforces the following minimum coverage requirements:

| Metric | Minimum coverage |
|---|---:|
| Instruction coverage | 90% |
| Line coverage | 90% |
| Branch coverage | 95% |

The build fails if any configured coverage requirement is not satisfied.

### 12.3. Current Verification Baseline

| Metric | Result |
|---|---:|
| Unit tests | 249 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Instruction coverage | 93.60% |
| Line coverage | 92.15% |
| Branch coverage | 97.66% |

All mandatory coverage quality gates were satisfied.

### 12.4. Coverage Reports

Open the generated HTML coverage report on macOS:

```bash
open target/site/jacoco/index.html
```

XML and CSV coverage reports are also available under `target/site/jacoco/`.

Unit tests do not require a running NATS server or Docker environment.

The current JaCoCo coverage figures represent unit test execution.

For detailed verification results, accepted coverage gaps and quality gate acceptance criteria, see the [Unit Test Verification Report](../../docs/verification/telemetry-processing-unit-test-verification.md).

## 13. Integration Testing

Integration tests verify the service against real NATS JetStream infrastructure.

### 13.1. Isolated Test Environments

| Environment | Container | Client port | Monitoring port |
|---|---|---:|---:|
| Development | situation-nats | 4222 | 8222 |
| End-to-End Testing | situation-nats-e2e | 14222 | 18222 |
| Integration Testing | situation-nats-it | 24222 | 28222 |

The test environments use independent persistent Docker volumes.

Integration tests must not be executed against the development broker.

### 13.2. Start Existing Test Environments

If the isolated test containers have already been provisioned:

```bash
docker start situation-nats-e2e situation-nats-it
```

Verify both environments:

```bash
curl -fsS \
  'http://127.0.0.1:18222/healthz?js-enabled-only=true'

curl -fsS \
  'http://127.0.0.1:28222/healthz?js-enabled-only=true'
```

Both environments must contain the required TELEMETRY stream and TELEMETRY_PROCESSOR durable consumer.

### 13.3. Provision New Test Environments

If the test containers do not exist, execute the following commands from the repository root.

Create the E2E broker:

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

Create the integration test broker:

```bash
docker run -d \
  --name situation-nats-it \
  -p 127.0.0.1:24222:4222 \
  -p 127.0.0.1:28222:8222 \
  -v "$PWD/infrastructure/nats/nats-server.conf:/etc/nats/nats-server.conf:ro" \
  -v situation-nats-it-data:/data \
  nats:2.15.3 \
  -c /etc/nats/nats-server.conf
```

After both brokers are healthy, initialize their JetStream resources:

```bash
NATS_URL=nats://127.0.0.1:14222 \
NATS_MONITOR_URL=http://127.0.0.1:18222 \
bash infrastructure/nats/scripts/bootstrap.sh
```

```bash
NATS_URL=nats://127.0.0.1:24222 \
NATS_MONITOR_URL=http://127.0.0.1:28222 \
bash infrastructure/nats/scripts/bootstrap.sh
```

### 13.4. Execute Integration Tests

From the service directory:

```bash
mvn clean verify -Pintegration-tests
```

Maven Surefire executes unit tests.

Maven Failsafe executes integration tests using the `integration-tests` profile.

Connectivity and application context tests use the E2E broker. Message-processing integration tests use the dedicated integration test broker.

### 13.5. Integration Test Coverage

| Verification area | Tests |
|---|---:|
| NATS connectivity | 1 |
| Spring application context | 13 |
| Successful processing and acknowledgment | 1 |
| Invalid message termination | 4 |
| Transient failure and delayed NAK | 1 |
| Unacknowledged message redelivery | 1 |
| Maximum delivery attempts | 1 |
| Durable consumer restart | 2 |
| **Total** | **24** |

Message-processing integration tests use dedicated temporary durable consumers to isolate individual scenarios.

Temporary consumers are removed after test execution. Published test events may remain in the stream according to its retention policy.

### 13.6. Integration Test Baseline

| Metric | Result |
|---|---:|
| Integration tests | 24 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |

The complete service verification baseline consists of 249 unit tests and 24 integration tests.

### 13.7. Stop Test Environments

After integration testing:

```bash
docker stop situation-nats-e2e situation-nats-it
```

The development broker remains running.

Test containers and their persistent volumes can be retained for subsequent test execution.

## 14. Regression Verification

The automated Java module regression verification performed on December 6, 2026 produced the following results:

| Module | Unit tests | Integration tests | Total |
|---|---:|---:|---:|
| Shared Event Contracts | 14 | 0 | 14 |
| Mobile Unit Simulator | 47 | 1 | 48 |
| Telemetry Processing Service | 249 | 24 | 273 |
| **Total** | **310** | **25** | **335** |

All 335 planned automated tests passed.

The above results represent the original project-wide
regression baseline.

Following the Sprint 2 AI-assisted code review, six
additional Mobile Unit Simulator regression tests were
introduced.

The subsequent Java module regression successfully
verified all 341 automated tests.

The Telemetry Processing Service test inventory and
all code coverage measurements remained unchanged.

See the [Sprint 2 Code Review Verification](../../docs/verification/sprint-02-code-review-verification.md).

All mandatory Telemetry Processing Service coverage quality gates were satisfied.

The Qt Operator Client is not included in this regression baseline.

## 15. Verification Documentation

Detailed verification evidence is maintained in the project documentation.

| Document | Description |
|---|---|
| [Unit Test Verification](../../docs/verification/telemetry-processing-unit-test-verification.md) | Unit test results, coverage analysis and quality gates |
| [Integration Test Verification](../../docs/verification/telemetry-processing-integration-test-verification.md) | Integration testing, redelivery scenarios and regression results |
| [Broker Interruption Verification](../../docs/verification/telemetry-processing-broker-interruption-verification.md) | Broker interruption, automatic reconnection, health and readiness |

## 16. Known Limitations

The current implementation intentionally focuses on the messaging and telemetry processing foundation.

The following capabilities are not yet implemented or fully verified:

- Persistent telemetry storage.
- Persistent event deduplication.
- Transactional idempotency.
- Exactly-once processing.
- Automatic dead-letter queue processing.
- Processing of additional telemetry event types.
- Downstream state event publication.
- Production-scale throughput and latency verification.
- Clustered NATS high availability and failover.
- Production authentication and encrypted broker communication.
- Persistent processing statistics.
- Detection of stalled consumer processing.
- Automated CI/CD integration.

Controlled broker interruption and automatic reconnection have been verified. Broker interruption during in-flight message processing has not been verified.

## 17. Future Development

Planned development areas include:

- PostgreSQL and PostGIS integration.
- Persistent telemetry processing.
- Transactional event deduplication and idempotency.
- Additional telemetry event handlers.
- Situational state management.
- Downstream state event publication.
- Operational metrics and observability.
- Dead-letter event handling.
- Automated CI/CD verification.
- Standardized integration test configuration across Java modules.
- Improved integration test logging.
- Extended resilience and performance verification.

The Telemetry Processing Service provides the foundation for these capabilities while maintaining a separation between messaging, validation, processing, monitoring and runtime responsibilities.
