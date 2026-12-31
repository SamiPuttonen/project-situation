package com.situation.telemetry.persistence;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MobileUnitStateTest {

    private static final String UNIT_ID = "UNIT-001";
    private static final double LATITUDE = 62.2426;
    private static final double LONGITUDE = 25.7473;
    private static final Double ALTITUDE = 125.5;

    private static final UUID EVENT_ID =
            UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    private static final long OCCURRED_SECONDS = 1_800_000_000L;
    private static final int OCCURRED_NANOS = 123_456_789;

    @Test
    void shouldPreserveAllFieldValues() {

        MobileUnitState state = validState();

        assertEquals(UNIT_ID, state.mobileUnitId());
        assertEquals(LATITUDE, state.latitude());
        assertEquals(LONGITUDE, state.longitude());
        assertEquals(ALTITUDE, state.altitudeMeters());
        assertEquals(EVENT_ID, state.lastPositionEventId());
        assertEquals(
                OCCURRED_SECONDS,
                state.lastPositionOccurredSeconds()
        );
        assertEquals(
                OCCURRED_NANOS,
                state.lastPositionOccurredNanos()
        );
    }

    @Test
    void shouldAllowAbsentAltitude() {

        MobileUnitState state = create(
                UNIT_ID, LATITUDE, LONGITUDE, null,
                EVENT_ID, OCCURRED_SECONDS, OCCURRED_NANOS
        );

        assertNull(state.altitudeMeters());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "\n", " \t\n"})
    void shouldRejectBlankMobileUnitId(String unitId) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        unitId, LATITUDE, LONGITUDE, ALTITUDE,
                        EVENT_ID, OCCURRED_SECONDS, OCCURRED_NANOS)
        );

        assertEquals(
                "Mobile unit ID must not be blank",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"UNIT\0-001", "\0"})
    void shouldRejectMobileUnitIdContainingNul(String unitId) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        unitId, LATITUDE, LONGITUDE, ALTITUDE,
                        EVENT_ID, OCCURRED_SECONDS, OCCURRED_NANOS)
        );

        assertEquals(
                "Mobile unit ID must not contain NUL characters",
                exception.getMessage()
        );
    }

    @Test
    void shouldPreserveMobileUnitIdWithoutNormalization() {

        String unitId = "  Unit-001  ";

        MobileUnitState state = create(
                unitId, LATITUDE, LONGITUDE, ALTITUDE,
                EVENT_ID, OCCURRED_SECONDS, OCCURRED_NANOS
        );

        assertEquals(unitId, state.mobileUnitId());
    }

    @ParameterizedTest
    @ValueSource(doubles = {
            Double.NaN,
            Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY,
            -90.000001,
            90.000001
    })
    void shouldRejectInvalidLatitude(double latitude) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        UNIT_ID, latitude, LONGITUDE, ALTITUDE,
                        EVENT_ID, OCCURRED_SECONDS, OCCURRED_NANOS)
        );

        assertEquals(
                "Latitude must be finite and between -90 and 90",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @ValueSource(doubles = {
            Double.NaN,
            Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY,
            -180.000001,
            180.000001
    })
    void shouldRejectInvalidLongitude(double longitude) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        UNIT_ID, LATITUDE, longitude, ALTITUDE,
                        EVENT_ID, OCCURRED_SECONDS, OCCURRED_NANOS)
        );

        assertEquals(
                "Longitude must be finite and between -180 and 180",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @ValueSource(doubles = {
            Double.NaN,
            Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY
    })
    void shouldRejectNonFiniteAltitude(double altitude) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        UNIT_ID, LATITUDE, LONGITUDE, altitude,
                        EVENT_ID, OCCURRED_SECONDS, OCCURRED_NANOS)
        );

        assertEquals(
                "Altitude must be finite when present",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectMissingEventId() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        UNIT_ID, LATITUDE, LONGITUDE, ALTITUDE,
                        null, OCCURRED_SECONDS, OCCURRED_NANOS)
        );

        assertEquals(
                "Last position event ID must not be null",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @ValueSource(longs = {
            Long.MIN_VALUE,
            -62_135_596_801L,
            253_402_300_800L,
            Long.MAX_VALUE
    })
    void shouldRejectInvalidOccurredSeconds(long seconds) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        UNIT_ID, LATITUDE, LONGITUDE, ALTITUDE,
                        EVENT_ID, seconds, OCCURRED_NANOS)
        );

        assertEquals(
                "Last position timestamp seconds are out of range",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 1_000_000_000, Integer.MAX_VALUE})
    void shouldRejectInvalidOccurredNanos(int nanos) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        UNIT_ID, LATITUDE, LONGITUDE, ALTITUDE,
                        EVENT_ID, OCCURRED_SECONDS, nanos)
        );

        assertEquals(
                "Last position timestamp nanoseconds are out of range",
                exception.getMessage()
        );
    }

    @Test
    void shouldAcceptLowerBoundaries() {

        MobileUnitState state = create(
                UNIT_ID, -90.0, -180.0, ALTITUDE,
                EVENT_ID, -62_135_596_800L, 0
        );

        assertEquals(-90.0, state.latitude());
        assertEquals(-180.0, state.longitude());
        assertEquals(
                -62_135_596_800L,
                state.lastPositionOccurredSeconds()
        );
        assertEquals(0, state.lastPositionOccurredNanos());
    }

    @Test
    void shouldAcceptUpperBoundaries() {

        MobileUnitState state = create(
                UNIT_ID, 90.0, 180.0, ALTITUDE,
                EVENT_ID, 253_402_300_799L, 999_999_999
        );

        assertEquals(90.0, state.latitude());
        assertEquals(180.0, state.longitude());
        assertEquals(
                253_402_300_799L,
                state.lastPositionOccurredSeconds()
        );
        assertEquals(
                999_999_999,
                state.lastPositionOccurredNanos()
        );
    }

    @ParameterizedTest
    @ValueSource(doubles = {-430.0, 0.0, 8848.86})
    void shouldAcceptFiniteAltitude(double altitude) {

        MobileUnitState state = create(
                UNIT_ID, LATITUDE, LONGITUDE, altitude,
                EVENT_ID, OCCURRED_SECONDS, OCCURRED_NANOS
        );

        assertEquals(Double.valueOf(altitude), state.altitudeMeters());
    }

    @Test
    void shouldProvideRecordValueEquality() {

        MobileUnitState first = validState();
        MobileUnitState second = validState();

        MobileUnitState different = create(
                "UNIT-002", LATITUDE, LONGITUDE, ALTITUDE,
                EVENT_ID, OCCURRED_SECONDS, OCCURRED_NANOS
        );

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, different);
    }

    private static MobileUnitState validState() {

        return create(
                UNIT_ID, LATITUDE, LONGITUDE, ALTITUDE,
                EVENT_ID, OCCURRED_SECONDS, OCCURRED_NANOS
        );
    }

    private static MobileUnitState create(
            String unitId,
            double latitude,
            double longitude,
            Double altitude,
            UUID eventId,
            long seconds,
            int nanos
    ) {

        return new MobileUnitState(
                unitId, latitude, longitude, altitude,
                eventId, seconds, nanos
        );
    }
}
