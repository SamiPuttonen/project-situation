package com.situation.telemetry.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "situation.runtime")
public record RuntimeProperties(
        boolean autoStartup,
        Duration failureBackoff,
        Duration shutdownTimeout
) {

    public RuntimeProperties {

        validateDuration(
                failureBackoff,
                "Failure backoff"
        );

        validateDuration(
                shutdownTimeout,
                "Shutdown timeout"
        );
    }

    private static void validateDuration(
            Duration duration,
            String propertyName
    ) {

        if (duration == null
                || duration.compareTo(
                        Duration.ofMillis(1)
                ) < 0) {

            throw new IllegalArgumentException(
                    propertyName
                            + " must be at least 1 millisecond"
            );
        }
    }
}
