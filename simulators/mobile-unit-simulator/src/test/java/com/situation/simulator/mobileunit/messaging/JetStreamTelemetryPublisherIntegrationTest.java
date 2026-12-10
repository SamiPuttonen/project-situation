package com.situation.simulator.mobileunit.messaging;

import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;
import com.situation.simulator.mobileunit.domain.MobileUnit;
import com.situation.simulator.mobileunit.telemetry.TelemetryEventFactory;

import io.nats.client.Nats;
import io.nats.client.Options;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(
        named = "RUN_NATS_INTEGRATION_TESTS",
        matches = "true")
class JetStreamTelemetryPublisherIntegrationTest {

    private static final String STREAM = "TELEMETRY";

    private static final String SUBJECT =
            "situation.telemetry.mobileunit.position.v1";

    private static final String TEST_NATS_URL =
            "nats://127.0.0.1:14222";

    @Test
    void shouldPublishPersistAndDeduplicatePositionEvent()
            throws Exception {

        var options = new Options.Builder()
                .server(TEST_NATS_URL)
                .connectionName("producer-integration-test")
                .connectionTimeout(Duration.ofSeconds(5))
                .build();

        try (var connection = Nats.connect(options)) {

            var management =
                    connection.jetStreamManagement();

            var publisher =
                    new JetStreamTelemetryPublisher(
                            connection.jetStream());

            var eventFactory =
                    new TelemetryEventFactory(
                            "integration-test");

            var unit = new MobileUnit(
                    "UNIT-TEST-001",
                    62.2426,
                    25.7473,
                    90.0,
                    40.0);

            var event =
                    eventFactory.createPositionEvent(unit);

            long messagesBefore = management
                    .getStreamInfo(STREAM)
                    .getStreamState()
                    .getMsgCount();

            // PUB-IT-001: Publish and verify acknowledgement.

            var firstResult = publisher.publish(event);

            assertEquals(STREAM, firstResult.stream());
            assertTrue(firstResult.sequence() > 0);
            assertFalse(firstResult.duplicate());

            // Read the stored message without consuming it.

            var storedMessage = management.getMessage(
                    STREAM, firstResult.sequence());

            // PUB-IT-002: Verify Protobuf payload.

            var decodedEvent =
                    MobileUnitPositionEvent.parseFrom(
                            storedMessage.getData());

            assertEquals(event, decodedEvent);

            // PUB-IT-003: Verify subject.

            assertEquals(
                    SUBJECT, storedMessage.getSubject());

            // PUB-IT-004 and PUB-IT-005: Verify headers.

            var headers = storedMessage.getHeaders();

            assertNotNull(headers);

            assertEquals(
                    "application/x-protobuf",
                    headers.getFirst("Content-Type"));

            assertEquals(
                    event.getMetadata().getEventId(),
                    headers.getFirst("Nats-Msg-Id"));

            // PUB-IT-006: Publish the same event again.

            var duplicateResult = publisher.publish(event);

            assertTrue(duplicateResult.duplicate());

            assertEquals(
                    firstResult.stream(),
                    duplicateResult.stream());

            assertEquals(
                    firstResult.sequence(),
                    duplicateResult.sequence());

            // PUB-IT-007: Verify that only one event was stored.

            long messagesAfter = management
                    .getStreamInfo(STREAM)
                    .getStreamState()
                    .getMsgCount();

            assertEquals(
                    messagesBefore + 1,
                    messagesAfter);
        }
    }
}