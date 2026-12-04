package com.situation.simulator.mobileunit.messaging;

import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;

public interface TelemetryPublisher {

    PublishResult publish(MobileUnitPositionEvent event)
            throws TelemetryPublishException;
}