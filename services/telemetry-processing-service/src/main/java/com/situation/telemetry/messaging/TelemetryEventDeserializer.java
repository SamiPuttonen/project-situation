package com.situation.telemetry.messaging;

import com.google.protobuf.InvalidProtocolBufferException;
import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;

import org.springframework.stereotype.Component;

@Component
public final class TelemetryEventDeserializer {

    public static final String POSITION_SUBJECT =
            "situation.telemetry.mobileunit.position.v1";

    public MobileUnitPositionEvent deserialize(
            String subject,
            byte[] payload
    ) throws TelemetryDeserializationException {

        if (!POSITION_SUBJECT.equals(subject)) {
            throw new TelemetryDeserializationException(
                    "Unsupported telemetry subject: " + subject
            );
        }

        if (payload == null || payload.length == 0) {
            throw new TelemetryDeserializationException(
                    "Telemetry payload must not be empty"
            );
        }

        try {
            return MobileUnitPositionEvent.parseFrom(payload);

        } catch (InvalidProtocolBufferException exception) {
            throw new TelemetryDeserializationException(
                    "Failed to deserialize mobile unit position event",
                    exception
            );
        }
    }
}
