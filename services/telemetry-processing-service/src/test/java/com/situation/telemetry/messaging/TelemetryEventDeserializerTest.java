package com.situation.telemetry.messaging;

import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Timestamp;
import com.situation.contracts.common.v1.EventMetadata;
import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TelemetryEventDeserializerTest {

    private static final String POSITION_SUBJECT =
            TelemetryEventDeserializer.POSITION_SUBJECT;

    private final TelemetryEventDeserializer deserializer =
            new TelemetryEventDeserializer();

    @Test
    void shouldDeserializeValidPositionEvent() throws Exception {

        MobileUnitPositionEvent original = createValidEvent();

        MobileUnitPositionEvent result =
                deserializer.deserialize(
                        POSITION_SUBJECT,
                        original.toByteArray()
                );

        assertEquals(original, result);
        assertEquals("UNIT-001", result.getMobileUnitId());
        assertEquals(62.2426, result.getLatitude(), 0.000001);
        assertEquals(25.7473, result.getLongitude(), 0.000001);
        assertTrue(result.hasMetadata());
    }

    @Test
    void shouldRejectUnsupportedSubject() {

        assertThrows(
                TelemetryDeserializationException.class,
                () -> deserializer.deserialize(
                        "situation.telemetry.sensor.temperature.v1",
                        createValidEvent().toByteArray()
                )
        );
    }

    @Test
    void shouldRejectUnsupportedSubjectVersion() {

        assertThrows(
                TelemetryDeserializationException.class,
                () -> deserializer.deserialize(
                        "situation.telemetry.mobileunit.position.v2",
                        createValidEvent().toByteArray()
                )
        );
    }

    @Test
    void shouldRejectNullSubject() {

        assertThrows(
                TelemetryDeserializationException.class,
                () -> deserializer.deserialize(
                        null,
                        createValidEvent().toByteArray()
                )
        );
    }

    @Test
    void shouldRejectNullPayload() {

        assertThrows(
                TelemetryDeserializationException.class,
                () -> deserializer.deserialize(
                        POSITION_SUBJECT,
                        null
                )
        );
    }

    @Test
    void shouldRejectEmptyPayload() {

        assertThrows(
                TelemetryDeserializationException.class,
                () -> deserializer.deserialize(
                        POSITION_SUBJECT,
                        new byte[0]
                )
        );
    }

    @Test
    void shouldRejectMalformedProtobufPayload() {

        byte[] malformedPayload = {
                0x0A, 0x05, 0x01
        };

        assertThrows(
                TelemetryDeserializationException.class,
                () -> deserializer.deserialize(
                        POSITION_SUBJECT,
                        malformedPayload
                )
        );
    }

    @Test
    void shouldDeserializeEventWithoutMetadata()
            throws Exception {

        MobileUnitPositionEvent original =
                MobileUnitPositionEvent.newBuilder()
                        .setMobileUnitId("UNIT-001")
                        .setLatitude(62.2426)
                        .setLongitude(25.7473)
                        .build();

        MobileUnitPositionEvent result =
                deserializer.deserialize(
                        POSITION_SUBJECT,
                        original.toByteArray()
                );

        assertEquals(original, result);
        assertFalse(result.hasMetadata());
    }

    @Test
    void shouldPreserveOriginalParsingException() {

        byte[] malformedPayload = {
                0x0A, 0x05, 0x01
        };

        TelemetryDeserializationException exception =
                assertThrows(
                        TelemetryDeserializationException.class,
                        () -> deserializer.deserialize(
                                POSITION_SUBJECT,
                                malformedPayload
                        )
                );

        assertInstanceOf(
                InvalidProtocolBufferException.class,
                exception.getCause()
        );
    }

    private MobileUnitPositionEvent createValidEvent() {

        EventMetadata metadata =
                EventMetadata.newBuilder()
                        .setEventId(
                                "550e8400-e29b-41d4-a716-446655440000"
                        )
                        .setEventType(
                                "telemetry.mobileunit.position"
                        )
                        .setSchemaVersion(1)
                        .setOccurredAt(
                                Timestamp.newBuilder()
                                        .setSeconds(1796479200L)
                                        .build()
                        )
                        .setSource("mobile-unit-simulator")
                        .build();

        return MobileUnitPositionEvent.newBuilder()
                .setMetadata(metadata)
                .setMobileUnitId("UNIT-001")
                .setLatitude(62.2426)
                .setLongitude(25.7473)
                .build();
    }
}
