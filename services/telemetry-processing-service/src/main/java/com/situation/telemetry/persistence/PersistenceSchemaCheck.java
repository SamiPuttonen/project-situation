package com.situation.telemetry.persistence;

import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.Objects;

/**
 * Verifies that the operational state table is accessible
 * using the configured database connection and runtime role.
 */
public final class PersistenceSchemaCheck {

    private static final String SCHEMA_CHECK_SQL = """
            SELECT 1
            FROM telemetry.mobile_unit_state
            LIMIT 1
            """;

    private PersistenceSchemaCheck() {
    }

    /**
     * Executes a read-only schema accessibility check.
     *
     * An empty table is a valid result.
     * Database access failures are propagated to the caller.
     *
     * @param jdbcClient configured JDBC client
     */
    public static void verify(JdbcClient jdbcClient) {

        Objects.requireNonNull(
                jdbcClient,
                "JDBC client must not be null"
        );

        jdbcClient.sql(SCHEMA_CHECK_SQL)
                .query(Integer.class)
                .optional();
    }
}
