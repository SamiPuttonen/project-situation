package com.situation.telemetry.monitoring;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;
import org.springframework.dao.PermissionDeniedDataAccessException;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.sql.SQLException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class PersistenceHealthIndicatorTest {

    private JdbcClient jdbcClient;
    private JdbcClient.StatementSpec statement;
    private JdbcClient.MappedQuerySpec<Integer> query;

    private PersistenceHealthIndicator indicator;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {

        jdbcClient = mock(JdbcClient.class);
        statement = mock(JdbcClient.StatementSpec.class);
        query = mock(JdbcClient.MappedQuerySpec.class);

        when(jdbcClient.sql(anyString()))
                .thenReturn(statement);

        when(statement.query(Integer.class))
                .thenReturn(query);

        indicator = new PersistenceHealthIndicator(
                Optional.of(jdbcClient)
        );
    }

    // PH-001
    @Test
    void shouldRejectNullOptionalDependency() {

        assertThatThrownBy(
                () -> new PersistenceHealthIndicator(null)
        )
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Optional JDBC client must not be null");
    }

    // PH-002
    @Test
    void shouldReportUpWhenPersistenceIsDisabled() {

        var disabledIndicator = new PersistenceHealthIndicator(
                Optional.empty()
        );

        Health health = disabledIndicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);

        assertThat(health.getDetails())
                .hasSize(2)
                .containsEntry("enabled", false)
                .containsEntry("state", "DISABLED");

        verifyNoInteractions(jdbcClient, statement, query);
    }

    // PH-003
    @Test
    void shouldReportUpForEmptyTable() {

        when(query.optional()).thenReturn(Optional.empty());

        assertAvailable(indicator.health());

        verify(query).optional();
    }

    // PH-004
    @Test
    void shouldReportUpForPopulatedTable() {

        when(query.optional()).thenReturn(Optional.of(1));

        assertAvailable(indicator.health());

        verify(query).optional();
    }

    // PH-005
    @Test
    void shouldReportDownOnConnectionFailure() {

        when(query.optional()).thenThrow(
                new CannotGetJdbcConnectionException(
                        "Simulated connection failure"
                )
        );

        assertUnavailable(
                indicator.health(),
                "CannotGetJdbcConnectionException"
        );
    }

    // PH-006
    @Test
    void shouldReportDownWhenTableIsMissing() {

        when(query.optional()).thenThrow(
                new BadSqlGrammarException(
                        "Schema accessibility check",
                        "SELECT 1 FROM telemetry.mobile_unit_state",
                        new SQLException(
                                "Simulated missing table",
                                "42P01"
                        )
                )
        );

        assertUnavailable(
                indicator.health(),
                "BadSqlGrammarException"
        );
    }

    // PH-007
    @Test
    void shouldReportDownOnInsufficientPrivileges() {

        when(query.optional()).thenThrow(
                new PermissionDeniedDataAccessException(
                        "Simulated permission failure",
                        new SQLException(
                                "Insufficient privilege",
                                "42501"
                        )
                )
        );

        assertUnavailable(
                indicator.health(),
                "PermissionDeniedDataAccessException"
        );
    }

    // PH-008
    @Test
    void shouldRecoverFromDownToUp() {

        when(query.optional())
                .thenThrow(
                        new CannotGetJdbcConnectionException(
                                "Simulated temporary outage"
                        )
                )
                .thenReturn(Optional.empty());

        assertUnavailable(
                indicator.health(),
                "CannotGetJdbcConnectionException"
        );

        assertAvailable(indicator.health());

        verify(query, times(2)).optional();
    }

    // PH-009
    @Test
    void shouldNotExposeExceptionMessages() {

        String sensitiveMessage =
                "jdbc:postgresql://test-host/test-db "
                        + "username=test-user "
                        + "password=test-only-secret";

        when(query.optional()).thenThrow(
                new CannotGetJdbcConnectionException(
                        sensitiveMessage
                )
        );

        Health health = indicator.health();

        assertUnavailable(
                health,
                "CannotGetJdbcConnectionException"
        );

        assertThat(health.getDetails().toString())
                .doesNotContain(
                        sensitiveMessage,
                        "test-host",
                        "test-db",
                        "test-user",
                        "test-only-secret",
                        "password="
                );
    }

    // PH-010
    @Test
    void shouldReportDownOnUnexpectedRuntimeException() {

        when(query.optional()).thenThrow(
                new IllegalStateException(
                        "Simulated unexpected failure"
                )
        );

        assertUnavailable(
                indicator.health(),
                "IllegalStateException"
        );
    }

    private static void assertAvailable(Health health) {

        assertThat(health.getStatus()).isEqualTo(Status.UP);

        assertThat(health.getDetails())
                .hasSize(2)
                .containsEntry("enabled", true)
                .containsEntry("state", "AVAILABLE");
    }

    private static void assertUnavailable(
            Health health,
            String expectedError
    ) {

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);

        assertThat(health.getDetails())
                .hasSize(3)
                .containsEntry("enabled", true)
                .containsEntry("state", "UNAVAILABLE")
                .containsEntry("error", expectedError);
    }
}
