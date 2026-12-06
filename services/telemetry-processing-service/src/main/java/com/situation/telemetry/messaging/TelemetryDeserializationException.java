package com.situation.telemetry.messaging;

public final class TelemetryDeserializationException
        extends Exception {

    public TelemetryDeserializationException(String message) {
        super(message);
    }

    public TelemetryDeserializationException(
            String message,
            Throwable cause
    ) {
        super(message, cause);
    }
}
