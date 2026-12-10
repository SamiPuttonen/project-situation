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

@Timeout(30)
class TelemetryUnacknowledgedRedeliveryIT {

    private static final Duration ACK_WAIT =
            Duration.ofSeconds(5);

    private static final Duration STATE_TIMEOUT =
            Duration.ofSeconds(5);

    private static final Duration REDELIVERY_TIMEOUT =
            Duration.ofSeconds(15);

    private static final Duration MIN_REDELIVERY_DELAY =
            Duration.ofMillis(4500);

    @Test
    void shouldRedeliverUnacknowledgedTelemetryEvent()
            throws Exception {

        try (var fixture =
                     NatsIntegrationTestSupport.open(ACK_WAIT)) {

            var consumer = fixture.createConsumer();

            var deserializer =
                    new TelemetryEventDeserializer();

            var validator =
                    new TelemetryEventValidator();

            var processor =
                    mock(TelemetryEventProcessor.class);

            var handler = new TelemetryMessageHandler(
                    deserializer,
                    validator,
                    processor
            );

            var publishedEvent =
                    fixture.createPositionEvent();

            // Publish a valid telemetry event.

            PublishAck publishAck =
                    fixture.publish(publishedEvent);

            assertNotNull(publishAck);

            assertEquals(
                    NatsIntegrationTestSupport.STREAM,
                    publishAck.getStream()
            );

            assertTrue(publishAck.getSeqno() > 0);
            assertFalse(publishAck.isDuplicate());

            // Receive the first delivery.

            List<Message> firstBatch = consumer.fetch();

            long firstDeliveryAt = System.nanoTime();

            assertEquals(1, firstBatch.size());

            Message firstMessage = firstBatch.getFirst();

            assertEquals(
                    NatsIntegrationTestSupport.POSITION_SUBJECT,
                    firstMessage.getSubject()
            );

            assertArrayEquals(
                    publishedEvent.toByteArray(),
                    firstMessage.getData()
            );

            assertEquals(
                    publishAck.getSeqno(),
                    firstMessage.metaData().streamSequence()
            );

            assertEquals(
                    1,
                    firstMessage.metaData().deliveredCount()
            );

            // Intentionally leave the message unacknowledged.
            //
            // Do not invoke the message handler.
            // Do not send ACK, NAK, TERM or in-progress signals.

            verifyNoInteractions(processor);

            var pendingInfo = fixture.awaitConsumerState(
                    info -> info.getNumAckPending() == 1
                            && info.getAckFloor()
                                    .getConsumerSequence() == 0,
                    STATE_TIMEOUT
            );

            assertEquals(
                    1,
                    pendingInfo.getDelivered()
                            .getConsumerSequence()
            );

            // The message must not be redelivered
            // immediately.

            assertTrue(
                    consumer.fetch().isEmpty(),
                    "Message must not be redelivered "
                            + "before ACK wait expires"
            );

            // Wait for automatic broker-side redelivery.

            Message redeliveredMessage = null;

            long deadline = firstDeliveryAt
                    + REDELIVERY_TIMEOUT.toNanos();

            while (System.nanoTime() < deadline) {

                List<Message> batch = consumer.fetch();

                if (!batch.isEmpty()) {

                    assertEquals(1, batch.size());

                    redeliveredMessage = batch.getFirst();

                    break;
                }
            }

            assertNotNull(
                    redeliveredMessage,
                    "Expected automatic redelivery "
                            + "after ACK timeout"
            );

            Duration redeliveryDelay = Duration.ofNanos(
                    System.nanoTime() - firstDeliveryAt
            );

            assertTrue(
                    redeliveryDelay.compareTo(
                            MIN_REDELIVERY_DELAY
                    ) >= 0,
                    "Message was redelivered too early: "
                            + redeliveryDelay
            );

            assertTrue(
                    redeliveryDelay.compareTo(
                            REDELIVERY_TIMEOUT
                    ) < 0,
                    "Message was redelivered too late: "
                            + redeliveryDelay
            );

            // Verify that the original message was redelivered.

            assertEquals(
                    firstMessage.getSubject(),
                    redeliveredMessage.getSubject()
            );

            assertEquals(
                    publishAck.getSeqno(),
                    redeliveredMessage.metaData()
                            .streamSequence()
            );

            assertEquals(
                    2,
                    redeliveredMessage.metaData()
                            .deliveredCount()
            );

            assertArrayEquals(
                    firstMessage.getData(),
                    redeliveredMessage.getData()
            );

            var redeliveredEvent = deserializer.deserialize(
                    redeliveredMessage.getSubject(),
                    redeliveredMessage.getData()
            );

            assertEquals(
                    publishedEvent.getMetadata().getEventId(),
                    redeliveredEvent.getMetadata().getEventId()
            );

            assertEquals(
                    publishedEvent,
                    redeliveredEvent
            );

            // No business processing has occurred yet.

            verifyNoInteractions(processor);

            // Process and acknowledge the redelivered event.

            MessageHandlingResult result =
                    handler.handle(redeliveredMessage);

            assertEquals(
                    MessageHandlingResult.ACKNOWLEDGED,
                    result
            );

            verify(processor, times(1))
                    .process(publishedEvent);

            verifyNoMoreInteractions(processor);

            // Verify broker-side acknowledgment.

            var acknowledgedInfo =
                    fixture.awaitConsumerState(
                            info -> info.getAckFloor()
                                    .getStreamSequence()
                                    == publishAck.getSeqno()
                                    && info.getNumAckPending() == 0,
                            STATE_TIMEOUT
                    );

            assertAll(
                    () -> assertEquals(
                            2,
                            acknowledgedInfo.getAckFloor()
                                    .getConsumerSequence()
                    ),
                    () -> assertEquals(
                            2,
                            acknowledgedInfo.getDelivered()
                                    .getConsumerSequence()
                    ),
                    () -> assertEquals(
                            0,
                            acknowledgedInfo.getNumAckPending()
                    ),
                    () -> assertEquals(
                            0,
                            acknowledgedInfo.getNumPending()
                    )
            );

            // Observe for longer than one ACK wait period.

            Thread.sleep(ACK_WAIT.plusSeconds(1).toMillis());

            assertTrue(
                    consumer.fetch().isEmpty(),
                    "Acknowledged message must not "
                            + "be redelivered"
            );

            var finalInfo = fixture.consumerInfo();

            assertAll(
                    () -> assertEquals(
                            2,
                            finalInfo.getDelivered()
                                    .getConsumerSequence()
                    ),
                    () -> assertEquals(
                            2,
                            finalInfo.getAckFloor()
                                    .getConsumerSequence()
                    ),
                    () -> assertEquals(
                            publishAck.getSeqno(),
                            finalInfo.getAckFloor()
                                    .getStreamSequence()
                    ),
                    () -> assertEquals(
                            0,
                            finalInfo.getNumAckPending()
                    ),
                    () -> assertEquals(
                            0,
                            finalInfo.getNumPending()
                    )
            );

            verifyNoMoreInteractions(processor);

            System.out.printf(
                    "ACK timeout redelivery verified: "
                            + "streamSequence=%d, "
                            + "ackWait=%d ms, "
                            + "redeliveryDelay=%d ms, "
                            + "deliveries=2, "
                            + "processingAttempts=1%n",
                    publishAck.getSeqno(),
                    ACK_WAIT.toMillis(),
                    redeliveryDelay.toMillis()
            );
        }
    }
}
