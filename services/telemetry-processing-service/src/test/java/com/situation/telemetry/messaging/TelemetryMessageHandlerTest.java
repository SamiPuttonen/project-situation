package com.situation.telemetry.messaging;

import com.google.protobuf.Timestamp;
import com.situation.contracts.common.v1.EventMetadata;
import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;
import com.situation.telemetry.processing.TelemetryEventProcessor;
import com.situation.telemetry.processing.TelemetryProcessingException;
import com.situation.telemetry.validation.TelemetryEventValidator;

import io.nats.client.Message;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TelemetryMessageHandlerTest {

    private static final String POSITION_SUBJECT =
            TelemetryEventDeserializer.POSITION_SUBJECT;

    private static final Duration RETRY_DELAY =
            Duration.ofSeconds(5);

    private TelemetryEventProcessor processor;
    private TelemetryMessageHandler handler;

    @BeforeEach
    void setUp() {

        processor = mock(TelemetryEventProcessor.class);

        handler = new TelemetryMessageHandler(
                new TelemetryEventDeserializer(),
                new TelemetryEventValidator(),
                processor
        );
    }

    // HAND-001
    @Test
    void shouldAcknowledgeSuccessfullyProcessedEvent()
            throws Exception {

        var event = createValidEvent();
        var message = createMessage(event);

        var result = handler.handle(message);

        assertEquals(
                MessageHandlingResult.ACKNOWLEDGED,
                result
        );

        verify(processor).process(event);
        verify(message).ack();
        verify(message, never()).term();
        verify(message, never()).nakWithDelay(any(Duration.class));
    }

    // HAND-002
    @Test
    void shouldProcessEventBeforeAcknowledgment()
            throws Exception {

        var event = createValidEvent();
        var message = createMessage(event);

        handler.handle(message);

        InOrder order = inOrder(processor, message);

        order.verify(processor).process(event);
        order.verify(message).ack();
    }

    // HAND-003
    @Test
    void shouldTerminateUnsupportedSubject() {

        var message = createMessage(
                "situation.telemetry.sensor.temperature.v1",
                createValidEvent().toByteArray()
        );

        assertTerminated(message);
    }

    // HAND-004
    @Test
    void shouldTerminateMalformedPayload() {

        byte[] malformedPayload = {
                0x0A, 0x05, 0x01
        };

        var message = createMessage(
                POSITION_SUBJECT,
                malformedPayload
        );

        assertTerminated(message);
    }

    // HAND-005
    @Test
    void shouldTerminateEmptyPayload() {

        var message = createMessage(
                POSITION_SUBJECT,
                new byte[0]
        );

        assertTerminated(message);
    }

    // HAND-006
    @Test
    void shouldTerminateEventWithoutMetadata() {

        var event = createValidEvent().toBuilder()
                .clearMetadata()
                .build();

        assertTerminated(createMessage(event));
    }

    // HAND-007
    @Test
    void shouldTerminateInvalidCoordinates() {

        var event = createValidEvent().toBuilder()
                .setLatitude(95.0)
                .build();

        assertTerminated(createMessage(event));
    }

    // HAND-008
    @Test
    void shouldRequestRetryAfterProcessingFailure()
            throws Exception {

        var event = createValidEvent();
        var message = createMessage(event);

        doThrow(new TelemetryProcessingException(
                "Simulated processing failure"
        )).when(processor).process(event);

        assertRetryRequested(message);

        verify(processor).process(event);
    }

    // HAND-009
    @Test
    void shouldRequestRetryAfterUnexpectedFailure()
            throws Exception {

        var event = createValidEvent();
        var message = createMessage(event);

        doThrow(new IllegalStateException(
                "Simulated unexpected failure"
        )).when(processor).process(event);

        assertRetryRequested(message);

        verify(processor).process(event);
    }

    // HAND-010
    @Test
    void shouldRejectNullMessage() {

        assertThrows(
                NullPointerException.class,
                () -> handler.handle(null)
        );

        verifyNoInteractions(processor);
    }

    // HAND-011
    @Test
    void shouldPropagateAcknowledgmentFailure()
            throws Exception {

        var event = createValidEvent();
        var message = createMessage(event);

        var failure = new IllegalStateException(
                "Simulated ACK failure"
        );

        doThrow(failure).when(message).ack();

        var exception = assertThrows(
                IllegalStateException.class,
                () -> handler.handle(message)
        );

        assertSame(failure, exception);

        verify(processor).process(event);
        verify(message).ack();
        verify(message, never()).term();
        verify(message, never()).nakWithDelay(any(Duration.class));
    }

    // HAND-012
    @Test
    void shouldPropagateTerminationFailure() {

        var message = createMessage(
                POSITION_SUBJECT,
                new byte[0]
        );

        var failure = new IllegalStateException(
                "Simulated TERM failure"
        );

        doThrow(failure).when(message).term();

        var exception = assertThrows(
                IllegalStateException.class,
                () -> handler.handle(message)
        );

        assertSame(failure, exception);

        verify(message).term();
        verify(message, never()).ack();
        verify(message, never()).nakWithDelay(any(Duration.class));
        verifyNoInteractions(processor);
    }

    // HAND-013
    @Test
    void shouldPropagateNegativeAcknowledgmentFailure()
            throws Exception {

        var event = createValidEvent();
        var message = createMessage(event);

        doThrow(new TelemetryProcessingException(
                "Simulated processing failure"
        )).when(processor).process(event);

        var failure = new IllegalStateException(
                "Simulated NAK failure"
        );

        doThrow(failure)
                .when(message)
                .nakWithDelay(RETRY_DELAY);

        var exception = assertThrows(
                IllegalStateException.class,
                () -> handler.handle(message)
        );

        assertSame(failure, exception);

        verify(processor).process(event);
        verify(message).nakWithDelay(RETRY_DELAY);
        verify(message, never()).ack();
        verify(message, never()).term();
    }

    private void assertTerminated(Message message) {

        var result = handler.handle(message);

        assertEquals(
                MessageHandlingResult.TERMINATED,
                result
        );

        verify(message).term();
        verify(message, never()).ack();
        verify(message, never()).nakWithDelay(any(Duration.class));

        verifyNoInteractions(processor);
    }

    private void assertRetryRequested(Message message) {

        var result = handler.handle(message);

        assertEquals(
                MessageHandlingResult.RETRY_REQUESTED,
                result
        );

        verify(message).nakWithDelay(RETRY_DELAY);
        verify(message, never()).ack();
        verify(message, never()).term();
    }

    private Message createMessage(
            MobileUnitPositionEvent event
    ) {

        return createMessage(
                POSITION_SUBJECT,
                event.toByteArray()
        );
    }

    private Message createMessage(
            String subject,
            byte[] payload
    ) {

        Message message = mock(Message.class);

        when(message.getSubject()).thenReturn(subject);
        when(message.getData()).thenReturn(payload);

        return message;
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
