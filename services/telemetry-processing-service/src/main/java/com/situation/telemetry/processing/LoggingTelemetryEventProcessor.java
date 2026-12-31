package com.situation.telemetry.processing;

import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@ConditionalOnProperty(
        prefix = "situation.persistence",
        name = "enabled",
        havingValue = "false",
        matchIfMissing = true
)
public final class LoggingTelemetryEventProcessor
        implements TelemetryEventProcessor {

    private static final Logger log =
            LoggerFactory.getLogger(
                    LoggingTelemetryEventProcessor.class
            );

    @Override
    public void process(MobileUnitPositionEvent event)
            throws TelemetryProcessingException {

        if (event == null) {
            throw new TelemetryProcessingException(
                    "Telemetry event must not be null"
            );
        }

        var metadata = event.getMetadata();

        Instant occurredAt = Instant.ofEpochSecond(
                metadata.getOccurredAt().getSeconds(),
                metadata.getOccurredAt().getNanos()
        );

        log.debug(
                "Processed mobile unit position: "
                        + "eventId={}, "
                        + "mobileUnitId={}, "
                        + "latitude={}, "
                        + "longitude={}, "
                        + "occurredAt={}, "
                        + "source={}",
                metadata.getEventId(),
                event.getMobileUnitId(),
                event.getLatitude(),
                event.getLongitude(),
                occurredAt,
                metadata.getSource()
        );
    }
}
