package com.situation.telemetry.messaging;

import io.nats.client.Message;

import java.io.IOException;
import java.util.List;

public interface TelemetryConsumer {

    List<Message> fetch()
            throws IOException, InterruptedException;
}
