package com.situation.telemetry.monitoring;

import com.situation.telemetry.config.NatsProperties;

import io.nats.client.Connection;
import io.nats.client.JetStreamManagement;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("natsHealthIndicator")
public class NatsHealthIndicator implements HealthIndicator {

    private final Connection connection;
    private final JetStreamManagement jetStreamManagement;
    private final NatsProperties properties;

    public NatsHealthIndicator(
            Connection connection,
            JetStreamManagement jetStreamManagement,
            NatsProperties properties
    ) {
        this.connection = connection;
        this.jetStreamManagement = jetStreamManagement;
        this.properties = properties;
    }

    @Override
    public Health health() {

        Connection.Status status = connection.getStatus();

        if (status != Connection.Status.CONNECTED) {
            return Health.down()
                    .withDetail("connectionStatus", status.name())
                    .build();
        }

        try {
            jetStreamManagement.getStreamInfo(
                    properties.stream()
            );

            jetStreamManagement.getConsumerInfo(
                    properties.stream(),
                    properties.consumer()
            );

            return Health.up()
                    .withDetail("connectionStatus", status.name())
                    .withDetail("stream", properties.stream())
                    .withDetail("consumer", properties.consumer())
                    .build();

        } catch (Exception exception) {
            return Health.down()
                    .withDetail("connectionStatus", status.name())
                    .withDetail(
                            "error",
                            exception.getClass().getSimpleName()
                    )
                    .build();
        }
    }
}
