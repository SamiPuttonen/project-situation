package com.situation.telemetry.processing;

import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;

public interface TelemetryEventProcessor {

    void process(MobileUnitPositionEvent event)
            throws TelemetryProcessingException;
}
