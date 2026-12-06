package com.situation.telemetry.integration;

import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;
import com.situation.telemetry.messaging.JetStreamTelemetryConsumer;
import com.situation.telemetry.messaging.MessageHandlingResult;
import com.situation.telemetry.messaging.TelemetryEventDeserializer;
import com.situation.telemetry.messaging.TelemetryMessageHandler;
import com.situation.telemetry.processing.TelemetryEventProcessor;
import com.situation.telemetry.validation.TelemetryEventValidator;

import io.nats.client.Connection;
import io.nats.client.Message;
import io.nats.client.api.PublishAck;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TelemetryDurableConsumerRestartIT {

    private static final Duration STATE_TIMEOUT =
            Duration.ofSeconds(5);

    private static final Duration DELIVERY_TIMEOUT =
            Duration.ofSeconds(15);

    @Test
    @Timeout(60)
    void shouldPreserveAcknowledgedStateAcrossConsumerRestart()
            throws Exception {

        try (var fixture =
                     NatsIntegrationTestSupport.open()) {

            var eventA = fixture.createPositionEvent();
            var eventB = fixture.createPositionEvent();
            var eventC = fixture.createPositionEvent();

            assertNotEquals(
                    eventA.getMetadata().getEventId(),
                    eventB.getMetadata().getEventId()
            );

            assertNotEquals(
                    eventA.getMetadata().getEventId(),
                    eventC.getMetadata().getEventId()
            );

            assertNotEquals(
                    eventB.getMetadata().getEventId(),
                    eventC.getMetadata().getEventId()
            );

            PublishAck ackA = fixture.publish(eventA);
            PublishAck ackB = fixture.publish(eventB);
            PublishAck ackC = fixture.publish(eventC);

            assertTrue(ackA.getSeqno() < ackB.getSeqno());
            assertTrue(ackB.getSeqno() < ackC.getSeqno());

            assertFalse(ackA.isDuplicate());
            assertFalse(ackB.isDuplicate());
            assertFalse(ackC.isDuplicate());

            var processor =
                    mock(TelemetryEventProcessor.class);

            var handler = createHandler(processor);

            var originalInfo = fixture.consumerInfo();

            // First consumer connection.

            Connection firstConnection =
                    fixture.openConsumerConnection();

            try (firstConnection) {

                var consumer =
                        fixture.createConsumer(firstConnection);

                Message messageA = awaitMessage(consumer);

                assertDelivery(messageA, eventA, ackA, 1);

                assertEquals(
                        MessageHandlingResult.ACKNOWLEDGED,
                        handler.handle(messageA)
                );

                verify(processor, times(1)).process(eventA);

                var acknowledgedInfo =
                        fixture.awaitConsumerState(
                                info -> info.getAckFloor()
                                        .getStreamSequence()
                                        == ackA.getSeqno()
                                        && info.getNumAckPending() == 0,
                                STATE_TIMEOUT
                        );

                assertEquals(
                        1,
                        acknowledgedInfo.getAckFloor()
                                .getConsumerSequence()
                );

                assertEquals(
                        2,
                        acknowledgedInfo.getNumPending()
                );
            }

            assertEquals(
                    Connection.Status.CLOSED,
                    firstConnection.getStatus()
            );

            // Verify that closing the connection did not
            // remove the durable consumer or its ACK state.

            var disconnectedInfo = fixture.consumerInfo();

            assertEquals(
                    originalInfo.getName(),
                    disconnectedInfo.getName()
            );

            assertEquals(
                    originalInfo.getCreationTime(),
                    disconnectedInfo.getCreationTime()
            );

            assertEquals(
                    ackA.getSeqno(),
                    disconnectedInfo.getAckFloor()
                            .getStreamSequence()
            );

            assertEquals(
                    1,
                    disconnectedInfo.getAckFloor()
                            .getConsumerSequence()
            );

            assertEquals(
                    2,
                    disconnectedInfo.getNumPending()
            );

            // Establish a completely new connection.

            try (Connection secondConnection =
                         fixture.openConsumerConnection()) {

                assertNotSame(
                        firstConnection,
                        secondConnection
                );

                assertEquals(
                        Connection.Status.CONNECTED,
                        secondConnection.getStatus()
                );

                var consumer =
                        fixture.createConsumer(secondConnection);

                Message messageB = awaitMessage(consumer);

                assertDelivery(messageB, eventB, ackB, 1);

                assertEquals(
                        MessageHandlingResult.ACKNOWLEDGED,
                        handler.handle(messageB)
                );

                Message messageC = awaitMessage(consumer);

                assertDelivery(messageC, eventC, ackC, 1);

                assertEquals(
                        MessageHandlingResult.ACKNOWLEDGED,
                        handler.handle(messageC)
                );

                var finalInfo = fixture.awaitConsumerState(
                        info -> info.getAckFloor()
                                .getStreamSequence()
                                == ackC.getSeqno()
                                && info.getNumAckPending() == 0,
                        STATE_TIMEOUT
                );

                assertAll(
                        () -> assertEquals(
                                3,
                                finalInfo.getDelivered()
                                        .getConsumerSequence()
                        ),
                        () -> assertEquals(
                                3,
                                finalInfo.getAckFloor()
                                        .getConsumerSequence()
                        ),
                        () -> assertEquals(
                                0,
                                finalInfo.getNumPending()
                        ),
                        () -> assertEquals(
                                0,
                                finalInfo.getNumAckPending()
                        ),
                        () -> assertEquals(
                                0,
                                finalInfo.getRedelivered()
                        )
                );

                assertTrue(
                        consumer.fetch().isEmpty(),
                        "No previously acknowledged event "
                                + "should be delivered again"
                );
            }

            var inOrder = inOrder(processor);

            inOrder.verify(processor).process(eventA);
            inOrder.verify(processor).process(eventB);
            inOrder.verify(processor).process(eventC);

            verifyNoMoreInteractions(processor);

            System.out.printf(
                    "Durable ACK state verified: "
                            + "consumer=%s, "
                            + "connections=2, "
                            + "events=3, "
                            + "processingAttempts=3, "
                            + "finalAckFloor=%d%n",
                    fixture.consumerName(),
                    ackC.getSeqno()
            );
        }
    }

    @Test
    @Timeout(30)
    void shouldRedeliverUnacknowledgedEventAfterConsumerRestart()
            throws Exception {

        Duration ackWait = Duration.ofSeconds(5);

        try (var fixture =
                     NatsIntegrationTestSupport.open(ackWait)) {

            var event = fixture.createPositionEvent();

            PublishAck publishAck = fixture.publish(event);

            assertFalse(publishAck.isDuplicate());

            var processor =
                    mock(TelemetryEventProcessor.class);

            var handler = createHandler(processor);

            var originalInfo = fixture.consumerInfo();

            Connection firstConnection =
                    fixture.openConsumerConnection();

            long firstDeliveryAt;

            try (firstConnection) {

                var consumer =
                        fixture.createConsumer(firstConnection);

                Message firstMessage = awaitMessage(consumer);

                firstDeliveryAt = System.nanoTime();

                assertDelivery(
                        firstMessage,
                        event,
                        publishAck,
                        1
                );

                // Leave the message unacknowledged.

                fixture.awaitConsumerState(
                        info -> info.getNumAckPending() == 1
                                && info.getAckFloor()
                                        .getConsumerSequence() == 0,
                        STATE_TIMEOUT
                );

                verifyNoInteractions(processor);
            }

            assertEquals(
                    Connection.Status.CLOSED,
                    firstConnection.getStatus()
            );

            // The durable consumer and its pending message
            // must survive the connection closure.

            var disconnectedInfo = fixture.consumerInfo();

            assertEquals(
                    originalInfo.getName(),
                    disconnectedInfo.getName()
            );

            assertEquals(
                    originalInfo.getCreationTime(),
                    disconnectedInfo.getCreationTime()
            );

            assertEquals(
                    0,
                    disconnectedInfo.getAckFloor()
                            .getConsumerSequence()
            );

            assertEquals(
                    1,
                    disconnectedInfo.getNumAckPending()
            );

            try (Connection secondConnection =
                         fixture.openConsumerConnection()) {

                assertNotSame(
                        firstConnection,
                        secondConnection
                );

                var consumer =
                        fixture.createConsumer(secondConnection);

                Message redeliveredMessage =
                        awaitMessage(consumer);

                Duration redeliveryDelay = Duration.ofNanos(
                        System.nanoTime() - firstDeliveryAt
                );

                assertDelivery(
                        redeliveredMessage,
                        event,
                        publishAck,
                        2
                );

                verifyNoInteractions(processor);

                assertEquals(
                        MessageHandlingResult.ACKNOWLEDGED,
                        handler.handle(redeliveredMessage)
                );

                verify(processor, times(1)).process(event);

                var finalInfo = fixture.awaitConsumerState(
                        info -> info.getAckFloor()
                                .getStreamSequence()
                                == publishAck.getSeqno()
                                && info.getNumAckPending() == 0,
                        STATE_TIMEOUT
                );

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
                                0,
                                finalInfo.getNumAckPending()
                        ),
                        () -> assertEquals(
                                0,
                                finalInfo.getNumPending()
                        )
                );

                Thread.sleep(
                        ackWait.plusSeconds(1).toMillis()
                );

                assertTrue(
                        consumer.fetch().isEmpty(),
                        "Acknowledged event must not "
                                + "be delivered again"
                );

                verifyNoMoreInteractions(processor);

                System.out.printf(
                        "Durable pending state verified: "
                                + "consumer=%s, "
                                + "streamSequence=%d, "
                                + "connections=2, "
                                + "deliveries=2, "
                                + "processingAttempts=1, "
                                + "redeliveryDelay=%d ms%n",
                        fixture.consumerName(),
                        publishAck.getSeqno(),
                        redeliveryDelay.toMillis()
                );
            }
        }
    }

    private static TelemetryMessageHandler createHandler(
            TelemetryEventProcessor processor
    ) {

        return new TelemetryMessageHandler(
                new TelemetryEventDeserializer(),
                new TelemetryEventValidator(),
                processor
        );
    }

    private static Message awaitMessage(
            JetStreamTelemetryConsumer consumer
    ) throws Exception {

        long deadline = System.nanoTime()
                + DELIVERY_TIMEOUT.toNanos();

        while (System.nanoTime() < deadline) {

            List<Message> batch = consumer.fetch();

            if (!batch.isEmpty()) {

                assertEquals(1, batch.size());

                return batch.getFirst();
            }
        }

        throw new AssertionError(
                "Expected message was not delivered within "
                        + DELIVERY_TIMEOUT
        );
    }

    private static void assertDelivery(
            Message message,
            MobileUnitPositionEvent expectedEvent,
            PublishAck publishAck,
            long expectedDeliveryCount
    ) throws Exception {

        assertEquals(
                NatsIntegrationTestSupport.POSITION_SUBJECT,
                message.getSubject()
        );

        assertEquals(
                publishAck.getSeqno(),
                message.metaData().streamSequence()
        );

        assertEquals(
                expectedDeliveryCount,
                message.metaData().deliveredCount()
        );

        assertArrayEquals(
                expectedEvent.toByteArray(),
                message.getData()
        );

        var deserializer =
                new TelemetryEventDeserializer();

        var actualEvent = deserializer.deserialize(
                message.getSubject(),
                message.getData()
        );

        assertEquals(expectedEvent, actualEvent);

        assertEquals(
                expectedEvent.getMetadata().getEventId(),
                actualEvent.getMetadata().getEventId()
        );
    }
}
