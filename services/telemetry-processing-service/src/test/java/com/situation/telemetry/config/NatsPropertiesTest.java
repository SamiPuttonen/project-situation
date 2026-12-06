package com.situation.telemetry.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class NatsPropertiesTest {

    private static final String URL = "nats://127.0.0.1:4222";
    private static final String CONNECTION_NAME =
            "telemetry-processing-service";
    private static final Duration CONNECTION_TIMEOUT =
            Duration.ofSeconds(5);
    private static final Duration RECONNECT_WAIT =
            Duration.ofSeconds(2);
    private static final String STREAM = "TELEMETRY";
    private static final String CONSUMER = "TELEMETRY_PROCESSOR";

    @Test
    void shouldAcceptValidConfiguration() {

        NatsProperties properties = new NatsProperties(
                URL,
                CONNECTION_NAME,
                CONNECTION_TIMEOUT,
                RECONNECT_WAIT,
                -1,
                STREAM,
                CONSUMER
        );

        assertAll(
                () -> assertEquals(URL, properties.url()),
                () -> assertEquals(
                        CONNECTION_NAME, properties.connectionName()),
                () -> assertEquals(
                        CONNECTION_TIMEOUT, properties.connectionTimeout()),
                () -> assertEquals(
                        RECONNECT_WAIT, properties.reconnectWait()),
                () -> assertEquals(-1, properties.maxReconnects()),
                () -> assertEquals(STREAM, properties.stream()),
                () -> assertEquals(CONSUMER, properties.consumer())
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    void shouldRejectInvalidUrl(String value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new NatsProperties(
                        value, CONNECTION_NAME,
                        CONNECTION_TIMEOUT, RECONNECT_WAIT,
                        -1, STREAM, CONSUMER)
        );

        assertEquals(
                "NATS URL must not be blank",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    void shouldRejectInvalidConnectionName(String value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new NatsProperties(
                        URL, value,
                        CONNECTION_TIMEOUT, RECONNECT_WAIT,
                        -1, STREAM, CONSUMER)
        );

        assertEquals(
                "Connection name must not be blank",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    void shouldRejectInvalidStreamName(String value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new NatsProperties(
                        URL, CONNECTION_NAME,
                        CONNECTION_TIMEOUT, RECONNECT_WAIT,
                        -1, value, CONSUMER)
        );

        assertEquals(
                "Stream must not be blank",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    void shouldRejectInvalidConsumerName(String value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new NatsProperties(
                        URL, CONNECTION_NAME,
                        CONNECTION_TIMEOUT, RECONNECT_WAIT,
                        -1, STREAM, value)
        );

        assertEquals(
                "Consumer must not be blank",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @MethodSource("invalidDurations")
    void shouldRejectInvalidConnectionTimeout(Duration value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new NatsProperties(
                        URL, CONNECTION_NAME,
                        value, RECONNECT_WAIT,
                        -1, STREAM, CONSUMER)
        );

        assertEquals(
                "Connection timeout must be positive",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @MethodSource("invalidDurations")
    void shouldRejectInvalidReconnectWait(Duration value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new NatsProperties(
                        URL, CONNECTION_NAME,
                        CONNECTION_TIMEOUT, value,
                        -1, STREAM, CONSUMER)
        );

        assertEquals(
                "Reconnect wait must be positive",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 1, 10, Integer.MAX_VALUE})
    void shouldAcceptValidMaximumReconnects(int value) {

        NatsProperties properties = new NatsProperties(
                URL, CONNECTION_NAME,
                CONNECTION_TIMEOUT, RECONNECT_WAIT,
                value, STREAM, CONSUMER
        );

        assertEquals(value, properties.maxReconnects());
    }

    @ParameterizedTest
    @ValueSource(ints = {-2, -10, Integer.MIN_VALUE})
    void shouldRejectInvalidMaximumReconnects(int value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new NatsProperties(
                        URL, CONNECTION_NAME,
                        CONNECTION_TIMEOUT, RECONNECT_WAIT,
                        value, STREAM, CONSUMER)
        );

        assertEquals(
                "Maximum reconnects must be -1 or greater",
                exception.getMessage()
        );
    }

    @Test
    void shouldAcceptMinimumPositiveDurations() {

        Duration minimum = Duration.ofNanos(1);

        NatsProperties properties = new NatsProperties(
                URL, CONNECTION_NAME,
                minimum, minimum,
                -1, STREAM, CONSUMER
        );

        assertAll(
                () -> assertEquals(
                        minimum, properties.connectionTimeout()),
                () -> assertEquals(
                        minimum, properties.reconnectWait())
        );
    }

    private static Stream<Duration> invalidDurations() {

        return Stream.of(
                null,
                Duration.ZERO,
                Duration.ofNanos(-1),
                Duration.ofMillis(-1),
                Duration.ofSeconds(-1)
        );
    }
}
