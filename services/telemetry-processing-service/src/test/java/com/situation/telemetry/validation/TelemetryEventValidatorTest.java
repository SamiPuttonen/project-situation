package com.situation.telemetry.validation;

import com.google.protobuf.Timestamp;
import com.situation.contracts.common.v1.EventMetadata;
import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class TelemetryEventValidatorTest {

    private static final String VALID_EVENT_ID =
            "550e8400-e29b-41d4-a716-446655440000";

    private static final String VALID_CORRELATION_ID =
            "550e8400-e29b-41d4-a716-446655440001";

    private final TelemetryEventValidator validator =
            new TelemetryEventValidator();

    // VAL-001
    @Test
    void shouldAcceptValidPositionEvent() {

        assertDoesNotThrow(
                () -> validator.validate(createValidEvent())
        );
    }

    // VAL-002
    @Test
    void shouldAcceptZeroCoordinates() {

        var event = createValidEvent().toBuilder()
                .setLatitude(0.0)
                .setLongitude(0.0)
                .build();

        assertDoesNotThrow(() -> validator.validate(event));
    }

    // VAL-003
    @ParameterizedTest
    @CsvSource({
            "-90.0, -180.0",
            "-90.0, 180.0",
            "90.0, -180.0",
            "90.0, 180.0"
    })
    void shouldAcceptCoordinateBoundaries(
            double latitude,
            double longitude
    ) {

        var event = createValidEvent().toBuilder()
                .setLatitude(latitude)
                .setLongitude(longitude)
                .build();

        assertDoesNotThrow(() -> validator.validate(event));
    }

    // VAL-004
    @Test
    void shouldRejectNullEvent() {

        assertInvalid(null, "must not be null");
    }

    // VAL-005
    @Test
    void shouldRejectMissingMetadata() {

        var event = createValidEvent().toBuilder()
                .clearMetadata()
                .build();

        assertInvalid(event, "metadata");
    }

    // VAL-006
    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            "invalid-uuid",
            "1-1-1-1-1"
    })
    void shouldRejectInvalidEventId(String eventId) {

        var metadata = createValidMetadata().toBuilder()
                .setEventId(eventId)
                .build();

        assertInvalid(withMetadata(metadata), "event_id");
    }

    // VAL-007
    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "telemetry.sensor.temperature"
    })
    void shouldRejectInvalidEventType(String eventType) {

        var metadata = createValidMetadata().toBuilder()
                .setEventType(eventType)
                .build();

        assertInvalid(withMetadata(metadata), "event type");
    }

    // VAL-008
    @ParameterizedTest
    @ValueSource(ints = {0, 2, 99})
    void shouldRejectUnsupportedSchemaVersion(int version) {

        var metadata = createValidMetadata().toBuilder()
                .setSchemaVersion(version)
                .build();

        assertInvalid(withMetadata(metadata), "schema version");
    }

    // VAL-009
    @Test
    void shouldRejectMissingTimestamp() {

        var metadata = createValidMetadata().toBuilder()
                .clearOccurredAt()
                .build();

        assertInvalid(withMetadata(metadata), "timestamp");
    }

    // VAL-010
    @ParameterizedTest
    @CsvSource({
            "-62135596801, 0",
            "253402300800, 0",
            "0, -1",
            "0, 1000000000"
    })
    void shouldRejectInvalidTimestamp(
            long seconds,
            int nanos
    ) {

        var metadata = createValidMetadata().toBuilder()
                .setOccurredAt(
                        Timestamp.newBuilder()
                                .setSeconds(seconds)
                                .setNanos(nanos)
                                .build()
                )
                .build();

        assertInvalid(withMetadata(metadata), "timestamp");
    }

    // VAL-011
    @ParameterizedTest
    @CsvSource({
            "-62135596800, 0",
            "253402300799, 999999999"
    })
    void shouldAcceptTimestampBoundaries(
            long seconds,
            int nanos
    ) {

        var metadata = createValidMetadata().toBuilder()
                .setOccurredAt(
                        Timestamp.newBuilder()
                                .setSeconds(seconds)
                                .setNanos(nanos)
                                .build()
                )
                .build();

        assertDoesNotThrow(
                () -> validator.validate(withMetadata(metadata))
        );
    }

    // VAL-012
    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void shouldRejectBlankSource(String source) {

        var metadata = createValidMetadata().toBuilder()
                .setSource(source)
                .build();

        assertInvalid(withMetadata(metadata), "source");
    }

    // VAL-013
    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void shouldRejectBlankMobileUnitId(String mobileUnitId) {

        var event = createValidEvent().toBuilder()
                .setMobileUnitId(mobileUnitId)
                .build();

        assertInvalid(event, "mobile_unit_id");
    }

    // VAL-014
    @Test
    void shouldRejectMissingLatitude() {

        var event = createValidEvent().toBuilder()
                .clearLatitude()
                .build();

        assertInvalid(event, "Latitude must be present");
    }

    // VAL-015
    @Test
    void shouldRejectMissingLongitude() {

        var event = createValidEvent().toBuilder()
                .clearLongitude()
                .build();

        assertInvalid(event, "Longitude must be present");
    }

    // VAL-016
    @ParameterizedTest
    @ValueSource(doubles = {
            -90.0001,
            90.0001,
            Double.NaN,
            Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY
    })
    void shouldRejectInvalidLatitude(double latitude) {

        var event = createValidEvent().toBuilder()
                .setLatitude(latitude)
                .build();

        assertInvalid(event, "latitude");
    }

    // VAL-017
    @ParameterizedTest
    @ValueSource(doubles = {
            -180.0001,
            180.0001,
            Double.NaN,
            Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY
    })
    void shouldRejectInvalidLongitude(double longitude) {

        var event = createValidEvent().toBuilder()
                .setLongitude(longitude)
                .build();

        assertInvalid(event, "longitude");
    }

    // VAL-018
    @ParameterizedTest
    @ValueSource(doubles = {-50.0, 0.0, 150.0})
    void shouldAcceptFiniteAltitude(double altitude) {

        var event = createValidEvent().toBuilder()
                .setAltitudeMeters(altitude)
                .build();

        assertDoesNotThrow(() -> validator.validate(event));
    }

    // VAL-019
    @ParameterizedTest
    @ValueSource(doubles = {
            Double.NaN,
            Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY
    })
    void shouldRejectInvalidAltitude(double altitude) {

        var event = createValidEvent().toBuilder()
                .setAltitudeMeters(altitude)
                .build();

        assertInvalid(event, "Altitude");
    }

    // VAL-020
    @Test
    void shouldAcceptValidCorrelationId() {

        var metadata = createValidMetadata().toBuilder()
                .setCorrelationId(VALID_CORRELATION_ID)
                .build();

        assertDoesNotThrow(
                () -> validator.validate(withMetadata(metadata))
        );
    }

    // VAL-021
    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            "invalid-uuid",
            "1-1-1-1-1"
    })
    void shouldRejectInvalidCorrelationId(String correlationId) {

        var metadata = createValidMetadata().toBuilder()
                .setCorrelationId(correlationId)
                .build();

        assertInvalid(withMetadata(metadata), "correlation_id");
    }

    private void assertInvalid(
            MobileUnitPositionEvent event,
            String expectedMessage
    ) {

        var exception = assertThrows(
                TelemetryValidationException.class,
                () -> validator.validate(event)
        );

        assertTrue(
                exception.getMessage().contains(expectedMessage),
                () -> "Unexpected validation message: "
                        + exception.getMessage()
        );
    }

    private MobileUnitPositionEvent withMetadata(
            EventMetadata metadata
    ) {

        return createValidEvent().toBuilder()
                .setMetadata(metadata)
                .build();
    }

    private EventMetadata createValidMetadata() {

        return EventMetadata.newBuilder()
                .setEventId(VALID_EVENT_ID)
                .setEventType("telemetry.mobileunit.position")
                .setSchemaVersion(1)
                .setOccurredAt(
                        Timestamp.newBuilder()
                                .setSeconds(1796479200L)
                                .build()
                )
                .setSource("mobile-unit-simulator")
                .build();
    }

    private MobileUnitPositionEvent createValidEvent() {

        return MobileUnitPositionEvent.newBuilder()
                .setMetadata(createValidMetadata())
                .setMobileUnitId("UNIT-001")
                .setLatitude(62.2426)
                .setLongitude(25.7473)
                .build();
    }
}
