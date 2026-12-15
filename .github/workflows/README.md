# Continuous Integration

Project SITUATION uses GitHub Actions for automated
Maven build and test verification.

## Maven CI

The Maven CI workflow runs on pull requests targeting
main and on pushes to main.

The workflow uses a standard GitHub-hosted Ubuntu runner
with Eclipse Temurin Java 21.

### Build and Test Sequence

1. Start and bootstrap two isolated NATS JetStream brokers.
2. Build and install the shared event contracts.
3. Build and test the Mobile Unit Simulator, including
   its NATS integration test.
4. Build and test the Telemetry Processing Service,
   including its integration tests and JaCoCo quality gates.

The existing NATS configuration and bootstrap script
are reused without modification.

### Execution Controls

- One runner and one job.
- Execution timeout of 15 minutes.
- Cancellation of superseded runs.
- Read-only repository permissions.
- Maven dependency caching.
- Pull requests restore caches without saving changes.
- JDK caching is disabled.
- Test infrastructure is removed after execution
  whenever the cleanup step can run.

### Cost Management

The workflow uses standard GitHub-hosted runners
in a public repository.

No additional paid infrastructure or services
are required by the workflow design.

The target additional recurring service cost
is EUR 0 per month.

### Scope

The initial workflow covers the three Maven projects.

Qt/C++ builds, automated dependency vulnerability
scanning and additional security quality gates
are outside the initial implementation scope.

## Related Documentation

- [Sprint 4 Plan](../../docs/planning/sprint-04-plan.md)
- [Development Backlog](../../docs/planning/development-backlog.md)
- [Telemetry Processing Service](../../services/telemetry-processing-service/README.md)
- [GitHub Issue #5](https://github.com/SamiPuttonen/project-situation/issues/5)
