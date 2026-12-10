package com.situation.telemetry.integration;

import com.situation.telemetry.messaging.MessageHandlingResult;
import com.situation.telemetry.messaging.TelemetryEventDeserializer;
import com.situation.telemetry.messaging.TelemetryMessageHandler;
import com.situation.telemetry.processing.TelemetryEventProcessor;
import com.situation.telemetry.processing.TelemetryProcessingException;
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
class TelemetryTransientFailureIT {

    private static final Duration STATE_TIMEOUT =
            Duration.ofSeconds(5);

    private static final Duration REDELIVERY_TIMEOUT =
            Duration.ofSeconds(15);

    private static final Duration MIN_REDELIVERY_DELAY =
            Duration.ofMillis(4500);

    @Test
    void shouldRedeliverEventAfterTransientProcessingFailure()
            throws Exception {

        try (var fixture = NatsIntegrationTestSupport.open()) {

            var consumer = fixture.createConsumer();

            var deserializer =
                    new TelemetryEventDeserializer();

            var validator =
                    new TelemetryEventValidator();

            var processor = mock(
                    TelemetryEventProcessor.class
            );

            var handler = new TelemetryMessageHandler(
                    deserializer,
                    validator,
                    processor
            );

            var publishedEvent =
                    fixture.createPositionEvent();

            // First processing attempt fails.
            // Second processing attempt succeeds.

            doThrow(new TelemetryProcessingException(
                    "Simulated transient processing failure"
            ))
                    .doNothing()
                    .when(processor)
                    .process(publishedEvent);

            // Publish a valid event.

            PublishAck publishAck =
                    fixture.publish(publishedEvent);

            assertNotNull(publishAck);

            assertEquals(
                    NatsIntegrationTestSupport.STREAM,
                    publishAck.getStream()
            );

            assertTrue(publishAck.getSeqno() > 0);
            assertFalse(publishAck.isDuplicate());

            // First delivery.

            List<Message> firstBatch = consumer.fetch();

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

            // First processing attempt must request a retry.

            long retryStartedAt = System.nanoTime();

            MessageHandlingResult firstResult =
                    handler.handle(firstMessage);

            assertEquals(
                    MessageHandlingResult.RETRY_REQUESTED,
                    firstResult
            );

            verify(processor, times(1))
                    .process(publishedEvent);

            // The broker must not consider the event
            // successfully acknowledged.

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

            // The delayed NAK must prevent immediate redelivery.

            List<Message> immediateBatch = consumer.fetch();

            assertTrue(
                    immediateBatch.isEmpty(),
                    "Message must not be redelivered immediately"
            );

            // Wait for the delayed redelivery.

            Message redeliveredMessage = null;

            long deadline = retryStartedAt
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
                    "Expected delayed message redelivery"
            );

            Duration redeliveryDelay = Duration.ofNanos(
                    System.nanoTime() - retryStartedAt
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

            // Verify that this is a redelivery of the
            // original event, not a newly published event.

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

            // Second processing attempt must succeed.

            MessageHandlingResult secondResult =
                    handler.handle(redeliveredMessage);

            assertEquals(
                    MessageHandlingResult.ACKNOWLEDGED,
                    secondResult
            );

            verify(processor, times(2))
                    .process(publishedEvent);

            verifyNoMoreInteractions(processor);

            // Verify final broker-side acknowledgment.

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

            // Verify that no additional message is delivered
            // during the final observation period.

            assertTrue(
                    consumer.fetch().isEmpty(),
                    "Acknowledged message must not be redelivered"
            );

            verifyNoMoreInteractions(processor);

            System.out.printf(
                    "Delayed NAK verified: streamSequence=%d, "
                            + "redeliveryDelay=%d ms, "
                            + "processingAttempts=2%n",
                    publishAck.getSeqno(),
                    redeliveryDelay.toMillis()
            );
        }
    }
}
