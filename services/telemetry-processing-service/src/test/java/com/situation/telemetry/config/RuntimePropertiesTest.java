package com.situation.telemetry.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class RuntimePropertiesTest {

    private static final Duration FAILURE_BACKOFF =
            Duration.ofSeconds(2);

    private static final Duration SHUTDOWN_TIMEOUT =
            Duration.ofSeconds(15);

    @Test
    void shouldAcceptValidConfiguration() {

        RuntimeProperties properties = new RuntimeProperties(
                false,
                FAILURE_BACKOFF,
                SHUTDOWN_TIMEOUT
        );

        assertAll(
                () -> assertFalse(properties.autoStartup()),
                () -> assertEquals(
                        FAILURE_BACKOFF, properties.failureBackoff()),
                () -> assertEquals(
                        SHUTDOWN_TIMEOUT, properties.shutdownTimeout())
        );
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldAcceptBothAutoStartupValues(boolean value) {

        RuntimeProperties properties = new RuntimeProperties(
                value,
                FAILURE_BACKOFF,
                SHUTDOWN_TIMEOUT
        );

        assertEquals(value, properties.autoStartup());
    }

    @ParameterizedTest
    @MethodSource("validDurations")
    void shouldAcceptValidFailureBackoff(Duration value) {

        RuntimeProperties properties = new RuntimeProperties(
                false,
                value,
                SHUTDOWN_TIMEOUT
        );

        assertEquals(value, properties.failureBackoff());
    }

    @ParameterizedTest
    @MethodSource("validDurations")
    void shouldAcceptValidShutdownTimeout(Duration value) {

        RuntimeProperties properties = new RuntimeProperties(
                false,
                FAILURE_BACKOFF,
                value
        );

        assertEquals(value, properties.shutdownTimeout());
    }

    @ParameterizedTest
    @MethodSource("invalidDurations")
    void shouldRejectInvalidFailureBackoff(Duration value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new RuntimeProperties(
                        false,
                        value,
                        SHUTDOWN_TIMEOUT)
        );

        assertEquals(
                "Failure backoff must be at least 1 millisecond",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @MethodSource("invalidDurations")
    void shouldRejectInvalidShutdownTimeout(Duration value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new RuntimeProperties(
                        false,
                        FAILURE_BACKOFF,
                        value)
        );

        assertEquals(
                "Shutdown timeout must be at least 1 millisecond",
                exception.getMessage()
        );
    }

    private static Stream<Duration> validDurations() {

        return Stream.of(
                Duration.ofMillis(1),
                Duration.ofNanos(1_000_001),
                Duration.ofMillis(100),
                Duration.ofSeconds(2),
                Duration.ofSeconds(15)
        );
    }

    private static Stream<Duration> invalidDurations() {

        return Stream.of(
                null,
                Duration.ofSeconds(-1),
                Duration.ofNanos(-1),
                Duration.ZERO,
                Duration.ofNanos(1),
                Duration.ofNanos(999_999)
        );
    }
}
