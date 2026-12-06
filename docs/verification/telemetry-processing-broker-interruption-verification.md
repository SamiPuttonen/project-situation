# Telemetry Processing Service — Active Consumer Broker Interruption Verification

## 1. Document Information

| Attribute | Value |
|---|---|
| Project | Project SITUATION |
| Component | Telemetry Processing Service |
| Sprint | Sprint 2 — Event Messaging Foundation |
| Verification activity | 222.11 — Active Consumer Broker Interruption |
| Verification date | 2026-12-06 |
| Branch | feature/event-messaging-foundation |
| Verification type | Manual end-to-end resilience verification |
| Result | PASS — within the documented test scope |
| Document version | 1.0 |

## 2. Purpose

The purpose of this verification was to evaluate the resilience of the Telemetry Processing Service during a temporary interruption of its NATS JetStream dependency while the telemetry consumer worker was active.

The verification focused on:

- Application process survival during broker unavailability.
- Consumer worker lifecycle independence.
- Dependency-aware health and readiness reporting.
- Persistent stream and durable consumer state.
- Automatic NATS connection recovery.
- Automatic subscription recovery.
- Telemetry processing continuity after broker recovery.
- Graceful application shutdown.
- Isolation between development, integration, and end-to-end test environments.

The verification was performed without modifying the application implementation.

## 3. Architectural References

The verification supports the architectural decisions and design principles established in:

- ADR-0002 — NATS JetStream for asynchronous event messaging.
- ADR-0003 — Protocol Buffers for event serialization.
- ADR-0007 — At-least-once delivery and idempotent processing.
- ADR-0008 — Docker Compose for local infrastructure.
- Messaging architecture documentation.
- Telemetry Processing Service runtime and lifecycle design.

The verification does not establish exactly-once processing semantics or persistent application-level idempotency.

## 4. Test Environment

### 4.1. Technology Stack

| Technology | Version |
|---|---|
| Operating system | macOS 15.8.3 |
| Hardware architecture | Intel x86_64 |
| Java | Eclipse Temurin 21 |
| Spring Boot | 4.1.3 |
| Maven | 3.10.2 |
| NATS Server | 2.15.3 |
| NATS Java Client | 2.21.1 |
| NATS CLI | 0.5.2 |
| Protocol Buffers | 4.33.0 |
| Docker | 29.10.1 |

### 4.2. Environment Isolation

Three independent NATS environments were available during verification.

| Environment | Container | Client port | Monitoring port |
|---|---|---:|---:|
| Development | situation-nats | 4222 | 8222 |
| End-to-end | situation-nats-e2e | 14222 | 18222 |
| Integration | situation-nats-it | 24222 | 28222 |

Only the end-to-end broker was intentionally interrupted.

The development and integration brokers remained operational throughout the verification, as observed during the environment checks.

### 4.3. Persistent Storage

The end-to-end broker used the following Docker volume:

`situation-nats-e2e-data`

The volume was mounted at:

`/data`

JetStream storage was configured under:

`/data/jetstream`

The same container and persistent volume were reused during broker recovery.

No stream purge, consumer deletion, or infrastructure bootstrap operation was required during recovery.

### 4.4. Application Configuration

| Property | Value |
|---|---|
| NATS_URL | nats://127.0.0.1:14222 |
| SERVER_PORT | 18081 |
| RUNTIME_AUTO_STARTUP | true |
| TELEMETRY_LOG_LEVEL | DEBUG |
| NATS_RECONNECT_WAIT | 2 seconds |
| NATS_MAX_RECONNECTS | -1 |
| CONSUMER_BATCH_SIZE | 10 |
| CONSUMER_FETCH_TIMEOUT | 1 second |
| RUNTIME_FAILURE_BACKOFF | 2 seconds |
| RUNTIME_SHUTDOWN_TIMEOUT | 15 seconds |

The application was started using the Spring Boot Maven plugin.

The telemetry consumer worker was automatically started as part of the application lifecycle.

### 4.5. Application Process Identity

| Attribute | Value |
|---|---|
| Process | Java |
| PID | 72809 |
| Listening address | 127.0.0.1 |
| HTTP port | 18081 |

The same application process was observed before the interruption, during broker unavailability, and after broker recovery.

## 5. JetStream Configuration

### 5.1. Telemetry Stream

| Attribute | Value |
|---|---|
| Stream | TELEMETRY |
| Subject filter | situation.telemetry.> |
| Storage | File |
| Retention policy | Limits |
| Discard policy | Old |
| Replicas | 1 |
| Maximum age | 24 hours |
| Maximum bytes | 256 MiB |
| Duplicate detection window | 2 minutes |
| Creation timestamp | 2026-12-05 17:33:48 |

### 5.2. Durable Consumer

| Attribute | Value |
|---|---|
| Consumer | TELEMETRY_PROCESSOR |
| Consumer mode | Pull |
| Filter subject | situation.telemetry.> |
| Deliver policy | All |
| Acknowledgment policy | Explicit |
| Acknowledgment wait | 30 seconds |
| Maximum deliveries | 5 |
| Maximum acknowledgment pending | 1000 |
| Maximum waiting pulls | 512 |
| Replay policy | Instant |
| Creation timestamp | 2026-12-05 17:33:48 |

## 6. Verification Procedure

The verification was performed in the following sequence:

1. Verify the isolated end-to-end environment.
2. Start the Telemetry Processing Service with automatic consumer startup enabled.
3. Record the application process identity.
4. Verify initial application health.
5. Publish 50 telemetry events.
6. Verify successful consumption and acknowledgment.
7. Stop the end-to-end NATS broker while the consumer worker is active.
8. Verify application and worker survival.
9. Verify health indicators during broker unavailability.
10. Restart the original NATS container.
11. Verify persistent stream and consumer state.
12. Verify automatic connection and subscription recovery.
13. Publish an additional 50 telemetry events.
14. Verify successful post-recovery processing.
15. Verify final application health and environment isolation.
16. Gracefully terminate the application.
17. Verify final processing statistics and resource cleanup.

## 7. Baseline Telemetry Processing

### 7.1. Simulator Configuration

| Attribute | Value |
|---|---|
| Mobile units | 10 |
| Update interval | 1000 ms |
| Maximum ticks | 5 |
| Expected events | 50 |
| Event subject | situation.telemetry.mobileunit.position.v1 |

### 7.2. Initial Publication Results

| Attribute | Expected | Actual |
|---|---:|---:|
| Completed ticks | 5 | 5 |
| Acknowledged publications | 50 | 50 |
| Publisher-reported duplicates | 0 | 0 |
| Maven execution | SUCCESS | SUCCESS |

The initial simulation was completed successfully at approximately 18:47:20 local time.

### 7.3. Baseline Broker State

| Attribute | Actual |
|---|---:|
| Stored messages | 50 |
| Stored data | 17 KiB |
| First stream sequence | 51 |
| Last stream sequence | 100 |
| Last delivered consumer sequence | 100 |
| Acknowledgment floor | 100 |
| Outstanding acknowledgments | 0 |
| Unprocessed messages | 0 |
| Redelivered messages | 0 |
| Active consumers | 1 |
| Waiting pulls | 1 |

All initial telemetry events were acknowledged before the broker interruption.

The active waiting pull indicated that the consumer was awaiting additional telemetry events.

## 8. Broker Interruption

### 8.1. Interruption Procedure

The end-to-end broker was stopped using:

`docker stop situation-nats-e2e`

The timestamp recorded immediately before the stop command was:

`2026-12-06 18:48:47 +0200`

The container subsequently reported:

`Exited (0)`

The development and integration brokers remained running.

### 8.2. Application Survival

The Telemetry Processing Service remained operational during broker unavailability.

The application process identity remained unchanged:

`PID 72809`

The HTTP server continued listening on:

`127.0.0.1:18081`

No application restart was performed.

### 8.3. Health Indicator Verification

| Health indicator | Before interruption | During interruption | After recovery |
|---|---|---|---|
| Overall health | UP | DOWN | UP |
| Liveness | UP | UP | UP |
| Readiness | UP | DOWN | UP |
| NATS | UP | DOWN | UP |
| Telemetry worker | UP | UP | UP |

HTTP response codes during broker unavailability:

| Endpoint | Expected | Actual |
|---|---:|---:|
| /actuator/health | 503 | 503 |
| /actuator/health/liveness | 200 | 200 |
| /actuator/health/readiness | 503 | 503 |
| /actuator/health/nats | 503 | 503 |
| /actuator/health/telemetryWorker | 200 | 200 |

All five endpoints returned the expected status during the interruption.

The internal Spring Boot readiness state remained UP, while the aggregated readiness health group correctly reported DOWN because of the unavailable NATS dependency.

The worker health indicator remained UP at the observed checkpoints. This indicates worker lifecycle availability, not successful telemetry processing while the broker was unavailable.

## 9. Broker Recovery

### 9.1. Restart Procedure

The original broker container was restarted using:

`docker start situation-nats-e2e`

The timestamp recorded immediately before the start command was:

`2026-12-06 18:51:30 +0200`

The interval between the recorded stop and start command timestamps was 163 seconds.

The exact duration of broker unavailability was not independently measured.

The JetStream monitoring endpoint subsequently returned:

`{"status":"ok"}`

### 9.2. Persistent State Verification

| Attribute | Before interruption | After restart |
|---|---:|---:|
| Stored messages | 50 | 50 |
| Stored data | 17 KiB | 17 KiB |
| First stream sequence | 51 | 51 |
| Last stream sequence | 100 | 100 |
| Last delivered consumer sequence | 100 | 100 |
| Acknowledgment floor | 100 | 100 |
| Outstanding acknowledgments | 0 | 0 |
| Unprocessed messages | 0 | 0 |
| Redelivered messages | 0 | 0 |
| Active consumers | 1 | 1 |

The original stream and durable consumer creation timestamps remained unchanged.

The observed JetStream state was successfully preserved across the controlled broker restart.

### 9.3. Automatic Connection Recovery

The following recovery events were observed in the application logs.

| Local timestamp | Event |
|---|---|
| 18:51:34.876 | Connection disconnected |
| 18:51:36.950 | Connection refused |
| 18:51:36.951 | Connection disconnected |
| 18:51:39.013 | Connection reconnected |
| 18:51:39.019 | Subscriptions re-established |
| 18:54:34.553 | New telemetry event processed |

The connection-refused exception was an expected transient error during the recovery process.

The NATS Java Client automatically restored the connection and subscriptions without requiring an application restart.

### 9.4. Observed Recovery Timing

| Measurement | Observed value |
|---|---:|
| Stop/start command timestamp interval | 163 seconds |
| Start command timestamp to reconnect notification | Approximately 9 seconds |
| Last failed connection attempt to reconnect notification | 2063 ms |
| Reconnect to subscription recovery notification | 6 ms |

These measurements describe observed command and application log timestamps.

They do not represent a formal recovery time objective, service-level agreement, or statistically validated recovery performance measurement.

The available disconnection log entries were recorded after the broker start command timestamp and do not establish the original connection loss timestamp.

## 10. Post-Recovery Telemetry Processing

### 10.1. Additional Event Publication

The Mobile Unit Simulator was executed again using the same configuration.

| Attribute | Expected | Actual |
|---|---:|---:|
| Completed ticks | 5 | 5 |
| Acknowledged publications | 50 | 50 |
| Publisher-reported duplicates | 0 | 0 |
| Maven execution | SUCCESS | SUCCESS |

The second simulation completed successfully at approximately 18:54:38 local time.

### 10.2. Final Broker State

| Attribute | Expected | Actual |
|---|---:|---:|
| Stored messages | 100 | 100 |
| Stored data | Approximately 34 KiB | 34 KiB |
| First stream sequence | 51 | 51 |
| Last stream sequence | 150 | 150 |
| Last delivered consumer sequence | 150 | 150 |
| Acknowledgment floor | 150 | 150 |
| Outstanding acknowledgments | 0 | 0 |
| Unprocessed messages | 0 | 0 |
| Redelivered messages | 0 | 0 |
| Active consumers | 1 | 1 |

The consumer resumed processing new telemetry events after broker recovery.

The application process remained unchanged:

`PID 72809`

A post-recovery application log entry confirmed that a new mobile unit position event was processed by the existing application.

## 11. Final Application Health

Before application shutdown, the overall health endpoint returned UP.

All reported application health components were UP, including:

- NATS.
- Telemetry worker.
- Liveness state.
- Readiness state.

The original application process continued listening on port 18081.

No application restart was required during the verification.

## 12. Environment Isolation Verification

All three NATS containers were running after broker recovery.

The following consumer states were observed before application shutdown.

| Attribute | Development | End-to-end | Integration |
|---|---:|---:|---:|
| Last delivered consumer sequence | 3 | 150 | 0 |
| Acknowledgment floor | 3 | 150 | 0 |
| Outstanding acknowledgments | 0 | 0 | 0 |
| Unprocessed messages | 0 | 0 | 44 |
| Redelivered messages | 0 | 0 | 0 |
| Waiting pulls | 0 | 1 | 0 |

No unintended consumer delivery or acknowledgment activity attributable to this verification was observed in the development or integration environments.

The 44 pending integration environment messages remained unprocessed.

## 13. Graceful Application Shutdown

### 13.1. Shutdown Procedure

The application was terminated using Ctrl+C after all telemetry events had been acknowledged.

### 13.2. Final Processing Statistics

The consumer worker reported the following final statistics:

| Statistic | Actual |
|---|---:|
| fetchedBatches | 12 |
| receivedMessages | 100 |
| acknowledgedMessages | 100 |
| retryRequestedMessages | 0 |
| terminatedMessages | 0 |
| fetchFailures | 0 |
| handlingFailures | 0 |

All 100 received messages were acknowledged by the application.

No retry requests, terminal settlements, worker fetch failures, or message handling failures were recorded.

The absence of worker fetch failures does not imply the absence of connection-level errors. Transient connection errors were observed in the NATS Java Client logs during recovery.

### 13.3. Shutdown Sequence

| Local timestamp | Event |
|---|---|
| 19:00:25.645 | Consumer runtime shutdown initiated |
| 19:00:26.212 | Consumer worker stopped and statistics recorded |
| 19:00:26.241 | Consumer runtime stopped |
| 19:00:26.243 | Tomcat graceful shutdown commenced |
| 19:00:26.247 | Tomcat graceful shutdown completed |
| 19:00:26.255 | NATS connection closed |

Observed shutdown timing:

| Measurement | Duration |
|---|---:|
| Consumer runtime shutdown | 596 ms |
| Runtime shutdown initiation to NATS connection closure | 610 ms |

The worker terminated before the NATS connection was closed.

The application completed its shutdown successfully.

Maven reported:

`BUILD SUCCESS`

### 13.4. Resource Cleanup Verification

The following checks confirmed application termination:

- No listening process remained on TCP port 18081.
- Process PID 72809 was no longer present.
- The NATS connection closure was recorded in the application logs.
- The durable consumer remained available.

### 13.5. Final Durable Consumer State

| Attribute | Expected | Actual |
|---|---:|---:|
| Last delivered consumer sequence | 150 | 150 |
| Last delivered stream sequence | 150 | 150 |
| Acknowledgment floor | 150 | 150 |
| Outstanding acknowledgments | 0 | 0 |
| Unprocessed messages | 0 | 0 |
| Redelivered messages | 0 | 0 |
| Waiting pulls | 0 | 0 |

The durable consumer state remained intact after application termination.

## 14. Acceptance Criteria Verification

| ID | Acceptance criterion | Result |
|---|---|---|
| RES010 | Isolated end-to-end environment available | PASS |
| RES011 | Application starts successfully | PASS |
| RES012 | Consumer worker starts successfully | PASS |
| RES013 | Initial 50 telemetry events published | PASS |
| RES014 | Initial events processed and acknowledged | PASS |
| RES015 | Broker stopped while consumer worker is active | PASS |
| RES016 | Broker interruption detected | PASS |
| RES017 | Application process survives interruption | PASS |
| RES018 | Consumer worker survives interruption | PASS |
| RES019 | Original broker restarted with persistent storage | PASS |
| RES020 | NATS connection automatically restored | PASS |
| RES021 | Durable consumer state preserved | PASS |
| RES022 | Consumer resumes telemetry processing | PASS |
| RES023 | Additional 50 telemetry events published | PASS |
| RES024 | Additional events processed and acknowledged | PASS |
| RES025 | No unexpected duplicate processing observed | PASS — aggregate evidence |
| RES026 | No application restart required | PASS |
| RES027 | Graceful application shutdown completed | PASS |
| RES028 | Development and integration environments remain isolated | PASS |

RES025 is supported by publication acknowledgments, publisher-reported duplicate counts, consumer sequence progression, final broker state, and application processing statistics.

A complete event-by-event comparison of all processed event identifiers was not performed. Consequently, this result must not be interpreted as proof of exactly-once processing or exhaustive event-level uniqueness.

## 15. Architectural Findings

### 15.1. Application Resilience

The application survived a controlled interruption of its messaging infrastructure without requiring a process restart.

### 15.2. Messaging Infrastructure Persistence

JetStream file-based storage preserved telemetry messages and durable consumer state across the controlled broker restart.

### 15.3. Automatic Recovery

The NATS Java Client restored its connection and subscriptions automatically.

The existing consumer worker subsequently resumed telemetry processing.

### 15.4. Health and Readiness Semantics

The application correctly distinguished between process liveness and dependency-aware operational readiness.

Broker unavailability affected readiness without affecting the observed liveness state.

This behavior provides a useful foundation for future container orchestration and deployment environments.

### 15.5. Observability

Application health indicators, connection lifecycle logs, consumer state, and processing statistics provided complementary evidence of the application's behavior.

### 15.6. Lifecycle Management

The consumer runtime, HTTP server, and messaging connection were shut down in a controlled sequence.

No resource cleanup failure was observed.

## 16. Verification Limitations

This verification was intentionally limited to a controlled interruption of a single-node NATS JetStream broker in an isolated local environment.

The following scenarios were not verified:

- Broker interruption while a telemetry event is being processed.
- Broker interruption between application processing and acknowledgment.
- Continuous event publication during broker unavailability.
- Abrupt broker termination or host failure.
- Permanent loss or corruption of persistent storage.
- Network partition and asymmetric connectivity failures.
- Multiple concurrent telemetry consumer instances.
- JetStream cluster failover and high availability.
- Persistent application-level idempotency.
- Database transaction consistency.
- Exactly-once processing semantics.
- Exhaustive event identifier uniqueness verification.
- Sustained throughput and recovery under production-scale load.

The current telemetry event processor performs logging-based processing. Persistent application state and transactional processing are outside the scope of this verification.

## 17. Follow-Up Activities

The verification evidence can be reused for the following integration testing activity:

222.12 — Active Worker Health and Readiness Verification.

The health indicator observations should be mapped against the acceptance criteria of that activity before determining whether additional execution is required.

Future resilience verification should address in-flight message processing, persistent idempotency, and infrastructure failure scenarios as the architecture evolves.

## 18. Conclusion

The Telemetry Processing Service successfully survived a controlled NATS JetStream broker interruption while its consumer worker was active.

The application maintained its process identity, correctly reported dependency unavailability, automatically recovered its messaging connection and subscriptions, and resumed telemetry processing.

A total of 100 telemetry events were published, received, and acknowledged across the baseline and post-recovery phases.

No unexpected duplicate processing was indicated by the aggregate evidence. No worker fetch failures, message handling failures, retry requests, or terminal settlements were recorded.

The application subsequently completed a graceful shutdown, preserving the durable consumer state.

No application implementation changes were required.

**Overall verification result: PASS within the documented test scope.**

## 19. Active Worker Health and Readiness Verification

### 19.1. Purpose

This section documents the verification of application health, liveness, readiness, and active telemetry consumer worker health during normal operation, broker interruption, and subsequent recovery.

This verification corresponds to activity 222.12 — Active Worker Health and Readiness Verification.

### 19.2. Verification Strategy

The verification reuses the empirical evidence collected during activity 222.11 — Active Consumer Broker Interruption.

The previous verification was performed with automatic consumer startup enabled and an active telemetry consumer worker.

The existing verification evidence covers all acceptance criteria defined for this activity.

Consequently, no additional application execution, infrastructure interruption, or implementation changes were required.

### 19.3. Health Indicator State Transitions

| Health indicator | Normal operation | Broker unavailable | Broker recovered |
|---|---|---|---|
| Overall health | UP | DOWN | UP |
| Liveness | UP | UP | UP |
| Readiness | UP | DOWN | UP |
| NATS health | UP | DOWN | UP |
| Telemetry worker health | UP | UP | UP |

The application process identity remained unchanged throughout the observed verification checkpoints.

### 19.4. HTTP Status Code Verification

| Endpoint | Broker unavailable | Broker recovered |
|---|---:|---:|
| /actuator/health | 503 | 200 |
| /actuator/health/liveness | 200 | 200 |
| /actuator/health/readiness | 503 | 200 |
| /actuator/health/nats | 503 | 200 |
| /actuator/health/telemetryWorker | 200 | 200 |

All observed HTTP response codes matched the expected application health semantics.

### 19.5. Acceptance Criteria

| ID | Acceptance criterion | Result | Evidence |
|---|---|---|---|
| HLT001 | Overall health UP during normal operation | PASS | Section 8.3 |
| HLT002 | Liveness UP during normal operation | PASS | Section 8.3 |
| HLT003 | Readiness UP during normal operation | PASS | Section 8.3 |
| HLT004 | NATS health UP during normal operation | PASS | Section 8.3 |
| HLT005 | Active worker health UP | PASS | Section 8.3 |
| HLT006 | Overall health DOWN during broker outage | PASS | Section 8.3 |
| HLT007 | Liveness remains UP during outage | PASS | Section 8.3 |
| HLT008 | Readiness DOWN during outage | PASS | Section 8.3 |
| HLT009 | NATS health DOWN during outage | PASS | Section 8.3 |
| HLT010 | Worker health remains UP during outage | PASS | Section 8.3 |
| HLT011 | Correct HTTP status codes during outage | PASS | Section 19.4 |
| HLT012 | Overall health automatically recovers | PASS | Sections 8.3, 11 |
| HLT013 | Readiness automatically recovers | PASS | Section 8.3 |
| HLT014 | All health endpoints return HTTP 200 after recovery | PASS | Section 19.4 |
| HLT015 | Application process identity remains unchanged | PASS | Sections 8.2, 10.2, 11 |

### 19.6. Architectural Findings

#### 19.6.1. Liveness Independence

Application liveness remained UP at the observed checkpoints during broker unavailability.

The temporary failure of an external messaging dependency did not cause application termination or require an application restart.

#### 19.6.2. Dependency-Aware Readiness

Application readiness correctly transitioned to DOWN when the NATS dependency became unavailable.

Readiness automatically recovered after the messaging connection and subscriptions were restored.

This behavior establishes a foundation for future readiness-based traffic management and container orchestration.

#### 19.6.3. Consumer Worker Lifecycle Independence

The telemetry consumer worker remained operational at the lifecycle level during broker unavailability.

The worker subsequently resumed telemetry processing after broker recovery without requiring manual intervention.

The worker health indicator represents worker lifecycle availability rather than successful message processing or continuous processing progress.

#### 19.6.4. Separation of Health Responsibilities

The verification demonstrated the separation of three distinct operational concerns:

- Liveness indicates whether the application remains alive.
- Readiness indicates whether the application is ready to perform its intended responsibilities, including access to required messaging infrastructure.
- Worker health indicates whether the telemetry consumer runtime is operational at the lifecycle level.

These health indicators provide complementary information about the operational state of the application.

### 19.7. Verification Limitations

This verification was limited to the health state transitions observed during a controlled broker interruption and recovery.

The following scenarios were not independently verified:

- Unexpected consumer worker termination.
- Consumer worker deadlock or indefinite blocking.
- Detection of stalled telemetry processing.
- Health endpoint behavior under sustained production-scale load.
- Health probe timeout behavior under network partition conditions.
- Container orchestration reactions to health state transitions.

Health indicators were verified at discrete observation points rather than through continuous automated monitoring.

### 19.8. Verification Summary

| Attribute | Result |
|---|---|
| Total acceptance criteria | 15 |
| Passed | 15 |
| Failed | 0 |
| Additional test executions | 0 |
| Implementation changes | 0 |
| Application restarts during verification | 0 |
| Verification method | Evidence reuse |
| Overall result | PASS |

### 19.9. Conclusion

The Telemetry Processing Service demonstrated the expected health, liveness, readiness, and consumer worker health behavior during normal operation, temporary broker unavailability, and subsequent recovery.

The application correctly distinguished between process availability and dependency-aware operational readiness.

All 15 acceptance criteria were satisfied using the existing verification evidence collected during activity 222.11.

**Activity 222.12 — Active Worker Health and Readiness Verification: PASS.**
