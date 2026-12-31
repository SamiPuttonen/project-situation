package com.situation.telemetry.persistence;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class PersistenceSchemaCheckTest {

    private static final String EXPECTED_SQL = """
            SELECT 1
            FROM telemetry.mobile_unit_state
            LIMIT 1
            """;

    private JdbcClient jdbcClient;
    private JdbcClient.StatementSpec statement;
    private JdbcClient.MappedQuerySpec<Integer> query;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {

        jdbcClient = mock(JdbcClient.class);
        statement = mock(JdbcClient.StatementSpec.class);
        query = mock(JdbcClient.MappedQuerySpec.class);

        when(jdbcClient.sql(EXPECTED_SQL))
                .thenReturn(statement);

        when(statement.query(Integer.class))
                .thenReturn(query);
    }

    // SC-001
    @Test
    void shouldRejectNullJdbcClient() {

        assertThatThrownBy(
                () -> PersistenceSchemaCheck.verify(null)
        )
                .isInstanceOf(NullPointerException.class)
                .hasMessage("JDBC client must not be null");
    }

    // SC-002
    @Test
    void shouldAcceptEmptyOperationalStateTable() {

        when(query.optional()).thenReturn(Optional.empty());

        PersistenceSchemaCheck.verify(jdbcClient);

        verifySchemaQuery();
    }

    // SC-003
    @Test
    void shouldAcceptPopulatedOperationalStateTable() {

        when(query.optional()).thenReturn(Optional.of(1));

        PersistenceSchemaCheck.verify(jdbcClient);

        verifySchemaQuery();
    }

    // SC-004
    @Test
    void shouldPropagateDatabaseAccessFailure() {

        var failure = new CannotGetJdbcConnectionException(
                "Simulated connection failure"
        );

        when(query.optional()).thenThrow(failure);

        assertThatThrownBy(
                () -> PersistenceSchemaCheck.verify(jdbcClient)
        ).isSameAs(failure);

        verifySchemaQuery();
    }

    private void verifySchemaQuery() {

        var order = inOrder(jdbcClient, statement, query);

        order.verify(jdbcClient).sql(EXPECTED_SQL);
        order.verify(statement).query(Integer.class);
        order.verify(query).optional();

        order.verifyNoMoreInteractions();
    }
}
