package com.situation.contracts;

import com.google.protobuf.Timestamp;
import com.situation.contracts.common.v1.EventMetadata;
import com.situation.contracts.telemetry.v1.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventSerializationTest {

    private static final String EVENT_ID =
            "550e8400-e29b-41d4-a716-446655440000";

    private static final String CORRELATION_ID =
            "660e8400-e29b-41d4-a716-446655440001";

    private EventMetadata createMetadata(
            String eventType,
            String source) {

        return EventMetadata.newBuilder()
                .setEventId(EVENT_ID)
                .setEventType(eventType)
                .setSchemaVersion(1)
                .setOccurredAt(Timestamp.newBuilder()
                        .setSeconds(1796385600L)
                        .setNanos(123000000)
                        .build())
                .setSource(source)
                .build();
    }

    @Test
    @DisplayName("SCHEMA-001: Event metadata round-trip")
    void eventMetadataRoundTrip() throws Exception {

        EventMetadata original = createMetadata(
                "telemetry.mobileunit.position",
                "mobile-unit-simulator");

        EventMetadata restored =
                EventMetadata.parseFrom(original.toByteArray());

        assertEquals(original, restored);
        assertEquals(EVENT_ID, restored.getEventId());
        assertEquals(1, restored.getSchemaVersion());
        assertTrue(restored.hasOccurredAt());
    }

    @Test
    @DisplayName("SCHEMA-002: Mobile unit position round-trip")
    void mobileUnitPositionRoundTrip() throws Exception {

        MobileUnitPositionEvent original =
                MobileUnitPositionEvent.newBuilder()
                        .setMetadata(createMetadata(
                                "telemetry.mobileunit.position",
                                "mobile-unit-simulator"))
                        .setMobileUnitId("UNIT-001")
                        .setLatitude(62.2426)
                        .setLongitude(25.7473)
                        .setAltitudeMeters(125.5)
                        .build();

        MobileUnitPositionEvent restored =
                MobileUnitPositionEvent.parseFrom(
                        original.toByteArray());

        assertEquals(original, restored);
        assertTrue(restored.hasMetadata());
        assertTrue(restored.hasLatitude());
        assertTrue(restored.hasLongitude());
        assertTrue(restored.hasAltitudeMeters());
    }

    @Test
    @DisplayName("SCHEMA-003: Mobile unit status round-trip")
    void mobileUnitStatusRoundTrip() throws Exception {

        MobileUnitStatusEvent original =
                MobileUnitStatusEvent.newBuilder()
                        .setMetadata(createMetadata(
                                "telemetry.mobileunit.status",
                                "mobile-unit-simulator"))
                        .setMobileUnitId("UNIT-001")
                        .setStatus(
                                MobileUnitStatus.MOBILE_UNIT_STATUS_ACTIVE)
                        .setDescription("Unit operational")
                        .build();

        MobileUnitStatusEvent restored =
                MobileUnitStatusEvent.parseFrom(
                        original.toByteArray());

        assertEquals(original, restored);
        assertTrue(restored.hasDescription());
    }

    @Test
    @DisplayName("SCHEMA-004: Mobile unit battery round-trip")
    void mobileUnitBatteryRoundTrip() throws Exception {

        MobileUnitBatteryEvent original =
                MobileUnitBatteryEvent.newBuilder()
                        .setMetadata(createMetadata(
                                "telemetry.mobileunit.battery",
                                "mobile-unit-simulator"))
                        .setMobileUnitId("UNIT-001")
                        .setBatteryLevelPercent(87.5)
                        .setCharging(false)
                        .build();

        MobileUnitBatteryEvent restored =
                MobileUnitBatteryEvent.parseFrom(
                        original.toByteArray());

        assertEquals(original, restored);
        assertTrue(restored.hasBatteryLevelPercent());
        assertTrue(restored.hasCharging());
        assertFalse(restored.getCharging());
    }

    @Test
    @DisplayName("SCHEMA-005: Sensor temperature round-trip")
    void sensorTemperatureRoundTrip() throws Exception {

        SensorTemperatureEvent original =
                SensorTemperatureEvent.newBuilder()
                        .setMetadata(createMetadata(
                                "telemetry.sensor.temperature",
                                "sensor-simulator"))
                        .setSensorId("SENSOR-001")
                        .setTemperatureCelsius(21.5)
                        .build();

        SensorTemperatureEvent restored =
                SensorTemperatureEvent.parseFrom(
                        original.toByteArray());

        assertEquals(original, restored);
        assertTrue(restored.hasTemperatureCelsius());
    }

    @Test
    @DisplayName("SCHEMA-006: Sensor status round-trip")
    void sensorStatusRoundTrip() throws Exception {

        SensorStatusEvent original =
                SensorStatusEvent.newBuilder()
                        .setMetadata(createMetadata(
                                "telemetry.sensor.status",
                                "sensor-simulator"))
                        .setSensorId("SENSOR-001")
                        .setStatus(
                                SensorStatus.SENSOR_STATUS_OPERATIONAL)
                        .setDescription("Sensor operational")
                        .build();

        SensorStatusEvent restored =
                SensorStatusEvent.parseFrom(
                        original.toByteArray());

        assertEquals(original, restored);
        assertTrue(restored.hasDescription());
    }

    @Test
    @DisplayName("SCHEMA-007: Missing position coordinates")
    void missingPositionCoordinates() throws Exception {

        MobileUnitPositionEvent original =
                MobileUnitPositionEvent.newBuilder()
                        .setMobileUnitId("UNIT-001")
                        .build();

        MobileUnitPositionEvent restored =
                MobileUnitPositionEvent.parseFrom(
                        original.toByteArray());

        assertFalse(restored.hasLatitude());
        assertFalse(restored.hasLongitude());
        assertFalse(restored.hasAltitudeMeters());
    }

    @Test
    @DisplayName("SCHEMA-008: Explicit zero coordinates")
    void explicitZeroCoordinates() throws Exception {

        MobileUnitPositionEvent original =
                MobileUnitPositionEvent.newBuilder()
                        .setLatitude(0.0)
                        .setLongitude(0.0)
                        .build();

        MobileUnitPositionEvent restored =
                MobileUnitPositionEvent.parseFrom(
                        original.toByteArray());

        assertTrue(restored.hasLatitude());
        assertTrue(restored.hasLongitude());
        assertEquals(0.0, restored.getLatitude());
        assertEquals(0.0, restored.getLongitude());
    }

    @Test
    @DisplayName("SCHEMA-009: Missing battery level")
    void missingBatteryLevel() throws Exception {

        MobileUnitBatteryEvent original =
                MobileUnitBatteryEvent.newBuilder().build();

        MobileUnitBatteryEvent restored =
                MobileUnitBatteryEvent.parseFrom(
                        original.toByteArray());

        assertFalse(restored.hasBatteryLevelPercent());
    }

    @Test
    @DisplayName("SCHEMA-010: Explicit zero battery level")
    void explicitZeroBatteryLevel() throws Exception {

        MobileUnitBatteryEvent original =
                MobileUnitBatteryEvent.newBuilder()
                        .setBatteryLevelPercent(0.0)
                        .build();

        MobileUnitBatteryEvent restored =
                MobileUnitBatteryEvent.parseFrom(
                        original.toByteArray());

        assertTrue(restored.hasBatteryLevelPercent());
        assertEquals(0.0, restored.getBatteryLevelPercent());
    }

    @Test
    @DisplayName("SCHEMA-011: Default enum values")
    void defaultEnumValues() throws Exception {

        MobileUnitStatusEvent mobileUnit =
                MobileUnitStatusEvent.parseFrom(
                        MobileUnitStatusEvent.newBuilder()
                                .build()
                                .toByteArray());

        SensorStatusEvent sensor =
                SensorStatusEvent.parseFrom(
                        SensorStatusEvent.newBuilder()
                                .build()
                                .toByteArray());

        assertEquals(
                MobileUnitStatus.MOBILE_UNIT_STATUS_UNSPECIFIED,
                mobileUnit.getStatus());

        assertEquals(
                SensorStatus.SENSOR_STATUS_UNSPECIFIED,
                sensor.getStatus());
    }

    @Test
    @DisplayName("SCHEMA-012: Optional correlation identifier")
    void optionalCorrelationIdentifier() throws Exception {

        EventMetadata withoutCorrelation = createMetadata(
                "telemetry.mobileunit.position",
                "mobile-unit-simulator");

        EventMetadata withCorrelation =
                withoutCorrelation.toBuilder()
                        .setCorrelationId(CORRELATION_ID)
                        .build();

        EventMetadata restoredWithout =
                EventMetadata.parseFrom(
                        withoutCorrelation.toByteArray());

        EventMetadata restoredWith =
                EventMetadata.parseFrom(
                        withCorrelation.toByteArray());

        assertFalse(restoredWithout.hasCorrelationId());
        assertTrue(restoredWith.hasCorrelationId());
        assertEquals(
                CORRELATION_ID,
                restoredWith.getCorrelationId());
    }

    @Test
    @DisplayName("SCHEMA-013: Missing versus zero temperature")
    void missingVersusZeroTemperature() throws Exception {

        SensorTemperatureEvent missing =
                SensorTemperatureEvent.newBuilder().build();

        SensorTemperatureEvent zero =
                SensorTemperatureEvent.newBuilder()
                        .setTemperatureCelsius(0.0)
                        .build();

        SensorTemperatureEvent restoredMissing =
                SensorTemperatureEvent.parseFrom(
                        missing.toByteArray());

        SensorTemperatureEvent restoredZero =
                SensorTemperatureEvent.parseFrom(
                        zero.toByteArray());

        assertFalse(restoredMissing.hasTemperatureCelsius());
        assertTrue(restoredZero.hasTemperatureCelsius());
        assertEquals(0.0, restoredZero.getTemperatureCelsius());
    }

    @Test
    @DisplayName("SCHEMA-014: Missing versus false charging status")
    void missingVersusFalseChargingStatus() throws Exception {

        MobileUnitBatteryEvent missing =
                MobileUnitBatteryEvent.newBuilder().build();

        MobileUnitBatteryEvent notCharging =
                MobileUnitBatteryEvent.newBuilder()
                        .setCharging(false)
                        .build();

        MobileUnitBatteryEvent restoredMissing =
                MobileUnitBatteryEvent.parseFrom(
                        missing.toByteArray());

        MobileUnitBatteryEvent restoredNotCharging =
                MobileUnitBatteryEvent.parseFrom(
                        notCharging.toByteArray());

        assertFalse(restoredMissing.hasCharging());
        assertTrue(restoredNotCharging.hasCharging());
        assertFalse(restoredNotCharging.getCharging());
    }
}
