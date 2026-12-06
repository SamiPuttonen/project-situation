package com.situation.telemetry.validation;

public final class TelemetryValidationException
        extends Exception {

    public TelemetryValidationException(String message) {
        super(message);
    }

    public TelemetryValidationException(
            String message,
            Throwable cause
    ) {
        super(message, cause);
    }
}
