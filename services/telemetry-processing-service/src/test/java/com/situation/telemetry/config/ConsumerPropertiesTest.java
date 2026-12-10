package com.situation.telemetry.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ConsumerPropertiesTest {

    private static final Duration DEFAULT_FETCH_TIMEOUT =
            Duration.ofSeconds(1);

    @Test
    void shouldAcceptValidConfiguration() {

        ConsumerProperties properties = new ConsumerProperties(
                10,
                DEFAULT_FETCH_TIMEOUT
        );

        assertAll(
                () -> assertEquals(10, properties.batchSize()),
                () -> assertEquals(
                        DEFAULT_FETCH_TIMEOUT,
                        properties.fetchTimeout())
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 10, 100, 999, 1000})
    void shouldAcceptValidBatchSize(int value) {

        ConsumerProperties properties = new ConsumerProperties(
                value,
                DEFAULT_FETCH_TIMEOUT
        );

        assertEquals(value, properties.batchSize());
    }

    @ParameterizedTest
    @ValueSource(ints = {
            Integer.MIN_VALUE,
            -1,
            0,
            1001,
            Integer.MAX_VALUE
    })
    void shouldRejectInvalidBatchSize(int value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new ConsumerProperties(
                        value,
                        DEFAULT_FETCH_TIMEOUT)
        );

        assertEquals(
                "Consumer batch size must be between 1 and 1000",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @MethodSource("validFetchTimeouts")
    void shouldAcceptValidFetchTimeout(Duration value) {

        ConsumerProperties properties =
                new ConsumerProperties(10, value);

        assertEquals(value, properties.fetchTimeout());
    }

    @ParameterizedTest
    @MethodSource("invalidFetchTimeouts")
    void shouldRejectInvalidFetchTimeout(Duration value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new ConsumerProperties(10, value)
        );

        assertEquals(
                "Consumer fetch timeout must be at least 1 ms",
                exception.getMessage()
        );
    }

    private static Stream<Duration> validFetchTimeouts() {

        return Stream.of(
                Duration.ofMillis(1),
                Duration.ofNanos(1_000_001),
                Duration.ofMillis(100),
                Duration.ofSeconds(1),
                Duration.ofSeconds(30)
        );
    }

    private static Stream<Duration> invalidFetchTimeouts() {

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
