package com.situation.telemetry.integration;

import com.situation.telemetry.messaging.MessageHandlingResult;
import com.situation.telemetry.messaging.TelemetryEventDeserializer;
import com.situation.telemetry.messaging.TelemetryMessageHandler;
import com.situation.telemetry.processing.TelemetryEventProcessor;
import com.situation.telemetry.validation.TelemetryEventValidator;

import io.nats.client.Message;
import io.nats.client.api.PublishAck;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Timeout(20)
class TelemetryInvalidEventIT {

    private static final Duration ACK_WAIT =
            Duration.ofSeconds(2);

    private static final Duration STATE_TIMEOUT =
            Duration.ofSeconds(5);

    private static final Duration REDELIVERY_WAIT =
            Duration.ofSeconds(3);

    @Test
    void shouldTerminateMalformedProtobufPayload()
            throws Exception {

        try (var fixture =
                     NatsIntegrationTestSupport.open(ACK_WAIT)) {

            var consumer = fixture.createConsumer();

            byte[] malformedPayload = {
                    (byte) 0x80
            };

            PublishAck publishAck =
                    fixture.publishRaw(malformedPayload);

            assertTerminated(
                    fixture,
                    consumer,
                    publishAck
            );
        }
    }

    @Test
    void shouldTerminateEventWithoutMetadata()
            throws Exception {

        try (var fixture =
                     NatsIntegrationTestSupport.open(ACK_WAIT)) {

            var consumer = fixture.createConsumer();

            var invalidEvent = fixture.createPositionEvent()
                    .toBuilder()
                    .clearMetadata()
                    .build();

            PublishAck publishAck = fixture.publishRaw(
                    invalidEvent.toByteArray()
            );

            assertTerminated(
                    fixture,
                    consumer,
                    publishAck
            );
        }
    }

    @Test
    void shouldTerminateEventWithInvalidCoordinates()
            throws Exception {

        try (var fixture =
                     NatsIntegrationTestSupport.open(ACK_WAIT)) {

            var consumer = fixture.createConsumer();

            var invalidEvent = fixture.createPositionEvent()
                    .toBuilder()
                    .setLatitude(100.0)
                    .build();

            PublishAck publishAck =
                    fixture.publish(invalidEvent);

            assertTerminated(
                    fixture,
                    consumer,
                    publishAck
            );
        }
    }

    @Test
    void shouldTerminateEventWithUnsupportedSchemaVersion()
            throws Exception {

        try (var fixture =
                     NatsIntegrationTestSupport.open(ACK_WAIT)) {

            var consumer = fixture.createConsumer();

            var validEvent = fixture.createPositionEvent();

            var invalidMetadata = validEvent.getMetadata()
                    .toBuilder()
                    .setSchemaVersion(999)
                    .build();

            var invalidEvent = validEvent.toBuilder()
                    .setMetadata(invalidMetadata)
                    .build();

            PublishAck publishAck =
                    fixture.publish(invalidEvent);

            assertTerminated(
                    fixture,
                    consumer,
                    publishAck
            );
        }
    }

    private void assertTerminated(
            NatsIntegrationTestSupport fixture,
            com.situation.telemetry.messaging
                    .JetStreamTelemetryConsumer consumer,
            PublishAck publishAck
    ) throws Exception {

        assertNotNull(publishAck);

        assertEquals(
                NatsIntegrationTestSupport.STREAM,
                publishAck.getStream()
        );

        assertTrue(publishAck.getSeqno() > 0);
        assertFalse(publishAck.isDuplicate());

        // Real deserialization and validation components

        var deserializer =
                new TelemetryEventDeserializer();

        var validator =
                new TelemetryEventValidator();

        // Invalid events must never reach the processor

        var processor = mock(
                TelemetryEventProcessor.class
        );

        var handler = new TelemetryMessageHandler(
                deserializer,
                validator,
                processor
        );

        // Fetch the invalid message

        List<Message> messages = consumer.fetch();

        assertEquals(1, messages.size());

        Message message = messages.getFirst();

        assertEquals(
                NatsIntegrationTestSupport.POSITION_SUBJECT,
                message.getSubject()
        );

        // Process the invalid message

        MessageHandlingResult result =
                handler.handle(message);

        assertEquals(
                MessageHandlingResult.TERMINATED,
                result
        );

        verifyNoInteractions(processor);

        // Verify broker-side settlement

        var settledInfo = fixture.awaitConsumerState(
                info ->
                        info.getAckFloor()
                                .getStreamSequence()
                                == publishAck.getSeqno()
                        && info.getNumAckPending() == 0,
                STATE_TIMEOUT
        );

        assertEquals(
                0,
                settledInfo.getNumPending()
        );

        assertEquals(
                0,
                settledInfo.getRedelivered()
        );

        // Wait beyond the configured acknowledgment timeout

        Thread.sleep(REDELIVERY_WAIT.toMillis());

        // Verify that the message is not delivered again

        List<Message> redeliveredMessages =
                consumer.fetch();

        assertTrue(
                redeliveredMessages.isEmpty(),
                "Terminated message must not be redelivered"
        );

        var finalInfo = fixture.consumerInfo();

        assertAll(
                () -> assertEquals(
                        publishAck.getSeqno(),
                        finalInfo.getAckFloor()
                                .getStreamSequence()
                ),
                () -> assertEquals(
                        1,
                        finalInfo.getDelivered()
                                .getConsumerSequence()
                ),
                () -> assertEquals(
                        0,
                        finalInfo.getNumAckPending()
                ),
                () -> assertEquals(
                        0,
                        finalInfo.getRedelivered()
                ),
                () -> assertEquals(
                        0,
                        finalInfo.getNumPending()
                )
        );

        verifyNoInteractions(processor);
    }
}
