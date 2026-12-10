package com.situation.telemetry.validation;

import com.google.protobuf.Timestamp;
import com.situation.contracts.common.v1.EventMetadata;
import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public final class TelemetryEventValidator {

    private static final String POSITION_EVENT_TYPE =
            "telemetry.mobileunit.position";

    private static final int SUPPORTED_SCHEMA_VERSION = 1;

    private static final long MIN_TIMESTAMP_SECONDS =
            -62_135_596_800L;

    private static final long MAX_TIMESTAMP_SECONDS =
            253_402_300_799L;

    public void validate(MobileUnitPositionEvent event)
            throws TelemetryValidationException {

        if (event == null) {
            throw new TelemetryValidationException(
                    "Telemetry event must not be null"
            );
        }

        if (!event.hasMetadata()) {
            throw new TelemetryValidationException(
                    "Event metadata must be present"
            );
        }

        validateMetadata(event.getMetadata());

        requireNonBlank(
                event.getMobileUnitId(),
                "mobile_unit_id"
        );

        if (!event.hasLatitude()) {
            throw new TelemetryValidationException(
                    "Latitude must be present"
            );
        }

        if (!event.hasLongitude()) {
            throw new TelemetryValidationException(
                    "Longitude must be present"
            );
        }

        validateCoordinate(
                event.getLatitude(),
                -90.0,
                90.0,
                "latitude"
        );

        validateCoordinate(
                event.getLongitude(),
                -180.0,
                180.0,
                "longitude"
        );

        if (event.hasAltitudeMeters()
                && !Double.isFinite(event.getAltitudeMeters())) {

            throw new TelemetryValidationException(
                    "Altitude must be finite"
            );
        }
    }

    private void validateMetadata(EventMetadata metadata)
            throws TelemetryValidationException {

        validateUuid(
                metadata.getEventId(),
                "event_id"
        );

        if (!POSITION_EVENT_TYPE.equals(metadata.getEventType())) {
            throw new TelemetryValidationException(
                    "Unsupported event type: "
                            + metadata.getEventType()
            );
        }

        if (metadata.getSchemaVersion()
                != SUPPORTED_SCHEMA_VERSION) {

            throw new TelemetryValidationException(
                    "Unsupported schema version: "
                            + metadata.getSchemaVersion()
            );
        }

        if (!metadata.hasOccurredAt()) {
            throw new TelemetryValidationException(
                    "Event timestamp must be present"
            );
        }

        validateTimestamp(metadata.getOccurredAt());

        requireNonBlank(
                metadata.getSource(),
                "source"
        );

        if (metadata.hasCorrelationId()) {
            validateUuid(
                    metadata.getCorrelationId(),
                    "correlation_id"
            );
        }
    }

    private void validateTimestamp(Timestamp timestamp)
            throws TelemetryValidationException {

        long seconds = timestamp.getSeconds();
        int nanos = timestamp.getNanos();

        if (seconds < MIN_TIMESTAMP_SECONDS
                || seconds > MAX_TIMESTAMP_SECONDS
                || nanos < 0
                || nanos > 999_999_999) {

            throw new TelemetryValidationException(
                    "Invalid event timestamp"
            );
        }
    }

    private void validateCoordinate(
            double value,
            double minimum,
            double maximum,
            String fieldName
    ) throws TelemetryValidationException {

        if (!Double.isFinite(value)
                || value < minimum
                || value > maximum) {

            throw new TelemetryValidationException(
                    "Invalid coordinate: " + fieldName
            );
        }
    }

    private void validateUuid(
            String value,
            String fieldName
    ) throws TelemetryValidationException {

        requireNonBlank(value, fieldName);

        try {
            UUID uuid = UUID.fromString(value);

            if (!uuid.toString().equalsIgnoreCase(value)) {
                throw new IllegalArgumentException(
                        "Non-canonical UUID format"
                );
            }

        } catch (IllegalArgumentException exception) {
            throw new TelemetryValidationException(
                    "Invalid UUID: " + fieldName,
                    exception
            );
        }
    }

    private void requireNonBlank(
            String value,
            String fieldName
    ) throws TelemetryValidationException {

        if (value == null || value.isBlank()) {
            throw new TelemetryValidationException(
                    fieldName + " must not be blank"
            );
        }
    }
}
