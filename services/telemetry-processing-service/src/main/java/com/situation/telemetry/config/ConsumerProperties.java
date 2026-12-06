package com.situation.telemetry.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "situation.consumer")
public record ConsumerProperties(
        int batchSize,
        Duration fetchTimeout
) {

    public ConsumerProperties {
        if (batchSize < 1 || batchSize > 1000) {
            throw new IllegalArgumentException(
                    "Consumer batch size must be between 1 and 1000"
            );
        }

        if (fetchTimeout == null
                || fetchTimeout.compareTo(Duration.ofMillis(1)) < 0) {
            throw new IllegalArgumentException(
                    "Consumer fetch timeout must be at least 1 ms"
            );
        }
    }
}
