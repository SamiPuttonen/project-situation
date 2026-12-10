package com.situation.telemetry.processing;

import com.google.protobuf.Timestamp;
import com.situation.contracts.common.v1.EventMetadata;
import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LoggingTelemetryEventProcessorTest {

    private final TelemetryEventProcessor processor =
            new LoggingTelemetryEventProcessor();

    // PROC-001
    @Test
    void shouldProcessValidPositionEvent() {

        assertDoesNotThrow(
                () -> processor.process(createValidEvent())
        );
    }

    // PROC-002
    @Test
    void shouldRejectNullEvent() {

        var exception = assertThrows(
                TelemetryProcessingException.class,
                () -> processor.process(null)
        );

        assertEquals(
                "Telemetry event must not be null",
                exception.getMessage()
        );
    }

    // PROC-003
    @Test
    void shouldProcessZeroCoordinates() {

        var event = createValidEvent().toBuilder()
                .setLatitude(0.0)
                .setLongitude(0.0)
                .build();

        assertDoesNotThrow(
                () -> processor.process(event)
        );
    }

    // PROC-004
    @Test
    void shouldProcessEventWithAltitude() {

        var event = createValidEvent().toBuilder()
                .setAltitudeMeters(125.5)
                .build();

        assertDoesNotThrow(
                () -> processor.process(event)
        );
    }

    // PROC-005
    @Test
    void shouldAllowRepeatedEventProcessing() {

        var event = createValidEvent();

        assertDoesNotThrow(() -> {
            processor.process(event);
            processor.process(event);
            processor.process(event);
        });
    }

    // PROC-006
    @Test
    void shouldPreserveOriginalEvent() throws Exception {

        var event = createValidEvent();
        byte[] originalPayload = event.toByteArray();

        processor.process(event);

        assertArrayEquals(
                originalPayload,
                event.toByteArray()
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
