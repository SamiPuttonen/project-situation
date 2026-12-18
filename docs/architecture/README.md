# Project SITUATION – Software Architecture

## Overview

Project SITUATION follows the C4 model for structured software architecture documentation.

The architecture model is maintained as code using Structurizr DSL.

## Architecture Models

Project SITUATION maintains two complementary architecture models.

| Model | Source | Purpose |
|---|---|---|
| Target Architecture | [workspace.dsl](../workspace.dsl) | Defines the intended MVP architecture |
| Current Implementation | [current-implementation.dsl](../current-implementation.dsl) | Describes the implemented architecture |

The target architecture is the primary architectural design model.
It does not imply that all architectural elements have already
been implemented.

The current implementation model is a separate visualization model
reflecting the implementation following Sprint 2 and public
repository preparation.

Both models are maintained as Structurizr DSL source files.
The exported SVG diagrams are derived visualization artifacts.

## Architecture Views

| Level | View | Scope | Status |
|---|---|---|---|
| C1 | [System Context](../diagrams/system-context.svg) | Target MVP | Rendered |
| C2 | [Container Architecture](../diagrams/container-architecture.svg) | Target MVP | Rendered |
| C2 | [Current Implementation](../diagrams/current-implementation.svg) | Implemented architecture | Rendered |
| C3 | Component | To be defined | Planned |
| C4 | Code | Where applicable | Planned |

Additional dynamic and deployment views will be introduced when required.

## Target Architecture Diagrams

### C1 - System Context

The system context diagram describes Project SITUATION within
its intended operational environment, including users and
external telemetry producers.

![Project SITUATION target system context](../diagrams/system-context.svg)

[Diagram legend](../diagrams/system-context-key.svg)

### C2 - Container Architecture

The container diagram describes the intended MVP containers,
their responsibilities, technologies and communication relationships.

The diagram includes planned components and integrations.

![Project SITUATION target container architecture](../diagrams/container-architecture.svg)

[Diagram legend](../diagrams/container-architecture-key.svg)

## Architecture Principles

- Event-driven communication.
- Loose coupling.
- Separation of concerns.
- Explicit and versioned interfaces.
- Independent component deployment.
- Reliability and observability.
- Security by design.
- Incremental architecture evolution.

## Related Documentation

- [Project Vision](../requirements/vision.md)
- [Functional Requirements](../requirements/functional-requirements.md)
- [Non-functional Requirements](../requirements/non-functional-requirements.md)
- [Architecture Decision Records](../adr/)

## Architecture Maintenance

Architecture changes shall be maintained alongside implementation changes.

Significant architectural decisions shall be documented using Architecture Decision Records (ADRs).

Changes to the architecture models shall be reviewed through the
project's version control workflow.

The current implementation model shall be reviewed when implemented
architectural elements or communication relationships change.

Affected SVG diagrams and their legends shall be regenerated when
the corresponding source models change.

The DSL source models remain authoritative. Exported diagrams shall
not be maintained independently through manual SVG modifications.

Maintaining separate target and implementation models introduces
a synchronization responsibility. Both models shall be reviewed
during relevant architectural changes and sprint acceptance.

## References

- C4 Model: https://c4model.com/
- Structurizr DSL: https://docs.structurizr.com/dsl

## Messaging Architecture

The messaging architecture defines the event communication
principles, subject naming conventions, JetStream streams,
durable consumers and event delivery semantics.

- [Messaging Architecture](messaging-architecture.md)
- [Messaging Infrastructure Verification Report](../verification/messaging-infrastructure-verification.md)

## Operational Database Architecture

The accepted database architecture is defined in
[ADR-0006: Define Database Ownership and Access Boundaries](../adr/decisions/0006-database-ownership.md).

### Database Ownership

Project SITUATION shall use one shared PostgreSQL/PostGIS
operational database per environment, with explicit logical
data ownership and service-specific access boundaries.

The shared database does not imply shared write ownership.

| Data responsibility | Owning service | Other service access |
|---|---|---|
| Mobile unit operational state | Telemetry Processing Service | Authorized read |
| Historical telemetry | Telemetry Processing Service | Authorized read |
| Processed event identifiers | Telemetry Processing Service | No access |
| Generated alerts | Telemetry Processing Service | Authorized read |
| Alert acknowledgements | Situation API Service | No default access |

These responsibilities describe the target architecture.
Historical telemetry, alerts and the Situation API Service
are subject to subsequent implementation work packages.

### Access Control

- Dedicated database identities for application services.
- Explicit least-privilege permissions.
- No direct modification of data owned by another service.
- Controlled cross-service read interfaces.
- Separate runtime, migration and administration privileges.
- Restricted default and inherited database privileges.
- No direct database access from operator clients or simulators.
- Isolated development and integration test databases.

### Transactional Consistency

Database transactions shall support atomic persistence of
processed event identifiers and associated business state
changes, in accordance with
[ADR-0007](../adr/decisions/0007-at-least-once-delivery.md).

Successful message acknowledgement shall follow successful
transaction completion.

Persistent telemetry processing shall not be enabled for
operational use until transactional idempotency and stale
event protection have been implemented and verified.

### Implementation Status

The database architecture decision is accepted.

The PostgreSQL/PostGIS infrastructure is implemented
and verified for local development.

PostgreSQL 18.7 and PostGIS 3.7.0 are available through
the optional Docker Compose database profile.

Authenticated connectivity, spatial functionality and
data persistence across container recreation have been
verified independently of the application services.

The database is not yet connected to the Telemetry
Processing Service. Application-level operational state
persistence remains planned.

The current implementation diagram continues to represent
the integrated application architecture. The standalone
database infrastructure is documented separately until
application integration is implemented.

See [Infrastructure Documentation](../../infrastructure/README.md)
for configuration, lifecycle management and verification.

Physical schemas, tables, indexes, database roles,
migration tooling and SQL grants are defined in
subsequent implementation work packages.


### Implemented Operational Schema

The initial operational database schema was implemented
on 18 December 2026 using Flyway versioned SQL migrations.

The database migration approach is defined in
[ADR-0012](../adr/decisions/0012-flyway-database-migrations.md).

The implementation establishes the persistence foundation
for mobile unit position telemetry and processed event
identifiers.

#### Database Schemas

| Schema | Responsibility |
|---|---|
| `telemetry` | Telemetry Processing Service operational data |
| `migration` | Flyway migration history |
| `public` | Existing PostGIS extension objects |
| `topology` | Existing PostGIS topology extension objects |

#### Operational Tables

| Table | Responsibility |
|---|---|
| `telemetry.mobile_unit_state` | Latest accepted mobile unit position |
| `telemetry.processed_events` | Processed event identifiers and metadata |
| `migration.flyway_schema_history` | Applied database migration history |

The processed events table is not a historical telemetry
repository. Its purpose is to support future transactional
duplicate event protection.

No foreign key is established between the latest position
event identifier and the processed events table. This avoids
coupling operational state to future processed event
retention policies.

#### Spatial Representation

Mobile unit positions are represented using
`geometry(Point,4326)` with WGS84 coordinates.

Longitude is stored as the X coordinate and latitude
as the Y coordinate.

Altitude is stored separately as an optional value.

A GiST index supports spatial queries against mobile unit
positions.

Database constraints reject invalid coordinate ranges,
empty geometries and non-finite altitude values.

#### Temporal Representation

Event occurrence timestamps are stored as separate
seconds and nanoseconds fields.

This representation preserves Protocol Buffers timestamp
precision without rounding event occurrence timestamps
to PostgreSQL microsecond precision.

Future event ordering comparisons shall use the seconds
and nanoseconds fields together.

Database-generated audit timestamps use `TIMESTAMPTZ`.

The latest position event identifier and occurrence
timestamp are position-specific, allowing future
operational state domains to evolve independently.

#### Implemented Access Boundaries

| Operation | Admin | Migrator | Telemetry runtime |
|---|---|---|---|
| Administrative bootstrap | Yes | No | No |
| Application schema migration | Administrative access | Yes | No |
| Read mobile unit state | Yes | Yes | Yes |
| Insert mobile unit state | Yes | Yes | Yes |
| Update mobile unit state | Yes | Yes | Yes |
| Delete mobile unit state | Yes | Yes | No |
| Read processed events | Yes | Yes | Yes |
| Insert processed events | Yes | Yes | Yes |
| Update or delete processed events | Yes | Yes | No |
| Access migration history | Yes | Yes | No |
| Application schema modification | Yes | Yes | No |

Administrative and migration privileges are not intended
for normal application runtime operations.

The future Situation API Service database role has not
yet been created.

#### Migration and Verification Status

The initial schema migration, V1, has been successfully
applied to the existing local development database.

Automated isolated verification covers bootstrap,
migration lifecycle, schema integrity, runtime access
control, spatial and temporal correctness, and
persistence across database container recreation.

The existing PostgreSQL and NATS development containers
were preserved during verification and schema deployment.

The Telemetry Processing Service does not yet read from
or write to the operational database.

Application-level persistence, transactional idempotency
and stale event protection remain subsequent implementation
steps. The current implementation architecture diagrams
therefore remain unchanged.

## Current Implementation Status

The current implementation diagram distinguishes the implemented
architecture from the target MVP architecture.

![Project SITUATION current implementation](../diagrams/current-implementation.svg)

[Diagram legend](../diagrams/current-implementation-key.svg) |
[Source model](../current-implementation.dsl)

The diagram reflects the implementation following Sprint 2 and
public repository preparation.

The Operator Client uses an in-process simulator and requests
map tiles from the external OpenStreetMap tile service.

The distributed telemetry pipeline operates independently of
the desktop prototype.

The Mobile Unit Simulator is represented as an external telemetry
producer relative to the Project SITUATION system boundary,
although its implementation is maintained in the same repository.

The Telemetry Processing Service initiates pull-based communication
with NATS JetStream. Relationship arrows represent interaction
direction rather than the exclusive direction of data transfer.

The target C4 model describes the intended MVP architecture.

At the Sprint 2 acceptance review, the implementation status
of the architectural elements is as follows:

| Architectural element | Implementation status |
|---|---|
| Operator Client | Local Qt prototype |
| Situation API Service | Planned |
| Telemetry Processing Service | Messaging foundation implemented |
| Event Broker | Implemented and verified |
| Operational Database | Infrastructure implemented and verified; application integration planned |
| Mobile Unit Simulator | Position telemetry implemented and verified |
| Sensor Simulator | Planned |

The implemented distributed telemetry pipeline consists of
the Mobile Unit Simulator, NATS JetStream and the Telemetry
Processing Service.

The current Telemetry Processing Service validates and processes
mobile unit position events using logging-based processing.

Persistent operational state, transactional idempotency,
alert generation and processed event publication remain planned.

The Operator Client currently operates independently using
local simulation data.

Local administrative health endpoints use HTTP.
HTTPS and WSS remain target architecture protocols.

The current implementation is a development foundation
and does not represent the complete integrated MVP.

## Structurizr Documentation Integration

The architecture documentation and Architecture Decision Records
are maintained as Markdown source files within the project repository.

GitHub is the primary documentation browsing platform. Structurizr
provides an integrated architecture modelling, visualization and
documentation environment.

### Known Navigation Limitations

The following limitations were identified during verification using
Structurizr v2026.10.26 on 12 December 2026:

- Relative hyperlinks between imported architecture documents may
  not resolve to their intended destinations.
- Relative hyperlinks from Architecture Decision Records to architecture
  documentation may result in a Not Found error.
- Hyperlinks to repository documents outside the imported documentation
  scope may result in a Not Found error.
- Hyperlinks to non-Markdown source files, including `workspace.dsl`,
  may result in a Bad Request error.
- Browser Back and Forward navigation may not consistently restore
  the expected documentation section.

All 37 inline Markdown hyperlinks within the imported source documents
were verified to reference existing repository targets. Runtime
hyperlink verification was performed using representative navigation
scenarios.

Navigation between Architecture Decision Records was successfully
demonstrated.

These limitations do not invalidate the architecture model or the
underlying repository documentation.

### Resolution Strategy

Repository-relative hyperlinks are intentionally preserved to maintain
documentation portability, branch independence and a single source
of truth.

Structurizr-specific hyperlink transformation may be introduced in a
future automated documentation generation process.

The identified navigation limitations are accepted for the current
development phase and are not considered blockers for public repository
publication.

## Diagram Regeneration

Architecture diagrams are generated locally from the Structurizr
DSL source models. No external diagram rendering service is required.

### Reference Rendering Environment

The following rendering environment was used during architecture
visualization verification on 12 December 2026.

| Attribute | Value |
|---|---|
| Structurizr version | 2026.10.26 |
| Structurizr libraries | 6.2.4 |
| Java runtime | 21.0.13 |
| Container platform | Linux / AMD64 |
| Container memory limit | 1 GiB |
| Container CPU limit | 2 |
| Export format | SVG |

The reference container image is identified by the following
immutable repository digest:

```text
structurizr/structurizr@sha256:8aebde645a7cc8d3b9e1e774cd6d75a84ce45d74ae70eb783876182fe7db31a2
```

The image digest identifies the reference image but does not
constitute a security or provenance audit.

### Prepare Isolated Workspaces

Run the following commands from the repository root using a
Bash-compatible shell.

```bash
STRUCTURIZR_IMAGE="structurizr/structurizr@sha256:8aebde645a7cc8d3b9e1e774cd6d75a84ce45d74ae70eb783876182fe7db31a2"

docker pull --platform linux/amd64 "$STRUCTURIZR_IMAGE"

TARGET_WORKSPACE="$(mktemp -d)"
CURRENT_WORKSPACE="$(mktemp -d)"

cp docs/workspace.dsl "$TARGET_WORKSPACE/workspace.dsl"

cp -R docs/architecture "$TARGET_WORKSPACE/architecture"

mkdir -p "$TARGET_WORKSPACE/adr"

cp -R docs/adr/decisions "$TARGET_WORKSPACE/adr/decisions"

cp docs/current-implementation.dsl \
    "$CURRENT_WORKSPACE/workspace.dsl"
```

The target workspace includes the architecture documentation
and accepted Architecture Decision Records required by its
DSL import directives.

The current implementation workspace contains only its
standalone DSL source model.

Temporary workspaces prevent Structurizr-generated runtime
files from modifying the canonical repository documentation.

### Start the Rendering Environments

The following commands assume that the container names and
host ports are available.

Create a dedicated Docker bridge network if it does not
already exist:

```bash
docker network inspect situation-architecture-rendering \
    >/dev/null 2>&1 || \
    docker network create situation-architecture-rendering
```

Start the target architecture renderer:

```bash
docker run -d \
    --name situation-structurizr \
    --platform linux/amd64 \
    --pull never \
    --network situation-architecture-rendering \
    --memory=1g \
    --cpus=2 \
    --restart=no \
    -p 127.0.0.1:18080:8080 \
    --mount "type=bind,source=$TARGET_WORKSPACE,target=/workspace" \
    "$STRUCTURIZR_IMAGE" local /workspace
```

Start the current implementation renderer:

```bash
docker run -d \
    --name situation-structurizr-current \
    --platform linux/amd64 \
    --pull never \
    --network situation-architecture-rendering \
    --memory=1g \
    --cpus=2 \
    --restart=no \
    -p 127.0.0.1:18081:8080 \
    --mount "type=bind,source=$CURRENT_WORKSPACE,target=/workspace" \
    "$STRUCTURIZR_IMAGE" local /workspace
```

Open the corresponding local rendering environment:

| Workspace | Local URL |
|---|---|
| Target Architecture | http://127.0.0.1:18080 |
| Current Implementation | http://127.0.0.1:18081 |

These rendering environments are intended for local development.
They do not require authentication and must not be exposed to
untrusted networks.

The dedicated bridge network does not guarantee network egress
isolation.

### Export Architecture Diagrams

Select the required diagram and use the Structurizr export
function with the following settings.

| Setting | Value |
|---|---|
| Theme | Light |
| Title / metadata | Disabled |
| Crop | Enabled |
| Animation steps | Disabled |
| Download | Enabled |
| Filename prefix | Empty |
| Format | SVG |

Export the following views and their associated legends.

| View key | Exported filename | Repository filename |
|---|---|---|
| SystemContext | SystemContext.svg | system-context.svg |
| SystemContext | SystemContext-key.svg | system-context-key.svg |
| Containers | Containers.svg | container-architecture.svg |
| Containers | Containers-key.svg | container-architecture-key.svg |
| CurrentImplementation | CurrentImplementation.svg | current-implementation.svg |
| CurrentImplementation | CurrentImplementation-key.svg | current-implementation-key.svg |

The accepted SVG artifacts are stored in the
[diagrams directory](../diagrams/).

### Verify Generated Artifacts

Before replacing existing SVG artifacts:

- Verify that the source models load successfully.
- Review Structurizr inspection findings.
- Verify architecture elements and relationship directions.
- Verify that target and implemented architecture remain distinct.
- Review diagram readability and legend completeness.
- Verify that each SVG is well-formed XML.
- Verify that each SVG contains a valid viewBox attribute.
- Check for unexpected script elements and non-local href references.
- Calculate SHA-256 checksums for the accepted artifacts.
- Review repository changes before committing the generated files.

These checks do not constitute a comprehensive SVG security audit.

The regeneration process aims to produce semantically equivalent
architecture visualizations. Byte-for-byte identical SVG output
is not guaranteed.

### Stop Rendering Environments

After completing visualization and verification, stop and remove
the rendering containers created for this process:

```bash
docker stop situation-structurizr situation-structurizr-current

docker rm situation-structurizr situation-structurizr-current
```

Temporary workspace directories may be removed after verifying
that all accepted artifacts have been copied to the repository.

Remove the dedicated rendering network only when no other
containers require it.

The development NATS infrastructure is independent of the
rendering environments and must not be removed during
rendering environment cleanup.

Automated diagram regeneration and verification may be
introduced in a future CI/CD workflow.

## Architecture Visualization Verification

The architecture models and exported diagrams were verified
on 12 December 2026 during public repository preparation.

### Verification Results

| Verification | Target Architecture | Current Implementation |
|---|---|---|
| DSL parsing | Passed | Passed |
| Architecture rendering | Passed | Passed |
| Visual diagram verification | 2/2 passed | 1/1 passed |
| SVG technical verification | 4/4 passed | 2/2 passed |
| Structurizr inspections | 110 | 75 |
| Inspection errors | 0 | 3 accepted |
| Inspection warnings | 0 | 0 |
| Inspection information findings | 0 | 0 |
| Ignored findings | 0 | 0 |

Additional consolidated verification confirmed:

- SHA-256 integrity of all eight architecture artifacts.
- Source integrity of both isolated rendering workspaces.
- Separation of target and current implementation workspaces.
- Absence of tracked Structurizr runtime artifacts.
- Absence of runtime artifacts in the canonical docs directory.
- Successful repository whitespace verification.
- Availability of both local rendering environments.
- Continued availability of the development NATS infrastructure.

### Accepted Current Implementation Inspection Findings

The current implementation workspace is intentionally maintained
as a standalone visualization model rather than a complete
architecture documentation workspace.

The following inspection findings were reviewed and accepted.

| ID | Inspection | Acceptance rationale |
|---|---|---|
| CUR-INS-001 | model.softwaresystem.documentation | Documentation is maintained in the primary target architecture workspace |
| CUR-INS-002 | model.softwaresystem.decisions | Architecture Decision Records are maintained in the primary target architecture workspace |
| CUR-INS-003 | model.element.noview | The standalone model intentionally contains only a container view |

The Project SITUATION software system is represented as a
system boundary in the current implementation container view.

A separate system context view is not required for the intended
purpose of this visualization model.

All three findings remain visible in Structurizr inspection
results. No inspection suppression was introduced.

The findings are accepted for the current development phase
and shall be reconsidered if the scope of the standalone
visualization model changes.

### Accepted Architecture Artifacts

| Artifact | Size in bytes |
|---|---:|
| system-context.svg | 23155 |
| system-context-key.svg | 1965 |
| container-architecture.svg | 47024 |
| container-architecture-key.svg | 3731 |
| current-implementation.svg | 23951 |
| current-implementation-key.svg | 3269 |
| Total SVG size | 103095 |

All six SVG artifacts were visually reviewed and verified
as well-formed XML documents containing viewBox attributes.

No script elements or non-local href references were detected
during the technical SVG verification.

### Known Limitations and Verification Boundaries

- Automatic diagram layout may introduce unused space and
  wrapped relationship labels.
- Standalone SVG files may require browser zoom adjustment.
- GitHub SVG rendering remains subject to verification.
- Separate DSL models require coordinated maintenance.
- Structurizr documentation navigation limitations remain
  documented in the Known Navigation Limitations section.
- The SVG checks do not constitute a comprehensive security audit.
- The rendering image has not undergone a comprehensive
  security or provenance audit.
- The documented regeneration procedure is based on verified
  individual activities but has not yet been executed as a
  complete end-to-end procedure in its final documented form.

Architecture visualization verification confirms the reviewed
models and visualization artifacts. It does not independently
verify the runtime behavior of the represented software system.

The current implementation diagram does not imply completion
of the integrated MVP.

Runtime behavior and engineering quality are addressed in
the separate project verification reports.

### Acceptance Decision

The target architecture and current implementation visualizations
were accepted on 12 December 2026.

All three architecture diagrams and their associated legends
were accepted for inclusion in the project repository.

The three known current implementation inspection findings
were explicitly accepted without suppression.

The remaining visualization limitations are not considered
blockers for the current public repository preparation phase.

GitHub rendering verification remains an outstanding activity.
