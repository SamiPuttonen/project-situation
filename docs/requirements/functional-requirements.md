# Project SITUATION – Functional Requirements

| Document information | |
|---|---|
| Version | 0.1.0 |
| Status | Draft |
| Created | 2026-12-02 |
| Project | SITUATION |
| Related document | [Project Vision](vision.md) |

## 1. Purpose

This document defines the functional requirements of Project SITUATION.

The requirements describe the expected system capabilities independently of their technical implementation.

Each requirement has a unique identifier, priority, description, and acceptance criteria to support implementation, verification, and traceability.

## 2. Requirement Prioritization

Requirements are prioritized using the MoSCoW method:

- **Must:** Essential for the initial MVP.
- **Should:** Important but not essential for the initial MVP.
- **Could:** Desirable functionality for future development.
- **Won't:** Explicitly excluded from the current scope.

## 3. Functional Requirements

### FR-001 – Telemetry Collection

**Priority:** Must

**Description:**

The system shall receive telemetry from multiple independent mobile units and distributed sensors.

Telemetry shall include a source identifier, event timestamp, and source-specific measurement or status information.

**Acceptance Criteria:**

- Telemetry can be received from multiple independent sources.
- Each telemetry event can be associated with its originating source.
- Invalid telemetry is rejected without interrupting the processing of valid events.

### FR-002 – Mobile Unit Tracking

**Priority:** Must

**Description:**

The system shall maintain the latest known geographical position and operational status of each registered mobile unit.

**Acceptance Criteria:**

- Each mobile unit has a unique identifier.
- Latitude and longitude are maintained for each mobile unit.
- New position updates are reflected in the current operational state.
- Older position events do not overwrite newer position information.

### FR-003 – Asynchronous Event Processing

**Priority:** Must

**Description:**

The system shall support asynchronous exchange and processing of operational events between distributed components.

**Acceptance Criteria:**

- Event producers and consumers operate independently.
- Multiple consumers can process relevant operational events.
- Temporary consumer unavailability does not cause the loss of acknowledged, durably accepted events.
- Duplicate event delivery does not cause incorrect operational state.

### FR-004 – Current Operational State

**Priority:** Must

**Description:**

The system shall provide access to the latest known operational state of mobile units and sensors.

**Acceptance Criteria:**

- The latest known state of each registered source can be retrieved.
- State changes are made available to connected operator clients.
- The system distinguishes current information from stale information.
- Newly connected operator clients can obtain an initial state snapshot.

### FR-005 – Threshold-Based Alerts

**Priority:** Must

**Description:**

The system shall generate alerts when telemetry measurements violate configured operational thresholds.

**Acceptance Criteria:**

- Thresholds can be configured for supported measurement types.
- Threshold violations generate identifiable alert events.
- Alerts include the source identifier, timestamp, severity, and reason.
- Repeated measurements belonging to the same active violation do not create uncontrolled duplicate alerts.

### FR-006 – Connectivity Loss Detection

**Priority:** Must

**Description:**

The system shall detect when a mobile unit or sensor stops providing telemetry within a configured time interval.

**Acceptance Criteria:**

- The system maintains the latest received telemetry timestamp for each source.
- Sources exceeding the configured timeout are marked offline.
- Connectivity loss generates an alert.
- Resumed telemetry updates the connectivity state and resolves the corresponding connectivity-loss condition.

### FR-007 – Historical Event Retrieval

**Priority:** Must

**Description:**

The system shall retain operational events and provide access to historical information.

**Acceptance Criteria:**

- Operational events are stored with their source identifiers and timestamps.
- Historical events can be retrieved by source identifier.
- Historical events can be filtered by time range.
- Historical information remains available after a controlled system restart.

### FR-008 – Alert Acknowledgement

**Priority:** Must

**Description:**

The system shall allow operators to acknowledge generated alerts.

**Acceptance Criteria:**

- Unacknowledged alerts are distinguishable from acknowledged alerts.
- An operator can acknowledge an existing alert.
- The acknowledgement timestamp and operator identifier are recorded.
- Acknowledgement does not delete the original alert or resolve the underlying condition.

### FR-009 – Interactive Map Visualization

**Priority:** Must

**Description:**

The system shall provide an interactive geographical visualization of mobile units and sensors.

**Acceptance Criteria:**

- Mobile units are displayed at their latest known geographical positions.
- Operational status is visually distinguishable.
- Position changes are reflected automatically.
- Operators can pan and zoom the map.
- Required map attribution is displayed.

### FR-010 – Mobile Unit Selection

**Priority:** Must

**Description:**

The system shall allow operators to select individual mobile units and inspect their current operational information.

**Acceptance Criteria:**

- Mobile units can be selected from a list or the map.
- Selection is synchronized between the available views.
- Selected units are visually distinguishable.
- Detailed position and status information is displayed.
- Displayed information updates automatically when the underlying state changes.
- Operators can center the map on the selected unit.
- Operators can clear the current selection.

### FR-011 – Telemetry Simulation

**Priority:** Must

**Description:**

The system shall provide synthetic telemetry generation for development, demonstration, and testing purposes.

**Acceptance Criteria:**

- At least 10 mobile units can be simulated.
- At least 50 distributed sensors can be simulated.
- Telemetry generation intervals can be configured.
- Mobile unit position changes can be simulated.
- Sensor measurements and threshold violations can be simulated.
- Connectivity loss and recovery can be simulated.
- All simulated operational data is synthetic.

### FR-012 – Sensor Visualization

**Priority:** Must

**Description:**

The system shall provide operators with access to the current measurements and operational status of distributed sensors.

**Acceptance Criteria:**

- Sensors are identifiable individually.
- Geographically located sensors can be displayed on the map.
- Current measurement values are displayed.
- Measurement timestamps and connectivity states are available.
- Sensors with active alerts are visually distinguishable.

### FR-013 – Operational Filtering

**Priority:** Should

**Description:**

The system should allow operators to filter displayed operational information.

**Acceptance Criteria:**

- Mobile units can be filtered by operational status.
- Sensors can be filtered by type.
- Alerts can be filtered by severity and acknowledgement status.
- Filters can be cleared.

### FR-014 – System Health Monitoring

**Priority:** Should

**Description:**

The system should provide administrators with access to component health and connectivity information.

**Acceptance Criteria:**

- The health status of backend components can be retrieved.
- Messaging infrastructure connectivity can be monitored.
- Database connectivity can be monitored.
- Component failures are distinguishable from normal operation.

## 4. Requirement Traceability

Functional requirements shall be traceable to architectural components, implementation tasks, and verification activities.

Requirement identifiers should be referenced in:

- Architecture documentation.
- Development issues.
- Pull requests.
- Automated tests.
- Acceptance test documentation.

## 5. Scope Limitations

The initial implementation uses synthetic operational data only.

Integration with actual emergency response systems, classified information, real-person tracking, and automated operational decision-making is outside the initial MVP scope.

## 6. Open Questions

The following topics require further specification:

- Telemetry event structure and schema versioning.
- Supported sensor types and measurement units.
- Alert severity classification.
- Alert lifecycle and resolution rules.
- Event retention periods.
- Operator identity management.
- Connectivity timeout configuration.
- Event ordering and delivery guarantees.

Quantitative performance, security, availability, and reliability targets are defined separately in the non-functional requirements.

## 7. Revision History

| Version | Date | Description |
|---|---|---|
| 0.1.0 | 2026-12-02 | Initial functional requirements definition |

