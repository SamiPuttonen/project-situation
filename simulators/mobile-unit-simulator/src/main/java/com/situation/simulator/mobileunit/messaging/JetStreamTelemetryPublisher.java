package com.situation.simulator.mobileunit.messaging;

import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;

import io.nats.client.JetStream;
import io.nats.client.JetStreamApiException;
import io.nats.client.PublishOptions;
import io.nats.client.api.PublishAck;
import io.nats.client.impl.Headers;
import io.nats.client.impl.NatsMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Objects;

public final class JetStreamTelemetryPublisher
        implements TelemetryPublisher {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    JetStreamTelemetryPublisher.class);

    private static final String POSITION_SUBJECT =
            "situation.telemetry.mobileunit.position.v1";

    private static final String EXPECTED_STREAM =
            "TELEMETRY";

    private final JetStream jetStream;

    public JetStreamTelemetryPublisher(
            JetStream jetStream) {

        this.jetStream = Objects.requireNonNull(jetStream);
    }

    @Override
    public PublishResult publish(
            MobileUnitPositionEvent event)
            throws TelemetryPublishException {

        Objects.requireNonNull(event);

        validateEvent(event);

        String eventId =
                event.getMetadata().getEventId();

        byte[] payload = event.toByteArray();

        Headers headers = new Headers();

        headers.add(
                "Content-Type",
                "application/x-protobuf");

        var message = NatsMessage.builder()
                .subject(POSITION_SUBJECT)
                .headers(headers)
                .data(payload)
                .build();

        PublishOptions options = PublishOptions.builder()
                .expectedStream(EXPECTED_STREAM)
                .messageId(eventId)
                .build();

        try {

            PublishAck ack =
                    jetStream.publish(message, options);

            PublishResult result = new PublishResult(
                    ack.getStream(),
                    ack.getSeqno(),
                    ack.isDuplicate());

            LOGGER.debug(
                    "Published event: eventId={} unit={} "
                            + "stream={} sequence={} "
                            + "duplicate={} bytes={}",
                    eventId,
                    event.getMobileUnitId(),
                    result.stream(),
                    result.sequence(),
                    result.duplicate(),
                    payload.length);

            return result;

        } catch (IOException | JetStreamApiException e) {

            throw new TelemetryPublishException(
                    "Failed to publish telemetry event: "
                            + eventId,
                    e);
        }
    }

    private static void validateEvent(
            MobileUnitPositionEvent event) {

        if (!event.hasMetadata()
                || event.getMetadata().getEventId().isBlank()) {

            throw new IllegalArgumentException(
                    "Event metadata and event ID are required");
        }

        if (event.getMobileUnitId().isBlank()) {

            throw new IllegalArgumentException(
                    "Mobile unit ID is required");
        }

        if (!event.hasLatitude()
                || !event.hasLongitude()) {

            throw new IllegalArgumentException(
                    "Position coordinates are required");
        }

        if (!Double.isFinite(event.getLatitude())
                || event.getLatitude() < -90.0
                || event.getLatitude() > 90.0
                || !Double.isFinite(event.getLongitude())
                || event.getLongitude() < -180.0
                || event.getLongitude() > 180.0) {

            throw new IllegalArgumentException(
                    "Invalid position coordinates");
        }
    }
}