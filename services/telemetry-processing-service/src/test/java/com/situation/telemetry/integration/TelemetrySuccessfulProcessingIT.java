package com.situation.telemetry.integration;

import com.situation.telemetry.messaging.MessageHandlingResult;
import com.situation.telemetry.messaging.TelemetryEventDeserializer;
import com.situation.telemetry.messaging.TelemetryMessageHandler;
import com.situation.telemetry.processing.LoggingTelemetryEventProcessor;
import com.situation.telemetry.validation.TelemetryEventValidator;

import io.nats.client.Message;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Timeout(30)
class TelemetrySuccessfulProcessingIT {

    @Test
    void shouldProcessValidTelemetryEventAndAcknowledgeMessage()
            throws Exception {

        try (var fixture = NatsIntegrationTestSupport.open()) {

            // Arrange

            assertNotNull(fixture.connection());

            assertEquals(
                    NatsIntegrationTestSupport.STREAM,
                    fixture.consumerInfo().getStreamName()
            );

            assertEquals(
                    fixture.consumerName(),
                    fixture.consumerInfo().getName()
            );

            var consumer = fixture.createConsumer();

            var deserializer =
                    new TelemetryEventDeserializer();

            var validator =
                    new TelemetryEventValidator();

            var processor = spy(
                    new LoggingTelemetryEventProcessor()
            );

            var handler = new TelemetryMessageHandler(
                    deserializer,
                    validator,
                    processor
            );

            var publishedEvent =
                    fixture.createPositionEvent();

            // Act: publish

            var publishAck = fixture.publish(publishedEvent);

            assertNotNull(publishAck);

            assertEquals(
                    NatsIntegrationTestSupport.STREAM,
                    publishAck.getStream()
            );

            assertTrue(publishAck.getSeqno() > 0);
            assertFalse(publishAck.isDuplicate());

            // Act: fetch

            List<Message> messages = consumer.fetch();

            assertEquals(1, messages.size());

            Message message = messages.getFirst();

            assertEquals(
                    NatsIntegrationTestSupport.POSITION_SUBJECT,
                    message.getSubject()
            );

            assertArrayEquals(
                    publishedEvent.toByteArray(),
                    message.getData()
            );

            // Verify deserialization and validation

            var receivedEvent = deserializer.deserialize(
                    message.getSubject(),
                    message.getData()
            );

            assertEquals(publishedEvent, receivedEvent);

            assertDoesNotThrow(
                    () -> validator.validate(receivedEvent)
            );

            // Act: process and acknowledge

            MessageHandlingResult result =
                    handler.handle(message);

            // Assert: application-level result

            assertEquals(
                    MessageHandlingResult.ACKNOWLEDGED,
                    result
            );

            verify(processor, times(1))
                    .process(publishedEvent);

            // Assert: broker-level acknowledgment

            var consumerInfo = fixture.awaitConsumerState(
                    info ->
                            info.getAckFloor()
                                    .getStreamSequence()
                                    == publishAck.getSeqno()
                            && info.getNumAckPending() == 0,
                    Duration.ofSeconds(5)
            );

            assertAll(
                    () -> assertEquals(
                            publishAck.getSeqno(),
                            consumerInfo.getAckFloor()
                                    .getStreamSequence()
                    ),
                    () -> assertEquals(
                            1,
                            consumerInfo.getAckFloor()
                                    .getConsumerSequence()
                    ),
                    () -> assertEquals(
                            0,
                            consumerInfo.getNumAckPending()
                    ),
                    () -> assertEquals(
                            0,
                            consumerInfo.getRedelivered()
                    ),
                    () -> assertEquals(
                            0,
                            consumerInfo.getNumPending()
                    )
            );
        }
    }
}
