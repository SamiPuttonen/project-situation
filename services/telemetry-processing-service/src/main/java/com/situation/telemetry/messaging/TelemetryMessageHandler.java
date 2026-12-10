package com.situation.telemetry.messaging;

import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;
import com.situation.telemetry.processing.TelemetryEventProcessor;
import com.situation.telemetry.processing.TelemetryProcessingException;
import com.situation.telemetry.validation.TelemetryEventValidator;
import com.situation.telemetry.validation.TelemetryValidationException;

import io.nats.client.Message;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Objects;

@Component
public final class TelemetryMessageHandler {

    private static final Logger log =
            LoggerFactory.getLogger(
                    TelemetryMessageHandler.class
            );

    private static final Duration RETRY_DELAY =
            Duration.ofSeconds(5);

    private final TelemetryEventDeserializer deserializer;
    private final TelemetryEventValidator validator;
    private final TelemetryEventProcessor processor;

    public TelemetryMessageHandler(
            TelemetryEventDeserializer deserializer,
            TelemetryEventValidator validator,
            TelemetryEventProcessor processor
    ) {
        this.deserializer = deserializer;
        this.validator = validator;
        this.processor = processor;
    }

    public MessageHandlingResult handle(Message message) {

        Objects.requireNonNull(
                message,
                "Message must not be null"
        );

        String subject = message.getSubject();

        try {

            MobileUnitPositionEvent event =
                    deserializer.deserialize(
                            subject,
                            message.getData()
                    );

            validator.validate(event);

            processor.process(event);

        } catch (TelemetryDeserializationException
                 | TelemetryValidationException exception) {

            log.warn(
                    "Terminating invalid telemetry message: "
                            + "subject={}, reason={}",
                    subject,
                    exception.getMessage()
            );

            message.term();

            return MessageHandlingResult.TERMINATED;

        } catch (TelemetryProcessingException exception) {

            log.warn(
                    "Telemetry processing failed: subject={}",
                    subject,
                    exception
            );

            message.nakWithDelay(RETRY_DELAY);

            return MessageHandlingResult.RETRY_REQUESTED;

        } catch (RuntimeException exception) {

            log.error(
                    "Unexpected telemetry processing failure: "
                            + "subject={}",
                    subject,
                    exception
            );

            message.nakWithDelay(RETRY_DELAY);

            return MessageHandlingResult.RETRY_REQUESTED;
        }

        message.ack();

        return MessageHandlingResult.ACKNOWLEDGED;
    }
}
