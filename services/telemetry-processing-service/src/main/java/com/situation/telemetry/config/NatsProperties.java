package com.situation.telemetry.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "situation.nats")
public record NatsProperties(
        String url,
        String connectionName,
        Duration connectionTimeout,
        Duration reconnectWait,
        int maxReconnects,
        String stream,
        String consumer
) {

    public NatsProperties {
        requireNonBlank(url, "NATS URL");
        requireNonBlank(connectionName, "Connection name");
        requireNonBlank(stream, "Stream");
        requireNonBlank(consumer, "Consumer");

        requirePositive(connectionTimeout, "Connection timeout");
        requirePositive(reconnectWait, "Reconnect wait");

        if (maxReconnects < -1) {
            throw new IllegalArgumentException(
                    "Maximum reconnects must be -1 or greater"
            );
        }
    }

    private static void requireNonBlank(
            String value,
            String name
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    name + " must not be blank"
            );
        }
    }

    private static void requirePositive(
            Duration value,
            String name
    ) {
        if (value == null
                || value.isZero()
                || value.isNegative()) {
            throw new IllegalArgumentException(
                    name + " must be positive"
            );
        }
    }
}
