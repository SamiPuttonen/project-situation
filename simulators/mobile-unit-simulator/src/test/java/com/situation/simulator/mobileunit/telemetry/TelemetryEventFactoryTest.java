package com.situation.simulator.mobileunit.telemetry;

import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;
import com.situation.simulator.mobileunit.domain.MobileUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TelemetryEventFactoryTest {

    private static final Instant FIXED_TIME =
            Instant.parse("2026-12-04T12:00:00.123Z");

    private static final UUID FIXED_EVENT_ID =
            UUID.fromString(
                    "123e4567-e89b-12d3-a456-426614174000");

    private static final String SOURCE =
            "mobile-unit-simulator";

    private TelemetryEventFactory factory;
    private MobileUnit mobileUnit;

    @BeforeEach
    void setUp() {

        Clock clock = Clock.fixed(
                FIXED_TIME, ZoneOffset.UTC);

        factory = new TelemetryEventFactory(
                SOURCE,
                clock,
                () -> FIXED_EVENT_ID);

        mobileUnit = new MobileUnit(
                "UNIT-001",
                62.2426,
                25.7473,
                90.0,
                40.0);
    }

    @Test
    void shouldCreatePositionEvent() {

        MobileUnitPositionEvent event =
                factory.createPositionEvent(mobileUnit);

        assertEquals("UNIT-001", event.getMobileUnitId());

        assertTrue(event.hasLatitude());
        assertTrue(event.hasLongitude());

        assertEquals(62.2426, event.getLatitude());
        assertEquals(25.7473, event.getLongitude());

        assertFalse(event.hasAltitudeMeters());
    }

    @Test
    void shouldPopulateEventMetadata() {

        var metadata = factory.createPositionEvent(mobileUnit)
                .getMetadata();

        assertEquals(
                FIXED_EVENT_ID.toString(),
                metadata.getEventId());

        assertEquals(
                "telemetry.mobileunit.position",
                metadata.getEventType());

        assertEquals(1, metadata.getSchemaVersion());
        assertEquals(SOURCE, metadata.getSource());

        assertTrue(metadata.hasOccurredAt());
        assertFalse(metadata.hasCorrelationId());
    }

    @Test
    void shouldUseInjectedClock() {

        var timestamp = factory.createPositionEvent(mobileUnit)
                .getMetadata()
                .getOccurredAt();

        assertEquals(
                FIXED_TIME.getEpochSecond(),
                timestamp.getSeconds());

        assertEquals(
                FIXED_TIME.getNano(),
                timestamp.getNanos());
    }

    @Test
    void shouldUseExplicitObservationTimestamp() {

        Instant observationTime =
                FIXED_TIME.minusSeconds(5);

        var timestamp = factory.createPositionEvent(
                        mobileUnit, observationTime)
                .getMetadata()
                .getOccurredAt();

        assertEquals(
                observationTime.getEpochSecond(),
                timestamp.getSeconds());

        assertEquals(
                observationTime.getNano(),
                timestamp.getNanos());
    }

    @Test
    void shouldSerializeAndDeserializePositionEvent()
            throws Exception {

        MobileUnitPositionEvent original =
                factory.createPositionEvent(mobileUnit);

        byte[] payload = original.toByteArray();

        assertTrue(payload.length > 0);

        MobileUnitPositionEvent restored =
                MobileUnitPositionEvent.parseFrom(payload);

        assertEquals(original, restored);
    }

    @Test
    void shouldPreserveExplicitZeroCoordinates() {

        MobileUnit unit = new MobileUnit(
                "UNIT-002", 0.0, 0.0, 0.0, 0.0);

        var event = factory.createPositionEvent(unit);

        assertTrue(event.hasLatitude());
        assertTrue(event.hasLongitude());

        assertEquals(0.0, event.getLatitude());
        assertEquals(0.0, event.getLongitude());
    }

    @Test
    void shouldRejectEmptySource() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new TelemetryEventFactory(""));
    }

    @Test
    void shouldRejectNullMobileUnit() {

        assertThrows(
                NullPointerException.class,
                () -> factory.createPositionEvent(null));
    }

    @Test
    void shouldGenerateDifferentEventIdsForNewObservations() {

        TelemetryEventFactory productionFactory =
                new TelemetryEventFactory(SOURCE);

        var first =
                productionFactory.createPositionEvent(mobileUnit);

        var second =
                productionFactory.createPositionEvent(mobileUnit);

        assertNotEquals(
                first.getMetadata().getEventId(),
                second.getMetadata().getEventId());
    }
}