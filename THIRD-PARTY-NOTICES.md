# Project SITUATION — Third-Party Notices

| Document information | Value |
|---|---|
| Version | 1.3.0 |
| Date | 2026-12-18 |
| Project release baseline | v0.4.0 |
| Status | Source publication license review completed |
| Maintainer | Sami Puttonen |

## 1. Purpose and Scope

Project SITUATION is an independently maintained software engineering and architecture portfolio project demonstrating a distributed real-time situational awareness platform.

This document identifies principal third-party software components, libraries, development tools, external services, and data sources used by the project.

Its purpose is to:

- Acknowledge third-party software and data providers.
- Identify applicable licenses and external service terms.
- Distinguish original project materials from third-party materials.
- Support reproducible dependency license reviews.
- Establish a foundation for future distribution compliance assessments.

The current review is limited to source code publication and local development usage.

This document is not an exhaustive software bill of materials (SBOM), a complete reproduction of third-party license texts, or a formal legal compliance assessment.

## 2. Project Licensing

Copyright © 2026 Sami Puttonen.

All rights reserved.

Original Project SITUATION materials are subject to the project copyright and usage notice, to the extent that the project maintainer holds the applicable rights.

Third-party software, libraries, generated materials, tools, and data remain subject to their respective licenses, copyright notices, and applicable terms.

The project copyright notice does not replace, restrict, or override rights granted under applicable third-party licenses.

Public availability of the project source code does not imply that the original project materials are distributed under an open-source license.

The project's copyright and usage terms are documented in [LICENSE.md](LICENSE.md).

All three Project SITUATION Maven modules explicitly declare the project's All rights reserved licensing terms in their POM metadata. These declarations do not alter the licenses of third-party dependencies.

## 3. Qt Desktop Client

The desktop operator client uses Qt 6.10.3 and is implemented using C++20, Qt Quick, and QML.

### 3.1 Qt Components

| Component | Purpose |
|---|---|
| Qt Core | Core application functionality |
| Qt GUI | Graphical application infrastructure |
| Qt QML | Declarative application runtime |
| Qt Quick | Desktop user interface |
| Qt Quick Layouts | User interface layout management |
| Qt Quick Controls | User interface controls |
| Qt Location | Map visualization |
| Qt Positioning | Geographic positioning |
| Qt OpenStreetMap plugin | Map tile integration |

### 3.2 Licensing

The current development environment uses the open-source edition of Qt.

Applicable Qt components are available under LGPL version 3 or other applicable licensing alternatives, depending on the specific component and source file.

The Qt OpenStreetMap geoservices plugin entry-point source file in version 6.10.3 identifies the following licensing alternatives:

- Qt Commercial License
- LGPL-3.0-only
- GPL-2.0-only
- GPL-3.0-only

This source-file verification does not constitute a complete license audit of the Qt framework or its plugins.

Qt and its associated components remain subject to their original copyright notices and license terms.

The project does not currently distribute Qt libraries, Qt installers, or compiled desktop application packages.

### 3.3 References

- Qt licensing: https://www.qt.io/licensing/
- Qt licensing documentation: https://doc.qt.io/qt-6/licensing.html
- Qt OpenStreetMap plugin documentation: https://doc.qt.io/qt-6.10/location-plugin-osm.html
- Qt Location source repository: https://github.com/qt/qtlocation
- GNU LGPL version 3: https://www.gnu.org/licenses/lgpl-3.0.html

## 4. Java Dependencies

The Java components use Java 21 and Maven-based dependency management.

The following tables identify principal dependencies. Additional direct and transitive dependencies are included in the module-specific dependency and license reports described in Section 8.

### 4.1 Shared Event Contracts

Module: `schemas`

| Component | Version | License |
|---|---|---|
| Protocol Buffers Java | 4.33.0 | BSD 3-Clause |
| JUnit Jupiter | 5.13.4 | EPL 2.0 |

Protocol Buffers provides serialization and generated Java representations of the shared event contracts.

Upstream Protocol Buffers materials and applicable generated-code support components retain their respective license terms.

### 4.2 Mobile Unit Simulator

Module: `simulators/mobile-unit-simulator`

| Component | Version | License |
|---|---|---|
| jnats | 2.21.1 | Apache 2.0 |
| Protocol Buffers Java | 4.33.0 | BSD 3-Clause |
| SLF4J | 2.0.17 | MIT |
| Logback | 1.5.18 | EPL 1.0 or LGPL (version unspecified in reviewed Maven metadata) |
| Bouncy Castle LTS | 2.73.7 | MIT-style license |
| JUnit Jupiter | 5.13.4 | EPL 2.0 |

Bouncy Castle is included through the resolved dependency graph.

### 4.3 Telemetry Processing Service

Module: `services/telemetry-processing-service`

| Component | Version | License |
|---|---|---|
| Spring Boot | 4.1.3 | Apache 2.0 |
| Spring Framework | 7.0.11 | Apache 2.0 |
| jnats | 2.21.1 | Apache 2.0 |
| Protocol Buffers Java | 4.33.0 | BSD 3-Clause |
| SLF4J | 2.0.20 | MIT |
| Logback | 1.5.38 | EPL 2.0 or LGPL 2.1, according to reviewed metadata |
| Bouncy Castle LTS | 2.73.7 | MIT-style license |
| JUnit Jupiter | 6.0.3 | EPL 2.0 |
| Mockito | 5.23.0 | MIT |

Versions reflect the dependency resolution reviewed during the initial publication preparation.

### 4.4 Additional Transitive Dependencies

The reviewed Java dependency graphs contain additional components distributed under licenses including:

- Apache License 2.0
- MIT License
- BSD 2-Clause License
- BSD 3-Clause License
- Eclipse Public License 1.0
- Eclipse Public License 2.0
- Eclipse Distribution License 1.0
- GNU Lesser General Public License 2.1
- GPL version 2 with the Classpath Exception, where applicable
- CC0 1.0

Certain components provide multiple or conditional licensing alternatives.

The applicable license must be determined at the individual component and version level. The presence of a license in this list does not imply that it applies to every dependency.

### 4.5 Dependency Copyright and Attribution

All third-party Java libraries retain their respective copyright notices and license terms.

Where applicable, original LICENSE and NOTICE files must be preserved or reproduced in accordance with the relevant distribution requirements.

This document does not replace those original notices.

### 4.6 References

- Protocol Buffers: https://github.com/protocolbuffers/protobuf
- NATS Java client: https://github.com/nats-io/nats.java
- Spring Boot: https://github.com/spring-projects/spring-boot
- Spring Framework: https://github.com/spring-projects/spring-framework
- SLF4J: https://www.slf4j.org/license.html
- Logback: https://logback.qos.ch/license.html
- Bouncy Castle: https://www.bouncycastle.org/
- JUnit: https://github.com/junit-team/junit-framework
- Mockito: https://github.com/mockito/mockito

## 5. Build and Test Tooling

Project SITUATION uses third-party tools and plugins for compilation, dependency resolution, source generation, testing, and code coverage analysis.

### 5.1 Selected Maven Plugins and Extensions

| Component | Version | License |
|---|---|---|
| Protobuf Maven Plugin | 0.6.1 | Apache 2.0 |
| OS Maven Plugin | 1.7.1 | Apache 2.0 |
| Exec Maven Plugin | 3.5.0 | Apache 2.0 |
| Spring Boot Maven Plugin | 4.1.3 | Apache 2.0 |
| Maven Failsafe Plugin | 3.5.6 | Apache 2.0 |
| JaCoCo Maven Plugin | 0.8.14 | EPL 2.0 |
| License Maven Plugin | 2.5.0 | LGPL 3.0 |

The License Maven Plugin is used for dependency license reporting and is not currently configured as a permanent project build dependency.

### 5.2 Development Environment

Additional development tools include:

- Java Development Kit
- Apache Maven
- CMake
- Ninja
- Qt Creator
- Docker Engine and Docker Compose
- NATS CLI
- Git

These tools are installed separately and are not distributed as part of the project source repository.

Their respective licenses and usage terms remain applicable.

### 5.3 References

- Apache Maven: https://maven.apache.org/
- JaCoCo: https://www.jacoco.org/jacoco/
- License Maven Plugin: https://www.mojohaus.org/license-maven-plugin/
- Protobuf Maven Plugin: https://github.com/xolstice/protobuf-maven-plugin

## 6. Infrastructure Components

### 6.1 NATS Server

Project SITUATION uses NATS Server with JetStream enabled for asynchronous event messaging and durable message storage.

| Property | Value |
|---|---|
| Component | NATS Server |
| Version | 2.15.3 |
| License | Apache License 2.0 |
| Container image reference | `nats:2.15.3` |

The NATS Server license was reviewed against the upstream source repository for the referenced version.

The project provides Docker Compose configuration, NATS configuration, stream definitions, consumer definitions, and infrastructure initialization scripts.

The NATS container image is retrieved separately and is not redistributed by the project.

The container image may contain additional components subject to their respective licenses.

### 6.2 Docker Infrastructure

Docker and Docker Compose are used for local infrastructure provisioning.

The use of these tools is subject to their respective licenses and, where applicable, product subscription and service terms.

Project SITUATION does not distribute Docker installation packages or third-party container image archives.

### 6.3 References

- NATS Server: https://github.com/nats-io/nats-server
- NATS Server 2.15.3 license: https://github.com/nats-io/nats-server/blob/v2.15.3/LICENSE
- NATS documentation: https://docs.nats.io/
- Docker Official Image for NATS: https://hub.docker.com/_/nats
- Docker licensing: https://docs.docker.com/subscription/

### 6.4 PostgreSQL and PostGIS

Project SITUATION uses PostgreSQL and PostGIS as the
local operational database infrastructure.

| Component | Version | License |
|---|---|---|
| PostgreSQL | 18.7 | PostgreSQL License |
| PostGIS | 3.7.0 | GPL-2.0-or-later (general project license) |
| Docker PostGIS build materials | 18-3.7 | MIT |

The selected container image is identified by the following
version tag and immutable repository digest:

`postgis/postgis:18-3.7@sha256:7ef5be7f9886f2e5d47862ab9beb1f69e773e72d0148efaf77354784ed532142`

The PostgreSQL License permits commercial and proprietary
software usage, subject to its applicable license terms.

PostGIS is generally licensed under the GNU General Public
License, version 2 or later. Individual source files and
additional components may have different applicable licenses.

According to the upstream PostGIS licensing FAQ, ordinary
database usage does not require applications accessing
PostGIS to adopt the GPL.

The MIT license of the Docker PostGIS build materials does
not replace the licenses of PostgreSQL, PostGIS or other
components included in the container image.

### 6.5 Database Infrastructure Usage and Distribution

The PostgreSQL/PostGIS container image is retrieved
separately from the upstream distribution.

Project SITUATION does not modify or redistribute
the PostgreSQL or PostGIS software or container image.

The project repository contains original Docker Compose
configuration, credential templates, infrastructure
verification scripts and related documentation.

The current usage and source publication model does not
introduce an identified requirement to change the license
of original Project SITUATION materials.

The database infrastructure license review was performed
on December 17, 2026, using upstream project licensing
documentation and repository license files.

This review does not constitute a complete component-level
license audit of the selected container image.

A separate distribution compliance assessment is required
before redistributing database binaries, modified database
software or container images containing these components.

### 6.6 Database Infrastructure References

- PostgreSQL License: https://www.postgresql.org/about/licence/
- PostGIS license information: https://github.com/postgis/postgis/blob/master/LICENSE.TXT
- PostGIS licensing FAQ: https://www.postgis.net/documentation/faq/gpl-license/
- Docker PostGIS: https://github.com/postgis/docker-postgis
- Docker PostGIS license: https://github.com/postgis/docker-postgis/blob/master/LICENSE
- Docker PostGIS image: https://hub.docker.com/r/postgis/postgis

### 6.7 Flyway Database Migration Tool

#### Component Identification

| Attribute | Value |
|---|---|
| Component | Flyway by Redgate |
| Version | 13.15.0 |
| Edition | Community Edition |
| Open-source core license | Apache License 2.0 |
| Usage | Local database schema migration and verification |

The migration container image is:

```text
redgate/flyway:13.15.0@sha256:37b590d7315f27bc12899ce2ff5f60a118162277ae61194f888b22c6e5928cce
```

#### License and Copyright

The upstream Flyway open-source project is licensed
under the Apache License, Version 2.0.

Copyright (C) Red Gate Software Ltd 2010-2026.

The open-source core license does not constitute a
license classification of the complete container image.

The image may contain additional components and
dependencies governed by their respective licenses
and applicable distribution terms.

#### Usage and Distribution

Project SITUATION references the upstream Flyway
container image for local development and verification.

The repository does not redistribute the container
image or bundle Flyway binaries.

The current implementation uses Community Edition
migration functionality. No commercial Flyway features
are required by the verified implementation.

A comprehensive container dependency inventory,
license audit and vulnerability assessment have not
been performed as part of this implementation.

#### References

- [Flyway source repository](https://github.com/flyway/flyway)
- [Flyway upstream license](https://github.com/flyway/flyway/blob/main/LICENSE.txt)
- [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0)
- [Flyway Community Edition](https://www.red-gate.com/products/flyway/community/)
- [Flyway command documentation](https://documentation.red-gate.com/flyway/reference/commands)
- [Flyway container image](https://hub.docker.com/r/redgate/flyway)

License references reviewed on 18 December 2026.

## 7. OpenStreetMap

### 7.1 Map Data

The desktop operator client uses OpenStreetMap for geographic visualization.

OpenStreetMap data is made available under the Open Data Commons Open Database License (ODbL) version 1.0.

Copyright and attribution:

**© OpenStreetMap contributors**

Applicable attribution and database licensing obligations remain in effect independently of the Project SITUATION source code copyright notice.

The project does not currently distribute an OpenStreetMap database or a modified derivative database.

### 7.2 Map Tile Service

The desktop operator client is configured to use the standard OpenStreetMap tile service operated by the OpenStreetMap Foundation.

Configured tile endpoint:

`https://tile.openstreetmap.org/`

The tile service is subject to the OpenStreetMap Foundation Tile Usage Policy.

Access to the public tile service is not guaranteed and does not include a service-level agreement.

The public tile service is intended for limited interactive development and demonstration usage in the current project.

It is not designated as the production map infrastructure for Project SITUATION.

### 7.3 Client Configuration

The current Qt map integration includes:

| Configuration | Value |
|---|---|
| Map plugin | `osm` |
| Map type | Custom URL Map |
| Tile endpoint protocol | HTTPS |
| Application User-Agent configuration | `ProjectSITUATION` |
| Tile prefetching configuration | `NoPrefetching` |
| Remote provider repository | Disabled |
| Copyright visibility | Enabled |
| Attribution link | OpenStreetMap copyright page |

The attribution is displayed within the map interface and provides a functional link to the OpenStreetMap copyright page.

The application-specific User-Agent and disabled prefetching settings have been verified at the source configuration level.

Actual HTTP request headers, tile caching behavior, and runtime prefetching behavior have not yet been independently verified.

### 7.4 External Service and Privacy Considerations

Map tile requests are sent to an external service.

These requests may disclose information such as the requesting IP address, requested geographic tile coordinates, and map zoom levels.

The current implementation uses synthetic mobile unit data for demonstration purposes.

Offline or self-hosted map services should be evaluated before using the platform in restricted, sensitive, or production environments.

Bulk tile downloading and offline tile acquisition from the public OpenStreetMap tile service are not part of the intended project usage.

### 7.5 References

- OpenStreetMap copyright and licensing: https://www.openstreetmap.org/copyright
- Open Data Commons ODbL 1.0: https://opendatacommons.org/licenses/odbl/1-0/
- OpenStreetMap Tile Usage Policy: https://operations.osmfoundation.org/policies/tiles/
- OpenStreetMap attribution guidelines: https://osmfoundation.org/wiki/Licence/Attribution_Guidelines

## 8. Dependency License Reports

### 8.1 Reviewed Modules

Dependency license reports were generated for:

- `schemas`
- `simulators/mobile-unit-simulator`
- `services/telemetry-processing-service`

The initial review identified 106 module-level dependency report entries, including 104 external dependency entries and two references to the internal shared event contracts artifact.

These figures include dependencies appearing in more than one module and do not represent a count of unique third-party components.

### 8.2 Dependency Graph Generation

The resolved dependency graphs can be inspected from the repository root using:

```bash
mvn -f schemas/pom.xml dependency:tree

mvn -f simulators/mobile-unit-simulator/pom.xml dependency:tree

mvn -f services/telemetry-processing-service/pom.xml dependency:tree
```

The shared event contracts artifact must be available in the local Maven repository before resolving dependent modules.

If necessary, install it using:

```bash
mvn -f schemas/pom.xml clean install
```

### 8.3 License Report Generation

Module-specific dependency license reports can be regenerated using the License Maven Plugin:

```bash
for module in \
    schemas \
    simulators/mobile-unit-simulator \
    services/telemetry-processing-service
do
    mvn -f "$module/pom.xml" \
        org.codehaus.mojo:license-maven-plugin:2.5.0:add-third-party \
        -Dlicense.excludedScopes= \
        -Dlicense.includeTransitiveDependencies=true \
        -Dlicense.failOnMissing=false \
        -Dlicense.force=true || break
done
```

The generated reports are located under each module:

```text
target/generated-sources/license/THIRD-PARTY.txt
```

The reports are generated build artifacts and are not maintained as manually edited source files.

### 8.4 Report Interpretation

Maven license reports primarily rely on dependency metadata.

Such metadata may be incomplete, inconsistent, outdated, or insufficient to describe conditional licensing alternatives.

The reporting command does not enforce a license compliance gate.

Missing or ambiguous license information must be investigated using upstream source repositories, original license files, and applicable distribution terms.

### 8.5 License Metadata Verification

On December 12, 2026, project-specific license metadata was added to all three Maven modules.

The effective Maven POM of each module was verified to contain exactly one project license declaration: All rights reserved.

The shared event contracts artifact was rebuilt and installed in the local Maven repository. All 14 event contract unit tests passed.

Dependency license reports were regenerated using License Maven Plugin version 2.5.0 and compared against the preserved baseline reports.

| Verification metric | Before | After |
|---|---:|---:|
| Explicit project license declarations | 0 | 3 |
| Dependency license reports | 3 | 3 |
| Total dependency report entries | 106 | 106 |
| External dependency entries | 104 | 104 |
| Internal dependency entries | 2 | 2 |
| Unknown license entries | 2 | 0 |

All 104 external dependency report entries remained unchanged.

The two internal shared event contracts entries changed from Unknown license to All rights reserved.

All 21 automated baseline comparison checks passed.

These results confirm the expected project license metadata changes at the Maven model and dependency report levels. They do not establish binary integrity, dependency security, or complete legal license compliance.

## 9. Distribution Considerations

The current publication scope consists of project source code, configuration files, architecture documentation, and development documentation.

A separate license compliance assessment is required before distributing:

- Compiled Qt desktop application packages.
- Qt runtime libraries or plugins.
- Executable Java archives containing third-party dependencies.
- Container images containing project applications or third-party components.
- Bundled OpenStreetMap data or offline map packages.
- Installation packages containing third-party development tools.

Future distribution assessments must consider applicable requirements concerning copyright notices, license texts, source code availability, modifications, library replacement or relinking, and redistribution restrictions.

The current source publication review does not authorize or certify future binary distribution.

## 10. Known Limitations

The initial third-party review has the following limitations:

- Maven dependency metadata has not been independently validated against every upstream license file.
- The complete transitive dependency graph of all build plugins has not undergone a component-level license audit.
- Exact Logback version-specific license texts have not been independently verified in full.
- The complete Qt framework and plugin source tree has not undergone a file-level license audit.
- The NATS container image has not undergone a complete embedded component license audit.
- The PostgreSQL/PostGIS container image has not undergone a complete embedded component license audit.
- Database infrastructure licensing was reviewed at the upstream project level, not against every version-specific source file.
- Runtime OpenStreetMap HTTP headers, caching, and prefetching behavior remain unverified.
- Automated software composition analysis and license compliance gates are not yet integrated into CI/CD.
- Dependency security and vulnerability assessments are separate from license assessments.

The absence of identified licensing conflicts within the reviewed scope does not constitute a guarantee of complete legal compliance.

## 11. Maintenance

This document should be reviewed and updated whenever:

- A third-party dependency is introduced, removed, or upgraded.
- The Qt framework or its modules are upgraded.
- Infrastructure container images are changed.
- External services or map providers are changed.
- The project licensing strategy is modified.
- A new distribution format is introduced.
- Automated dependency analysis identifies new licensing information.

Future CI/CD development should support reproducible dependency inventories, vulnerability assessment, and appropriate license compliance verification.

Dependency vulnerability scanning and license compliance verification are complementary but distinct activities.

## 12. General License References

The following references provide access to commonly encountered license texts and license information:

- Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0
- MIT License: https://opensource.org/license/mit
- BSD 2-Clause License: https://opensource.org/license/bsd-2-clause
- BSD 3-Clause License: https://opensource.org/license/bsd-3-clause
- Eclipse Public License 1.0: https://www.eclipse.org/legal/epl-v10.html
- Eclipse Public License 2.0: https://www.eclipse.org/legal/epl-2.0/
- Eclipse Distribution License 1.0: https://www.eclipse.org/org/documents/edl-v10.php
- GNU LGPL version 2.1: https://www.gnu.org/licenses/old-licenses/lgpl-2.1.html
- GNU LGPL version 3: https://www.gnu.org/licenses/lgpl-3.0.html
- GNU GPL version 2: https://www.gnu.org/licenses/old-licenses/gpl-2.0.html
- PostgreSQL License: https://www.postgresql.org/about/licence/
- GNU Classpath Exception: https://www.gnu.org/software/classpath/license.html
- CC0 1.0: https://creativecommons.org/publicdomain/zero/1.0/
- Open Data Commons ODbL 1.0: https://opendatacommons.org/licenses/odbl/1-0/
- SPDX License List: https://spdx.org/licenses/

The original license texts, copyright notices, and applicable upstream terms take precedence over summaries provided in this document.

---

Project SITUATION — Third-Party Notices

Copyright © 2026 Sami Puttonen. All rights reserved with respect to original project materials.
