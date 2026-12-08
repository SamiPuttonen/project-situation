# Project SITUATION — Sprint 2 Final Regression Verification

## 1. Document Information

| Attribute | Value |
|---|---|
| Project | Project SITUATION |
| Sprint | Sprint 2 — Event Messaging Foundation |
| Document version | 1.0.0 |
| Verification date | 2026-12-08 |
| Activity | 230 — Final Regression and Acceptance Verification |
| Development branch | feature/event-messaging-foundation |
| Implementation commit | cecfe9b |
| Target release | v0.4.0 |
| Verification result | PASS |

## 2. Purpose

The purpose of this verification activity was to establish the final technical acceptance baseline for Sprint 2.

The verification confirms that the implemented event messaging components remain functional following the completion of implementation activities and the final architecture and documentation review.

The verification covers:

- Messaging infrastructure availability and configuration.
- Shared event contract compilation and serialization.
- Mobile Unit Simulator functionality.
- Telemetry Processing Service functionality.
- Automated unit and integration testing.
- Code coverage quality gates.
- Test environment isolation.
- Controlled test environment shutdown.

This verification does not constitute complete system-level MVP acceptance.

## 3. Verification Environment

### 3.1. Development Workstation

| Component | Configuration |
|---|---|
| Platform | Intel-based MacBook Pro |
| Operating system | macOS 15.8.3 |
| Architecture | x86_64 |
| Physical memory | 8 GB |
| Java | Eclipse Temurin 21.0.13.1 LTS |
| Maven | 3.10.2 |
| Docker Engine | 29.10.1 |
| Docker Compose | 5.8.1 |
| NATS CLI | 0.5.2 |
| NATS Server | 2.15.3 |
| Spring Boot | 4.1.3 |
| JaCoCo | 0.8.14 |

### 3.2. Messaging Environments

Three independent NATS JetStream containers were used.

| Environment | Container | NATS port | Monitoring port |
|---|---|---:|---:|
| DEV | situation-nats | 4222 | 8222 |
| E2E | situation-nats-e2e | 14222 | 18222 |
| IT | situation-nats-it | 24222 | 28222 |

All published host ports were bound to the local loopback interface.

### 3.3. Persistent Storage

| Environment | Docker volume |
|---|---|
| DEV | project-situation_nats-data |
| E2E | situation-nats-e2e-data |
| IT | situation-nats-it-data |

The environments use independent persistent storage.

## 4. Verification Sequence

| Activity | Description | Result |
|---|---|---|
| 230.1 | Initial infrastructure verification | PASS |
| 230.2 | Shared Event Contracts regression | PASS |
| 230.3 | Mobile Unit Simulator regression | PASS |
| 230.4 | Telemetry Processing Service regression | PASS |
| 230.5 | Final infrastructure state verification | PASS |
| 230.6 | Integration test environment cleanup | PASS |
| 230.7 | Final acceptance decision | PASS |

All seven verification activities were completed successfully.

## 5. Initial Infrastructure Verification

### 5.1. Infrastructure Startup

The existing containers were started without recreating their persistent storage.

```bash
docker start situation-nats situation-nats-e2e situation-nats-it

docker ps
```

All three containers started successfully.

### 5.2. Health Verification

```bash
for port in 8222 18222 28222
do
  printf '\nPort %s: ' "$port"
  curl -fsS --max-time 5 \
    "http://127.0.0.1:${port}/healthz?js-enabled-only=true"
  printf '\n'
done
```

All three monitoring endpoints returned:

```json
{"status":"ok"}
```

### 5.3. Initial Resource Utilization

| Environment | CPU utilization | Memory utilization |
|---|---:|---:|
| DEV | 0.85% | 27.35 MiB |
| E2E | 0.82% | 10.67 MiB |
| IT | 0.88% | 10.66 MiB |
| **Total** | **2.55%** | **48.68 MiB** |

The Docker environment reported a memory limit of approximately 3.82 GiB.

These measurements represent an idle infrastructure snapshot. They do not constitute sustained workload or resource efficiency acceptance testing.

### 5.4. Initial Stream State

| Metric | DEV | E2E | IT |
|---|---:|---:|---:|
| Stored messages | 0 | 0 | 0 |
| Stored bytes | 0 | 0 | 0 |
| First sequence | 288 | 152 | 57 |
| Last sequence | 287 | 151 | 56 |
| Active consumers | 1 | 1 | 1 |

The absence of retained messages was consistent with the configured 24-hour retention limit and the elapsed time since the previous regression.

Stream sequence history and original stream creation timestamps were preserved.

### 5.5. Initial Durable Consumer State

| Metric | DEV | E2E | IT |
|---|---:|---:|---:|
| Consumer delivery sequence | 3 | 150 | 0 |
| Delivered stream sequence | 2 | 150 | 0 |
| Consumer acknowledgement floor | 3 | 150 | 0 |
| Stream acknowledgement floor | 2 | 150 | 0 |
| Outstanding acknowledgements | 0 | 0 | 0 |
| Redelivered messages | 0 | 0 | 0 |
| Unprocessed messages | 0 | 0 | 0 |
| Waiting pulls | 0 | 0 | 0 |

All original durable consumers were present.

## 6. Messaging Configuration Baseline

### 6.1. TELEMETRY Stream

| Configuration | Value |
|---|---|
| Stream name | TELEMETRY |
| Subject filter | situation.telemetry.> |
| Storage | File |
| Replicas | 1 |
| Retention policy | Limits |
| Discard policy | Old |
| Maximum storage | 256 MiB |
| Maximum event age | 24 hours |
| Duplicate detection window | 2 minutes |
| Publication acknowledgements | Enabled |

### 6.2. TELEMETRY_PROCESSOR Consumer

| Configuration | Value |
|---|---|
| Consumer name | TELEMETRY_PROCESSOR |
| Consumption mode | Pull |
| Filter subject | situation.telemetry.> |
| Delivery policy | All |
| Acknowledgement policy | Explicit |
| Acknowledgement timeout | 30 seconds |
| Replay policy | Instant |
| Maximum delivery attempts | 5 |
| Maximum pending acknowledgements | 1,000 |
| Maximum waiting pulls | 512 |

The expected stream and consumer configurations were observed in all three environments before and after the regression.

## 7. Shared Event Contracts Regression

### 7.1. Execution Command

Executed from the repository root:

```bash
mvn -f schemas/pom.xml clean install
```

### 7.2. Build Results

| Metric | Result |
|---|---|
| Protobuf schema files compiled | 6 |
| Generated Java source files | 20 |
| Java compilation target | 21 |
| Unit tests executed | 14 |
| Tests passed | 14 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| JAR packaging | Successful |
| Local Maven installation | Successful |
| Build duration | 5.495 seconds |
| Completion time | 2026-12-08 18:15:50 EET |
| Build result | BUILD SUCCESS |

The shared event contract artifact was installed into the local Maven repository:

```text
com.situation:situation-event-contracts:0.1.0-SNAPSHOT
```

### 7.3. Verification Result

PASS.

The shared event contracts were successfully regenerated, compiled, tested, packaged and installed.

## 8. Mobile Unit Simulator Regression

### 8.1. Unit Test Execution

```bash
mvn -f simulators/mobile-unit-simulator/pom.xml clean verify
```

| Metric | Result |
|---|---|
| Production Java source files compiled | 10 |
| Test Java source files compiled | 6 |
| Unit tests passed | 47 |
| Failures | 0 |
| Errors | 0 |
| Integration tests intentionally skipped | 1 |
| JAR packaging | Successful |
| Build duration | 4.041 seconds |
| Completion time | 2026-12-08 18:18:23 EET |
| Build result | BUILD SUCCESS |

### 8.2. Unit Test Distribution

| Test area | Tests passed |
|---|---:|
| Simulator configuration | 10 |
| Simulator runtime | 7 |
| Simulation engine | 13 |
| Event factory | 9 |
| Domain model | 8 |
| **Total** | **47** |

### 8.3. Integration Test Execution

The simulator integration test was activated separately using its environment variable.

```bash
RUN_NATS_INTEGRATION_TESTS=true \
  mvn -f simulators/mobile-unit-simulator/pom.xml \
  -Dtest=JetStreamTelemetryPublisherIntegrationTest test
```

The integration test used the isolated E2E broker on port 14222.

| Metric | Result |
|---|---|
| Integration tests executed | 1 |
| Tests passed | 1 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Test execution duration | 0.473 seconds |
| Build duration | 2.173 seconds |
| Completion time | 2026-12-08 18:19:03 EET |
| Build result | BUILD SUCCESS |

### 8.4. Verification Result

PASS.

All 48 distinct simulator tests passed across the two executions.

The integration test intentionally skipped during the default build was successfully executed separately.

## 9. Telemetry Processing Service Regression

### 9.1. Execution Command

```bash
mvn -f services/telemetry-processing-service/pom.xml \
  clean verify -Pintegration-tests
```

### 9.2. Build Results

| Metric | Result |
|---|---|
| Unit tests executed | 249 |
| Unit tests passed | 249 |
| Integration tests executed | 24 |
| Integration tests passed | 24 |
| Total tests passed | 273 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| JAR packaging | Successful |
| Spring Boot executable JAR packaging | Successful |
| JaCoCo report generation | Successful |
| JaCoCo quality gate verification | Successful |
| Maven Failsafe verification | Successful |
| Build duration | 2 minutes 9 seconds |
| Completion time | 2026-12-08 18:22:59 EET |
| Build result | BUILD SUCCESS |

### 9.3. Integration Test Coverage

The existing integration test suite covers:

- NATS connectivity.
- Spring Boot application context.
- Successful event processing and acknowledgement.
- Invalid event termination.
- Transient processing failure and delayed redelivery.
- Unacknowledged message redelivery.
- Maximum delivery attempts.
- Durable consumer restart and state preservation.

Detailed integration test scenarios are documented in the [Telemetry Processing Integration Test Verification](telemetry-processing-integration-test-verification.md).

### 9.4. Delayed Redelivery Observation

The transient processing failure integration test reported:

```text
Delayed NAK verified: streamSequence=68,
redeliveryDelay=5006 ms, processingAttempts=2
```

| Metric | Result |
|---|---|
| Stream sequence | 68 |
| Configured negative acknowledgement delay | 5 seconds |
| Observed redelivery delay | 5,006 milliseconds |
| Processing attempts | 2 |
| Test result | PASS |

The observed redelivery delay matched the measurement recorded during the previous regression on 2026-12-06.

### 9.5. Verification Result

PASS.

All 273 automated service tests passed, and all enforced coverage quality gates were satisfied.

## 10. Code Coverage Verification

### 10.1. Coverage Report Extraction

The aggregate coverage counters were extracted from:

```text
services/telemetry-processing-service/target/site/jacoco/jacoco.xml
```

The following command was executed from the repository root:

```bash
python3 - <<'PY'
import xml.etree.ElementTree as ET

path = (
    "services/telemetry-processing-service/"
    "target/site/jacoco/jacoco.xml"
)

root = ET.parse(path).getroot()

for counter in root.findall("counter"):
    name = counter.attrib["type"]
    missed = int(counter.attrib["missed"])
    covered = int(counter.attrib["covered"])
    total = missed + covered
    percentage = 100 * covered / total if total else 0

    print(f"{name:15} {covered:5}/{total:<5} {percentage:6.2f}%")
PY
```

### 10.2. Final Coverage Results

| Metric | Covered | Missed | Total | Coverage |
|---|---:|---:|---:|---:|
| Instruction | 1286 | 88 | 1374 | 93.60% |
| Branch | 125 | 3 | 128 | 97.66% |
| Line | 399 | 34 | 433 | 92.15% |
| Complexity | 126 | 12 | 138 | 91.30% |
| Method | 64 | 9 | 73 | 87.67% |
| Class | 18 | 2 | 20 | 90.00% |

### 10.3. Quality Gate Results

| Metric | Required minimum | Actual | Margin | Result |
|---|---:|---:|---:|---|
| Instruction | 90.00% | 93.60% | +3.60 pp | PASS |
| Branch | 95.00% | 97.66% | +2.66 pp | PASS |
| Line | 90.00% | 92.15% | +2.15 pp | PASS |

All three enforced quality gates passed.

### 10.4. Coverage Regression Comparison

| Metric | 2026-12-06 | 2026-12-08 | Change |
|---|---:|---:|---:|
| Instruction | 93.60% | 93.60% | 0.00 pp |
| Branch | 97.66% | 97.66% | 0.00 pp |
| Line | 92.15% | 92.15% | 0.00 pp |
| Complexity | 91.30% | 91.30% | 0.00 pp |
| Method | 87.67% | 87.67% | 0.00 pp |
| Class | 90.00% | 90.00% | 0.00 pp |

No coverage regression was observed.

The coverage results represent Telemetry Processing Service unit test execution. Integration test execution is verified separately and is not included in these coverage measurements.

## 11. Consolidated Automated Regression Results

| Component | Unit tests | Integration tests | Total passed |
|---|---:|---:|---:|
| Shared Event Contracts | 14 | 0 | 14 |
| Mobile Unit Simulator | 47 | 1 | 48 |
| Telemetry Processing Service | 249 | 24 | 273 |
| **Total** | **310** | **25** | **335** |

| Metric | Result |
|---|---|
| Successful Maven builds | 4/4 |
| Distinct tests passed | 335/335 |
| Test success rate | 100% |
| Test failures | 0 |
| Test errors | 0 |
| Tests remaining unexecuted | 0 |
| Coverage quality gates passed | 3/3 |

### 11.1. Build Execution Summary

| Build | Duration | Result |
|---|---|---|
| Shared Event Contracts | 5.495 s | SUCCESS |
| Mobile Unit Simulator | 4.041 s | SUCCESS |
| Simulator integration test | 2.173 s | SUCCESS |
| Telemetry Processing Service | 129 s | SUCCESS |

The combined reported Maven execution time was approximately 2 minutes and 21 seconds.

This excludes infrastructure startup, manual verification, command preparation and documentation activities.

## 12. Final Infrastructure State Verification

### 12.1. Verification Commands

```bash
docker ps

for port in 8222 18222 28222
do
  printf '\nPort %s: ' "$port"
  curl -fsS --max-time 5 \
    "http://127.0.0.1:${port}/healthz?js-enabled-only=true"
  printf '\n'
done

for port in 4222 14222 24222
do
  printf '\n========== NATS port %s ==========\n\n' "$port"

  nats --server "nats://127.0.0.1:${port}" \
    stream info TELEMETRY

  nats --server "nats://127.0.0.1:${port}" \
    consumer info TELEMETRY TELEMETRY_PROCESSOR
done
```

### 12.2. Environment Health

All three containers remained operational.

All three JetStream health checks returned:

```json
{"status":"ok"}
```

### 12.3. Final Stream State

| Metric | DEV | E2E | IT |
|---|---:|---:|---:|
| Initial stored messages | 0 | 0 | 0 |
| Final stored messages | 0 | 1 | 12 |
| New stored messages | 0 | 1 | 12 |
| Final stored bytes | 0 B | 345 B | 3.4 KiB |
| Initial last sequence | 287 | 151 | 56 |
| Final first sequence | 288 | 152 | 57 |
| Final last sequence | 287 | 152 | 68 |
| Active consumers | 1 | 1 | 1 |

A total of 13 new stored events were observed in the isolated test environments.

No new stored events were observed in the development environment.

### 12.4. Event Storage Timeline

| Environment | First new event | Last new event |
|---|---|---|
| DEV | None | None |
| E2E | 2026-12-08 18:19:03 | 2026-12-08 18:19:03 |
| IT | 2026-12-08 18:21:03 | 2026-12-08 18:22:51 |

The observed storage timestamps and sequence progression were consistent with the corresponding integration test executions.

### 12.5. Stream Identity Preservation

| Environment | Original stream creation timestamp | Preserved |
|---|---|---|
| DEV | 2026-12-04 11:06:23 | Yes |
| E2E | 2026-12-05 17:33:48 | Yes |
| IT | 2026-12-05 20:02:21 | Yes |

### 12.6. Durable Consumer Identity Preservation

| Environment | Original consumer creation timestamp | Preserved |
|---|---|---|
| DEV | 2026-12-04 11:08:47 | Yes |
| E2E | 2026-12-05 17:33:48 | Yes |
| IT | 2026-12-05 20:02:21 | Yes |

### 12.7. Final Durable Consumer State

| Metric | DEV | E2E | IT |
|---|---:|---:|---:|
| Consumer delivery sequence | 3 | 150 | 0 |
| Delivered stream sequence | 2 | 150 | 0 |
| Consumer acknowledgement floor | 3 | 150 | 0 |
| Stream acknowledgement floor | 2 | 150 | 0 |
| Outstanding acknowledgements | 0 | 0 | 0 |
| Redelivered messages | 0 | 0 | 0 |
| Unprocessed messages | 0 | 1 | 12 |
| Waiting pulls | 0 | 0 | 0 |
| Temporary consumers remaining | 0 | 0 | 0 |

The original durable consumer delivery and acknowledgement positions remained unchanged.

The unprocessed events in the E2E and IT environments were expected. The original durable consumers were not used to process the newly published integration test events.

Temporary consumers created by the service integration tests were removed during test cleanup.

## 13. Infrastructure Acceptance Criteria

| ID | Acceptance criterion | Result |
|---|---|---|
| FINAL-POST-001 | All three containers operational | PASS |
| FINAL-POST-002 | All JetStream health checks successful | PASS |
| FINAL-POST-003 | Development stream unchanged | PASS |
| FINAL-POST-004 | Expected E2E event count | PASS |
| FINAL-POST-005 | Expected IT event count | PASS |
| FINAL-POST-006 | Stream configurations preserved | PASS |
| FINAL-POST-007 | Original durable consumers preserved | PASS |
| FINAL-POST-008 | Original acknowledgement floors unchanged | PASS |
| FINAL-POST-009 | No remaining temporary consumers | PASS |
| FINAL-POST-010 | No outstanding acknowledgements | PASS |
| FINAL-POST-011 | No remaining waiting pulls | PASS |
| FINAL-POST-012 | Expected environment isolation | PASS |

All 12 post-regression infrastructure acceptance criteria passed.

Environment isolation was evaluated using the observed before-and-after infrastructure state. This verification does not represent an exhaustive event-level audit.

## 14. Test Environment Cleanup

### 14.1. Controlled Container Shutdown

```bash
docker stop situation-nats-e2e situation-nats-it

docker ps -a --filter name=situation-nats
```

| Container | Final state |
|---|---|
| situation-nats | Running |
| situation-nats-e2e | Exited (0) |
| situation-nats-it | Exited (0) |

Both isolated test containers stopped successfully.

### 14.2. Development Environment Health

```bash
curl -fsS --max-time 5 \
  'http://127.0.0.1:8222/healthz?js-enabled-only=true'
```

Result:

```json
{"status":"ok"}
```

The development messaging environment remained operational.

### 14.3. Persistent Volume Verification

```bash
docker volume inspect --format '{{.Name}}' \
  project-situation_nats-data \
  situation-nats-e2e-data \
  situation-nats-it-data
```

Observed result:

```text
project-situation_nats-data
situation-nats-e2e-data
situation-nats-it-data
```

All three persistent volumes were preserved.

No stream purge, container removal or volume removal commands were executed during cleanup.

Normal event retention policies remain applicable.

### 14.4. Cleanup Acceptance Criteria

| ID | Acceptance criterion | Result |
|---|---|---|
| FINAL-CLN-001 | E2E container stopped with exit code 0 | PASS |
| FINAL-CLN-002 | IT container stopped with exit code 0 | PASS |
| FINAL-CLN-003 | Development container remains running | PASS |
| FINAL-CLN-004 | Development JetStream health remains UP | PASS |
| FINAL-CLN-005 | All three persistent volumes preserved | PASS |
| FINAL-CLN-006 | No purge performed during cleanup | PASS |

All six cleanup acceptance criteria passed.

## 15. Previous Resilience Verification Evidence

The controlled active-consumer broker interruption verification was completed on 2026-12-06.

The verification demonstrated successful processing of 50 events before broker interruption and 50 events after broker recovery.

The application process remained running throughout the interruption.

Observed health transitions included:

| Health endpoint | Before interruption | During interruption | After recovery |
|---|---|---|---|
| Overall health | UP | DOWN | UP |
| Liveness | UP | UP | UP |
| Readiness | UP | DOWN | UP |
| NATS health | UP | DOWN | UP |
| Telemetry worker health | UP | UP | UP |

Automatic reconnection, subscription recovery and durable consumer state preservation were verified.

The previous resilience verification evidence remains applicable to the Sprint 2 implementation baseline.

The controlled broker interruption scenario was not repeated as part of the final automated regression on 2026-12-08.

See the [Telemetry Processing Broker Interruption Verification](telemetry-processing-broker-interruption-verification.md).

## 16. Verification Limitations

The final regression verifies the implemented Java messaging components and their supporting infrastructure.

It does not establish:

- Complete integrated system functionality.
- Qt operator client regression acceptance.
- Persistent operational state.
- Transactional idempotency.
- Exactly-once application-level processing.
- Recovery between database commit and message acknowledgement.
- Recovery during in-flight transactional processing.
- Complete sensor telemetry processing.
- Sustained throughput acceptance.
- Backend or end-to-end latency acceptance.
- Production security.
- High availability or disaster recovery.
- Complete target platform portability.

The observed idle resource utilization does not demonstrate compliance with the defined reference workload requirements.

Broker-side duplicate detection is bounded by the configured duplicate detection window.

The current processing service acknowledges successfully processed events without implementing persistent operational state.

Remaining verification activities are maintained in the [Development Backlog](../planning/development-backlog.md).

## 17. Final Acceptance Summary

| Verification area | Result |
|---|---|
| Initial infrastructure verification | PASS |
| Shared Event Contracts regression | PASS |
| Mobile Unit Simulator regression | PASS |
| Telemetry Processing Service regression | PASS |
| Automated unit tests | 310/310 PASS |
| Automated integration tests | 25/25 PASS |
| Maven builds | 4/4 PASS |
| Coverage quality gates | 3/3 PASS |
| Coverage regression comparison | No regression observed |
| Post-regression infrastructure checks | 12/12 PASS |
| Test environment cleanup | 6/6 PASS |
| Release-blocking technical defects identified | None |

## 18. Final Verification Decision

**Result: PASS**

**Date: 2026-12-08**

The final regression confirms that the implemented Event Messaging Foundation satisfies the documented Sprint 2 technical acceptance scope.

All 335 distinct automated tests passed.

All enforced code coverage quality gates were satisfied.

The isolated test environments behaved as expected, and the observed development environment state remained unchanged.

No release-blocking technical defects were identified.

The implementation is technically accepted for progression to final documentation validation, pull request review, merge and release tagging.

This decision does not constitute complete system acceptance or production readiness certification.

## 19. Related Documentation

### Planning and Requirements

- [Sprint 2 Completion Report](../planning/sprint-02-completion-report.md)
- [Development Backlog](../planning/development-backlog.md)
- [Requirements Traceability Matrix](../requirements/requirements-traceability-matrix.md)

### Architecture

- [Software Architecture](../architecture/README.md)
- [Messaging Architecture](../architecture/messaging-architecture.md)
- [Architecture Decision Records](../adr/README.md)

### Previous Verification Evidence

- [Messaging Infrastructure Verification](messaging-infrastructure-verification.md)
- [Event Contracts Verification](event-contracts-verification.md)
- [Mobile Unit Simulator Verification](mobile-unit-simulator-verification.md)
- [Telemetry Processing Unit Test Verification](telemetry-processing-unit-test-verification.md)
- [Telemetry Processing Integration Test Verification](telemetry-processing-integration-test-verification.md)
- [Telemetry Processing Broker Interruption Verification](telemetry-processing-broker-interruption-verification.md)

## 20. Revision History

| Version | Date | Description |
|---|---|---|
| 1.0.0 | 2026-12-08 | Initial final regression verification report and Sprint 2 technical acceptance baseline. |
