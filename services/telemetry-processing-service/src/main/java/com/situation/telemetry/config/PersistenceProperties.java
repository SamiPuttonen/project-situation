package com.situation.telemetry.config;

import java.time.Duration;

public record PersistenceProperties(
        String url,
        String username,
        String password,
        int maximumPoolSize,
        int minimumIdle,
        Duration connectionTimeout,
        Duration validationTimeout,
        Duration transactionTimeout,
        Duration jdbcConnectTimeout,
        Duration jdbcSocketTimeout,
        Duration jdbcCancelSignalTimeout
) {

    public PersistenceProperties {
        requireNonBlank(url, "Database URL");
        requireNonBlank(username, "Database username");
        requireNonBlank(password, "Database password");

        if (!url.startsWith("jdbc:postgresql:")) {
            throw new IllegalArgumentException(
                    "Database URL must use PostgreSQL JDBC"
            );
        }

        if (url.contains("?")) {
            throw new IllegalArgumentException(
                    "Database URL must not contain query parameters"
            );
        }

        if (maximumPoolSize < 1) {
            throw new IllegalArgumentException(
                    "Maximum pool size must be at least 1"
            );
        }

        if (minimumIdle < 0 || minimumIdle > maximumPoolSize) {
            throw new IllegalArgumentException(
                    "Minimum idle must be between 0 and maximum pool size"
            );
        }

        validatePoolTimeout(
                connectionTimeout,
                "Connection timeout"
        );

        validatePoolTimeout(
                validationTimeout,
                "Validation timeout"
        );

        if (validationTimeout.compareTo(connectionTimeout) >= 0) {
            throw new IllegalArgumentException(
                    "Validation timeout must be less than connection timeout"
            );
        }

        validateSecondsTimeout(
                transactionTimeout,
                "Transaction timeout"
        );

        validateSecondsTimeout(
                jdbcConnectTimeout,
                "JDBC connect timeout"
        );

        validateSecondsTimeout(
                jdbcSocketTimeout,
                "JDBC socket timeout"
        );

        validateSecondsTimeout(
                jdbcCancelSignalTimeout,
                "JDBC cancel signal timeout"
        );
    }

    private static void validateSecondsTimeout(
            Duration value,
            String name
    ) {
        if (value == null
                || value.getSeconds() < 1
                || value.getSeconds() > Integer.MAX_VALUE
                || value.getNano() != 0) {

            throw new IllegalArgumentException(
                    name
                            + " must be a positive whole number of seconds"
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

    private static void validatePoolTimeout(
            Duration value,
            String name
    ) {
        if (value == null
                || value.compareTo(Duration.ofMillis(250)) < 0
                || value.compareTo(
                        Duration.ofMillis(Long.MAX_VALUE)
                ) > 0) {

            throw new IllegalArgumentException(
                    name + " must be between 250 ms and Long.MAX_VALUE ms"
            );
        }

        if (value.getNano() % 1_000_000 != 0) {
            throw new IllegalArgumentException(
                    name + " must use whole milliseconds"
            );
        }
    }

    @Override
    public String toString() {
        return "PersistenceProperties[configuration redacted]";
    }
}
