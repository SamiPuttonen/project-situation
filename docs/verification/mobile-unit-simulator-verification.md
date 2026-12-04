# Mobile Unit Simulator Verification Report

## 1. Overview

| Property | Value |
|---|---|
| Project | Project SITUATION |
| Component | Mobile Unit Simulator |
| Version | 0.1.0-SNAPSHOT |
| Sprint | Sprint 2 – Event Messaging Infrastructure |
| Verification date | 2026-12-04 |
| Status | Passed within verified scope |

The purpose of this verification is to establish that the Java-based Mobile Unit Simulator generates valid synthetic position telemetry and successfully publishes Protocol Buffers events to NATS JetStream.

## 2. Verification Environment

| Component | Version |
|---|---|
| Operating system | macOS 15.8.3 |
| Architecture | x86_64 |
| Java | 21 |
| Maven | 3.10.2 |
| NATS Server | 2.15.3 |
| NATS CLI | 0.5.2 |
| NATS Java Client | 2.21.1 |
| Protocol Buffers | 4.33.0 |
| JUnit Jupiter | 5.13.4 |

The simulator was executed natively on the development workstation. NATS JetStream was executed in Docker.

A dedicated NATS instance was used for the automated messaging integration test.

## 3. Build Verification

| Verification | Result |
|---|---|
| Java 21 compilation | Passed |
| Shared event contract dependency resolution | Passed |
| Production source compilation | Passed |
| Test source compilation | Passed |
| Clean Maven test build | Passed |

The final regression build compiled 10 production source files and six test source files.

## 4. Unit Test Results

| Test class | Tests | Passed |
|---|---:|---:|
| SimulatorConfigTest | 10 | 10 |
| MobileUnitTest | 8 | 8 |
| SimulationEngineTest | 13 | 13 |
| TelemetryEventFactoryTest | 9 | 9 |
| SimulatorRuntimeTest | 7 | 7 |
| Total | 47 | 47 |

### Verified Behavior

- Default and overridden configuration values.
- Invalid configuration rejection.
- Immutable mobile unit domain model.
- Coordinate, heading and speed validation.
- Deterministic initial simulation state.
- Deterministic movement.
- Geographic boundary enforcement.
- Preservation of unit identifiers and speeds.
- Immutable simulation snapshots.
- Event metadata generation.
- Protocol Buffers serialization and deserialization.
- Unique event identifiers.
- Finite and continuous runtime execution.
- Runtime stop requests.
- Publication failure propagation.
- Duplicate acknowledgement handling.

The extended simulation test executed 3,600 simulated one-second ticks with ten mobile units, validating 36,000 generated positions against the configured simulation boundary.

## 5. Manual Runtime Verification

### 5.1. Initial Publication Test

| Property | Result |
|---|---:|
| Mobile units | 3 |
| Simulation ticks | 5 |
| Stored events | 15 |
| Result | Passed |

### 5.2. Finite Execution

| Property | Result |
|---|---:|
| Mobile units | 10 |
| Update interval | 1,000 ms |
| Maximum ticks | 5 |
| Completed ticks | 5 |
| Acknowledged events | 50 |
| Duplicate acknowledgements | 0 |
| Result | Passed |

The simulator terminated normally after completing the configured number of simulation ticks.

### 5.3. Continuous Execution and Graceful Shutdown

| Property | Result |
|---|---:|
| Mobile units | 10 |
| Update interval | 1,000 ms |
| Completed ticks | 22 |
| Acknowledged events | 220 |
| Duplicate acknowledgements | 0 |
| Shutdown duration | 496 ms |
| Result | Passed |

Graceful shutdown was initiated using Ctrl+C.

Observed lifecycle transitions:

```text
17:40:37.376 Last completed simulation tick
17:40:37.860 Shutdown requested
17:40:38.351 Simulator runtime stopped
17:40:38.356 Mobile Unit Simulator stopped
```

No shutdown timeout or shutdown-related exception was observed.

This verification covers shutdown during normal connectivity. Shutdown during network interruption or an ongoing blocked publication has not been verified.

## 6. Development Stream Verification

The development stream was inspected after the three publication test runs.

| Property | Expected | Actual |
|---|---:|---:|
| Stored messages | 285 | 285 |
| First sequence | 3 | 3 |
| Last sequence | 287 | 287 |
| Unprocessed messages | 285 | 285 |
| Outstanding acknowledgements | 0 | 0 |
| Active consumers | 1 | 1 |

Observed stream storage usage was approximately 96 KiB.

All expected events were stored and available for subsequent consumer development at the time of inspection.

## 7. Automated JetStream Integration Verification

The integration test was executed against an isolated NATS JetStream instance.

| Test ID | Verification | Result |
|---|---|---|
| PUB-IT-001 | Successful publication and publish acknowledgement | Passed |
| PUB-IT-002 | Stored Protocol Buffers payload | Passed |
| PUB-IT-003 | Correct NATS subject | Passed |
| PUB-IT-004 | Content-Type header | Passed |
| PUB-IT-005 | Nats-Msg-Id header | Passed |
| PUB-IT-006 | Duplicate publication detection | Passed |
| PUB-IT-007 | Duplicate publication does not increase message count | Passed |

These seven verification checks were implemented within one JUnit integration test.

### Observed Stream State

| Property | Value |
|---|---:|
| Publication requests | 2 |
| Stored messages | 1 |
| First sequence | 1 |
| Last sequence | 1 |
| Stored message size | 344 B |
| Duplicate detection window | 2 minutes |

Publishing the same event twice resulted in one persisted message. The second publication returned a duplicate acknowledgement referencing the original stream sequence.

### Integration Test Execution

| Property | Result |
|---|---|
| Tests executed | 1 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Test execution time | 0.422 s |
| Maven build duration | 3.129 s |
| Build status | SUCCESS |

## 8. Final Regression Verification

The final regression test was executed with integration testing explicitly disabled.

```bash
RUN_NATS_INTEGRATION_TESTS=false \
mvn -f simulators/mobile-unit-simulator/pom.xml clean test
```

| Property | Result |
|---|---|
| Tests discovered | 48 |
| Tests passed | 47 |
| Failures | 0 |
| Errors | 0 |
| Intentionally skipped | 1 |
| Maven build duration | 3.873 s |
| Build status | SUCCESS |

The integration test was intentionally skipped.

This confirms that the normal unit test execution does not require the integration test to run.

## 9. Preliminary Storage Capacity Observation

The development stream contained 285 messages using approximately 96 KiB of storage.

This corresponds to an estimated average stored message size of approximately 345 bytes.

At the default generation rate of ten events per second:

| Property | Estimated value |
|---|---:|
| Events per second | 10 |
| Events per day | 864,000 |
| Storage per day | 284 MiB |
| Configured stream capacity | 256 MiB |
| Configured maximum age | 24 hours |
| Estimated effective retention | 21.6 hours |

The configured byte limit may therefore be reached before the maximum age limit.

These figures are preliminary estimates derived from rounded stream statistics, not measured sustained-load results.

Storage capacity and retention requirements should be reviewed before production-oriented deployment.

## 10. Verification Limitations

The following capabilities remain outside the verified scope:

- Automatic publication retries.
- Recovery from network interruptions.
- Durable producer-side buffering.
- Broker failure and failover.
- Shutdown during blocked publication.
- Sustained throughput and end-to-end latency.
- Consumer-side idempotency.
- Database transaction consistency.
- End-to-end exactly-once processing.
- Production authentication and transport encryption.

## 11. Conclusion

The Mobile Unit Simulator successfully generates synthetic position observations, serializes them using shared Protocol Buffers contracts and publishes them to NATS JetStream.

Finite execution, continuous execution, normal graceful shutdown, publication acknowledgements and broker-side duplicate detection have been verified.

All 47 unit tests and the dedicated JetStream integration test have passed.

The component is ready for integration with the initial Telemetry Processing Service within the current development scope.
