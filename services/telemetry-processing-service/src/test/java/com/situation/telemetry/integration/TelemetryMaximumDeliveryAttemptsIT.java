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

@Timeout(90)
class TelemetryMaximumDeliveryAttemptsIT {

    private static final int MAX_DELIVERIES = 5;

    private static final Duration ACK_WAIT =
            Duration.ofSeconds(30);

    private static final Duration REDELIVERY_TIMEOUT =
            Duration.ofSeconds(15);

    private static final Duration MIN_REDELIVERY_DELAY =
            Duration.ofMillis(4500);

    private static final Duration FINAL_OBSERVATION_PERIOD =
            Duration.ofSeconds(37);

    @Test
    void shouldStopRedeliveryAfterMaximumDeliveryAttempts()
            throws Exception {

        try (var fixture =
                     NatsIntegrationTestSupport.open(ACK_WAIT)) {

            var consumerInfo = fixture.consumerInfo();

            assertEquals(
                    MAX_DELIVERIES,
                    consumerInfo.getConsumerConfiguration()
                            .getMaxDeliver()
            );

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

            // Simulate a persistent processing failure.

            doThrow(new TelemetryProcessingException(
                    "Simulated persistent processing failure"
            )).when(processor).process(publishedEvent);

            // Publish exactly one valid event.

            PublishAck publishAck =
                    fixture.publish(publishedEvent);

            assertNotNull(publishAck);

            assertEquals(
                    NatsIntegrationTestSupport.STREAM,
                    publishAck.getStream()
            );

            assertTrue(publishAck.getSeqno() > 0);
            assertFalse(publishAck.isDuplicate());

            long previousRetryStartedAt = 0;

            // Verify every delivery attempt.

            for (int attempt = 1;
                 attempt <= MAX_DELIVERIES;
                 attempt++) {

                Message message = null;

                long deadline = System.nanoTime()
                        + REDELIVERY_TIMEOUT.toNanos();

                while (System.nanoTime() < deadline) {

                    List<Message> batch = consumer.fetch();

                    if (!batch.isEmpty()) {

                        assertEquals(1, batch.size());

                        message = batch.getFirst();

                        break;
                    }
                }

                assertNotNull(
                        message,
                        "Expected delivery attempt " + attempt
                );

                long deliveryReceivedAt = System.nanoTime();

                assertEquals(
                        NatsIntegrationTestSupport.POSITION_SUBJECT,
                        message.getSubject()
                );

                assertEquals(
                        publishAck.getSeqno(),
                        message.metaData().streamSequence()
                );

                assertEquals(
                        attempt,
                        message.metaData().deliveredCount()
                );

                assertArrayEquals(
                        publishedEvent.toByteArray(),
                        message.getData()
                );

                var receivedEvent = deserializer.deserialize(
                        message.getSubject(),
                        message.getData()
                );

                assertEquals(
                        publishedEvent,
                        receivedEvent
                );

                assertEquals(
                        publishedEvent.getMetadata().getEventId(),
                        receivedEvent.getMetadata().getEventId()
                );

                if (attempt > 1) {

                    Duration redeliveryDelay =
                            Duration.ofNanos(
                                    deliveryReceivedAt
                                            - previousRetryStartedAt
                            );

                    assertTrue(
                            redeliveryDelay.compareTo(
                                    MIN_REDELIVERY_DELAY
                            ) >= 0,
                            "Redelivery occurred too early: "
                                    + redeliveryDelay
                    );

                    assertTrue(
                            redeliveryDelay.compareTo(
                                    REDELIVERY_TIMEOUT
                            ) < 0,
                            "Redelivery occurred too late: "
                                    + redeliveryDelay
                    );

                    System.out.printf(
                            "Delivery attempt %d/%d: "
                                    + "streamSequence=%d, "
                                    + "redeliveryDelay=%d ms%n",
                            attempt,
                            MAX_DELIVERIES,
                            publishAck.getSeqno(),
                            redeliveryDelay.toMillis()
                    );

                } else {

                    System.out.printf(
                            "Delivery attempt %d/%d: "
                                    + "streamSequence=%d%n",
                            attempt,
                            MAX_DELIVERIES,
                            publishAck.getSeqno()
                    );
                }

                previousRetryStartedAt = System.nanoTime();

                MessageHandlingResult result =
                        handler.handle(message);

                assertEquals(
                        MessageHandlingResult.RETRY_REQUESTED,
                        result
                );

                verify(processor, times(attempt))
                        .process(publishedEvent);
            }

            // The processor must have been invoked exactly
            // MAX_DELIVERIES times.

            verify(processor, times(MAX_DELIVERIES))
                    .process(publishedEvent);

            verifyNoMoreInteractions(processor);

            // Continue requesting messages beyond both
            // the NAK delay and the configured ACK wait.
            // No sixth delivery must occur.

            long observationDeadline = System.nanoTime()
                    + FINAL_OBSERVATION_PERIOD.toNanos();

            while (System.nanoTime() < observationDeadline) {

                List<Message> batch = consumer.fetch();

                assertTrue(
                        batch.isEmpty(),
                        "Unexpected delivery after "
                                + "maximum delivery attempts"
                );
            }

            // Verify the final broker-side delivery state.

            var finalInfo = fixture.consumerInfo();

            assertEquals(
                    MAX_DELIVERIES,
                    finalInfo.getDelivered()
                            .getConsumerSequence()
            );

            assertEquals(
                    publishAck.getSeqno(),
                    finalInfo.getDelivered()
                            .getStreamSequence()
            );

            // MaxDeliver must not delete the original
            // message from the LimitsPolicy stream.

            var storedMessage =
                    fixture.management().getMessage(
                            NatsIntegrationTestSupport.STREAM,
                            publishAck.getSeqno()
                    );

            assertNotNull(storedMessage);

            assertArrayEquals(
                    publishedEvent.toByteArray(),
                    storedMessage.getData()
            );

            verifyNoMoreInteractions(processor);

            System.out.printf(
                    "Maximum delivery attempts verified: "
                            + "streamSequence=%d, "
                            + "deliveries=%d, "
                            + "processingAttempts=%d, "
                            + "observationPeriod=%d ms, "
                            + "originalMessageRetained=true%n",
                    publishAck.getSeqno(),
                    MAX_DELIVERIES,
                    MAX_DELIVERIES,
                    FINAL_OBSERVATION_PERIOD.toMillis()
            );
        }
    }
}
