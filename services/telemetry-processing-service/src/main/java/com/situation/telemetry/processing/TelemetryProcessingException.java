package com.situation.telemetry.processing;

public final class TelemetryProcessingException
        extends Exception {

    public TelemetryProcessingException(String message) {
        super(message);
    }

    public TelemetryProcessingException(
            String message,
            Throwable cause
    ) {
        super(message, cause);
    }
}
