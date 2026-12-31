package com.situation.telemetry.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class PersistencePropertiesTest {

    private static final String URL =
            "jdbc:postgresql://127.0.0.1:5432/situation";

    private static final String USERNAME =
            "test-user";

    private static final String PASSWORD =
            "test-only-password";

    private static final Duration CONNECTION_TIMEOUT =
            Duration.ofSeconds(5);

    private static final Duration VALIDATION_TIMEOUT =
            Duration.ofSeconds(2);

    private static final Duration TRANSACTION_TIMEOUT =
            Duration.ofSeconds(10);

    private static final Duration JDBC_CONNECT_TIMEOUT =
            Duration.ofSeconds(3);

    private static final Duration JDBC_SOCKET_TIMEOUT =
            Duration.ofSeconds(12);

    private static final Duration JDBC_CANCEL_SIGNAL_TIMEOUT =
            Duration.ofSeconds(2);

    @Test
    void shouldAcceptValidConfiguration() {

        PersistenceProperties properties = create(
                URL, USERNAME, PASSWORD,
                4, 1,
                CONNECTION_TIMEOUT,
                VALIDATION_TIMEOUT,
                TRANSACTION_TIMEOUT
        );

        assertAll(
                () -> assertEquals(URL, properties.url()),
                () -> assertEquals(USERNAME, properties.username()),
                () -> assertEquals(PASSWORD, properties.password()),
                () -> assertEquals(4, properties.maximumPoolSize()),
                () -> assertEquals(1, properties.minimumIdle()),
                () -> assertEquals(
                        CONNECTION_TIMEOUT,
                        properties.connectionTimeout()),
                () -> assertEquals(
                        VALIDATION_TIMEOUT,
                        properties.validationTimeout()),
                () -> assertEquals(
                        TRANSACTION_TIMEOUT,
                        properties.transactionTimeout()),
                () -> assertEquals(
                        JDBC_CONNECT_TIMEOUT,
                        properties.jdbcConnectTimeout()),
                () -> assertEquals(
                        JDBC_SOCKET_TIMEOUT,
                        properties.jdbcSocketTimeout()),
                () -> assertEquals(
                        JDBC_CANCEL_SIGNAL_TIMEOUT,
                        properties.jdbcCancelSignalTimeout())
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void shouldRejectBlankUrl(String value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        value, USERNAME, PASSWORD,
                        4, 1,
                        CONNECTION_TIMEOUT,
                        VALIDATION_TIMEOUT,
                        TRANSACTION_TIMEOUT)
        );

        assertEquals(
                "Database URL must not be blank",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "jdbc:mysql://localhost/situation",
            "jdbc:h2:mem:test",
            "https://localhost"
    })
    void shouldRejectNonPostgresqlUrl(String value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        value, USERNAME, PASSWORD,
                        4, 1,
                        CONNECTION_TIMEOUT,
                        VALIDATION_TIMEOUT,
                        TRANSACTION_TIMEOUT)
        );

        assertEquals(
                "Database URL must use PostgreSQL JDBC",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void shouldRejectBlankUsername(String value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        URL, value, PASSWORD,
                        4, 1,
                        CONNECTION_TIMEOUT,
                        VALIDATION_TIMEOUT,
                        TRANSACTION_TIMEOUT)
        );

        assertEquals(
                "Database username must not be blank",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    void shouldRejectBlankPassword(String value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        URL, USERNAME, value,
                        4, 1,
                        CONNECTION_TIMEOUT,
                        VALIDATION_TIMEOUT,
                        TRANSACTION_TIMEOUT)
        );

        assertEquals(
                "Database password must not be blank",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 4, 10})
    void shouldAcceptValidMaximumPoolSize(int value) {

        PersistenceProperties properties = create(
                URL, USERNAME, PASSWORD,
                value, 0,
                CONNECTION_TIMEOUT,
                VALIDATION_TIMEOUT,
                TRANSACTION_TIMEOUT
        );

        assertEquals(value, properties.maximumPoolSize());
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MIN_VALUE, -1, 0})
    void shouldRejectInvalidMaximumPoolSize(int value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        URL, USERNAME, PASSWORD,
                        value, 0,
                        CONNECTION_TIMEOUT,
                        VALIDATION_TIMEOUT,
                        TRANSACTION_TIMEOUT)
        );

        assertEquals(
                "Maximum pool size must be at least 1",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 3, 4})
    void shouldAcceptValidMinimumIdle(int value) {

        PersistenceProperties properties = create(
                URL, USERNAME, PASSWORD,
                4, value,
                CONNECTION_TIMEOUT,
                VALIDATION_TIMEOUT,
                TRANSACTION_TIMEOUT
        );

        assertEquals(value, properties.minimumIdle());
    }

    @ParameterizedTest
    @ValueSource(ints = {
            Integer.MIN_VALUE, -1, 5, Integer.MAX_VALUE
    })
    void shouldRejectInvalidMinimumIdle(int value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        URL, USERNAME, PASSWORD,
                        4, value,
                        CONNECTION_TIMEOUT,
                        VALIDATION_TIMEOUT,
                        TRANSACTION_TIMEOUT)
        );

        assertEquals(
                "Minimum idle must be between 0 and maximum pool size",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @MethodSource("invalidPoolTimeouts")
    void shouldRejectInvalidConnectionTimeout(Duration value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        URL, USERNAME, PASSWORD,
                        4, 1,
                        value,
                        VALIDATION_TIMEOUT,
                        TRANSACTION_TIMEOUT)
        );

        assertEquals(
                "Connection timeout must be between 250 ms and Long.MAX_VALUE ms",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @MethodSource("invalidPoolTimeouts")
    void shouldRejectInvalidValidationTimeout(Duration value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        URL, USERNAME, PASSWORD,
                        4, 1,
                        CONNECTION_TIMEOUT,
                        value,
                        TRANSACTION_TIMEOUT)
        );

        assertEquals(
                "Validation timeout must be between 250 ms and Long.MAX_VALUE ms",
                exception.getMessage()
        );
    }

    @Test
    void shouldAcceptMinimumValidationTimeout() {

        Duration value = Duration.ofMillis(250);

        PersistenceProperties properties = create(
                URL, USERNAME, PASSWORD,
                4, 1,
                Duration.ofMillis(251),
                value,
                TRANSACTION_TIMEOUT
        );

        assertEquals(value, properties.validationTimeout());
    }

    @ParameterizedTest
    @ValueSource(longs = {5000, 5001, 10000})
    void shouldRejectValidationTimeoutNotLessThanConnectionTimeout(
            long milliseconds
    ) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        URL, USERNAME, PASSWORD,
                        4, 1,
                        CONNECTION_TIMEOUT,
                        Duration.ofMillis(milliseconds),
                        TRANSACTION_TIMEOUT)
        );

        assertEquals(
                "Validation timeout must be less than connection timeout",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 10, 60, Integer.MAX_VALUE})
    void shouldAcceptValidTransactionTimeout(long seconds) {

        Duration value = Duration.ofSeconds(seconds);

        PersistenceProperties properties = create(
                URL, USERNAME, PASSWORD,
                4, 1,
                CONNECTION_TIMEOUT,
                VALIDATION_TIMEOUT,
                value
        );

        assertEquals(value, properties.transactionTimeout());
    }

    @ParameterizedTest
    @MethodSource("invalidTransactionTimeouts")
    void shouldRejectInvalidTransactionTimeout(Duration value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        URL, USERNAME, PASSWORD,
                        4, 1,
                        CONNECTION_TIMEOUT,
                        VALIDATION_TIMEOUT,
                        value)
        );

        assertEquals(
                "Transaction timeout must be a positive whole number of seconds",
                exception.getMessage()
        );
    }

    @Test
    void shouldRedactConfigurationInToString() {

        PersistenceProperties properties = create(
                URL, USERNAME, PASSWORD,
                4, 1,
                CONNECTION_TIMEOUT,
                VALIDATION_TIMEOUT,
                TRANSACTION_TIMEOUT
        );

        String result = properties.toString();

        assertAll(
                () -> assertEquals(
                        "PersistenceProperties[configuration redacted]",
                        result),
                () -> assertFalse(result.contains(URL)),
                () -> assertFalse(result.contains(USERNAME)),
                () -> assertFalse(result.contains(PASSWORD))
        );
    }

    @ParameterizedTest
    @MethodSource("invalidTransactionTimeouts")
    void shouldRejectInvalidJdbcConnectTimeout(Duration value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new PersistenceProperties(
                        URL, USERNAME, PASSWORD,
                        4, 1,
                        CONNECTION_TIMEOUT,
                        VALIDATION_TIMEOUT,
                        TRANSACTION_TIMEOUT,
                        value,
                        JDBC_SOCKET_TIMEOUT,
                        JDBC_CANCEL_SIGNAL_TIMEOUT)
        );

        assertEquals(
                "JDBC connect timeout must be a positive whole number of seconds",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @MethodSource("invalidTransactionTimeouts")
    void shouldRejectInvalidJdbcSocketTimeout(Duration value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new PersistenceProperties(
                        URL, USERNAME, PASSWORD,
                        4, 1,
                        CONNECTION_TIMEOUT,
                        VALIDATION_TIMEOUT,
                        TRANSACTION_TIMEOUT,
                        JDBC_CONNECT_TIMEOUT,
                        value,
                        JDBC_CANCEL_SIGNAL_TIMEOUT)
        );

        assertEquals(
                "JDBC socket timeout must be a positive whole number of seconds",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @MethodSource("invalidTransactionTimeouts")
    void shouldRejectInvalidJdbcCancelSignalTimeout(Duration value) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new PersistenceProperties(
                        URL, USERNAME, PASSWORD,
                        4, 1,
                        CONNECTION_TIMEOUT,
                        VALIDATION_TIMEOUT,
                        TRANSACTION_TIMEOUT,
                        JDBC_CONNECT_TIMEOUT,
                        JDBC_SOCKET_TIMEOUT,
                        value)
        );

        assertEquals(
                "JDBC cancel signal timeout must be a positive whole number of seconds",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 3, 12, 60, Integer.MAX_VALUE})
    void shouldAcceptValidJdbcTimeouts(long seconds) {

        Duration value = Duration.ofSeconds(seconds);

        PersistenceProperties properties =
                new PersistenceProperties(
                        URL, USERNAME, PASSWORD,
                        4, 1,
                        CONNECTION_TIMEOUT,
                        VALIDATION_TIMEOUT,
                        TRANSACTION_TIMEOUT,
                        value, value, value
                );

        assertAll(
                () -> assertEquals(
                        value, properties.jdbcConnectTimeout()),
                () -> assertEquals(
                        value, properties.jdbcSocketTimeout()),
                () -> assertEquals(
                        value, properties.jdbcCancelSignalTimeout())
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "?connectTimeout=0",
            "?socketTimeout=0",
            "?cancelSignalTimeout=0",
            "?user=another-user",
            "?password=test-only-password",
            "?"
    })
    void shouldRejectJdbcUrlQueryParameters(String suffix) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        URL + suffix,
                        USERNAME, PASSWORD,
                        4, 1,
                        CONNECTION_TIMEOUT,
                        VALIDATION_TIMEOUT,
                        TRANSACTION_TIMEOUT)
        );

        assertEquals(
                "Database URL must not contain query parameters",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectFractionalConnectionTimeout() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        URL, USERNAME, PASSWORD,
                        4, 1,
                        Duration.ofMillis(5000).plusNanos(1),
                        VALIDATION_TIMEOUT,
                        TRANSACTION_TIMEOUT)
        );

        assertEquals(
                "Connection timeout must use whole milliseconds",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectFractionalValidationTimeout() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> create(
                        URL, USERNAME, PASSWORD,
                        4, 1,
                        Duration.ofMillis(251),
                        Duration.ofMillis(250).plusNanos(1),
                        TRANSACTION_TIMEOUT)
        );

        assertEquals(
                "Validation timeout must use whole milliseconds",
                exception.getMessage()
        );
    }

    private static Stream<Duration> invalidPoolTimeouts() {

        return Stream.of(
                null,
                Duration.ofSeconds(-1),
                Duration.ZERO,
                Duration.ofNanos(1),
                Duration.ofMillis(249),
                Duration.ofMillis(Long.MAX_VALUE).plusNanos(1)
        );
    }

    private static Stream<Duration> invalidTransactionTimeouts() {

        return Stream.of(
                null,
                Duration.ofSeconds(-1),
                Duration.ZERO,
                Duration.ofMillis(999),
                Duration.ofMillis(1500),
                Duration.ofSeconds(Integer.MAX_VALUE).plusSeconds(1)
        );
    }

    private static PersistenceProperties create(
            String url,
            String username,
            String password,
            int maximumPoolSize,
            int minimumIdle,
            Duration connectionTimeout,
            Duration validationTimeout,
            Duration transactionTimeout
    ) {

        return new PersistenceProperties(
                url,
                username,
                password,
                maximumPoolSize,
                minimumIdle,
                connectionTimeout,
                validationTimeout,
                transactionTimeout,
                JDBC_CONNECT_TIMEOUT,
                JDBC_SOCKET_TIMEOUT,
                JDBC_CANCEL_SIGNAL_TIMEOUT
        );
    }
}
