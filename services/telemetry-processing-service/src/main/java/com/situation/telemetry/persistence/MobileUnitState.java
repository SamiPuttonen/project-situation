package com.situation.telemetry.persistence;

import java.util.UUID;

/**
 * Immutable operational position state of a mobile unit.
 *
 * <p>Coordinates use WGS 84 (SRID 4326). Altitude is optional
 * and expressed in meters above mean sea level.
 *
 * <p>The original event timestamp is preserved as epoch seconds
 * and nanoseconds without loss of precision.
 */
public record MobileUnitState(
        String mobileUnitId,
        double latitude,
        double longitude,
        Double altitudeMeters,
        UUID lastPositionEventId,
        long lastPositionOccurredSeconds,
        int lastPositionOccurredNanos
) {

    private static final long MIN_OCCURRED_SECONDS = -62_135_596_800L;
    private static final long MAX_OCCURRED_SECONDS = 253_402_300_799L;
    private static final int MAX_OCCURRED_NANOS = 999_999_999;

    public MobileUnitState {

        if (mobileUnitId == null || mobileUnitId.isBlank()) {
            throw new IllegalArgumentException(
                    "Mobile unit ID must not be blank"
            );
        }

        if (mobileUnitId.indexOf('\0') >= 0) {
            throw new IllegalArgumentException(
                    "Mobile unit ID must not contain NUL characters"
            );
        }

        if (!Double.isFinite(latitude)
                || latitude < -90.0
                || latitude > 90.0) {
            throw new IllegalArgumentException(
                    "Latitude must be finite and between -90 and 90"
            );
        }

        if (!Double.isFinite(longitude)
                || longitude < -180.0
                || longitude > 180.0) {
            throw new IllegalArgumentException(
                    "Longitude must be finite and between -180 and 180"
            );
        }

        if (altitudeMeters != null
                && !Double.isFinite(altitudeMeters)) {
            throw new IllegalArgumentException(
                    "Altitude must be finite when present"
            );
        }

        if (lastPositionEventId == null) {
            throw new IllegalArgumentException(
                    "Last position event ID must not be null"
            );
        }

        if (lastPositionOccurredSeconds < MIN_OCCURRED_SECONDS
                || lastPositionOccurredSeconds > MAX_OCCURRED_SECONDS) {
            throw new IllegalArgumentException(
                    "Last position timestamp seconds are out of range"
            );
        }

        if (lastPositionOccurredNanos < 0
                || lastPositionOccurredNanos > MAX_OCCURRED_NANOS) {
            throw new IllegalArgumentException(
                    "Last position timestamp nanoseconds are out of range"
            );
        }
    }
}
