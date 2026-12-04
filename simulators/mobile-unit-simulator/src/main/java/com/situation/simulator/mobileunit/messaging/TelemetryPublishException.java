package com.situation.simulator.mobileunit.messaging;

public final class TelemetryPublishException
        extends Exception {

    public TelemetryPublishException(
            String message,
            Throwable cause) {

        super(message, cause);
    }
}