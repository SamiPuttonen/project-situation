package com.situation.telemetry.persistence;

import java.sql.Types;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * PostgreSQL and PostGIS implementation of mobile unit state
 * persistence using parameterized JDBC operations.
 *
 * <p>Transaction boundaries are managed by the caller.
 */
public final class JdbcMobileUnitStateRepository
        implements MobileUnitStateRepository {

    private static final String UPSERT_SQL = """
            INSERT INTO telemetry.mobile_unit_state (
                mobile_unit_id,
                position,
                altitude_meters,
                last_position_event_id,
                last_position_occurred_seconds,
                last_position_occurred_nanos,
                updated_at
            )
            VALUES (
                :mobileUnitId,
                public.ST_SetSRID(
                    public.ST_MakePoint(:longitude, :latitude),
                    4326
                ),
                :altitudeMeters,
                :lastPositionEventId,
                :lastPositionOccurredSeconds,
                :lastPositionOccurredNanos,
                CURRENT_TIMESTAMP
            )
            ON CONFLICT (mobile_unit_id)
            DO UPDATE SET
                position = EXCLUDED.position,
                altitude_meters = EXCLUDED.altitude_meters,
                last_position_event_id =
                    EXCLUDED.last_position_event_id,
                last_position_occurred_seconds =
                    EXCLUDED.last_position_occurred_seconds,
                last_position_occurred_nanos =
                    EXCLUDED.last_position_occurred_nanos,
                updated_at = CURRENT_TIMESTAMP
            """;

    private final JdbcClient jdbcClient;

    public JdbcMobileUnitStateRepository(JdbcClient jdbcClient) {

        if (jdbcClient == null) {
            throw new IllegalArgumentException(
                    "JdbcClient must not be null"
            );
        }

        this.jdbcClient = jdbcClient;
    }

    @Override
    public void upsert(MobileUnitState state) {

        if (state == null) {
            throw new IllegalArgumentException(
                    "Mobile unit state must not be null"
            );
        }

        int affectedRows = jdbcClient.sql(UPSERT_SQL)
                .param("mobileUnitId", state.mobileUnitId())
                .param("longitude", state.longitude())
                .param("latitude", state.latitude())
                .param(
                        "altitudeMeters",
                        state.altitudeMeters(),
                        Types.DOUBLE
                )
                .param(
                        "lastPositionEventId",
                        state.lastPositionEventId(),
                        Types.OTHER
                )
                .param(
                        "lastPositionOccurredSeconds",
                        state.lastPositionOccurredSeconds()
                )
                .param(
                        "lastPositionOccurredNanos",
                        state.lastPositionOccurredNanos()
                )
                .update();

        if (affectedRows != 1) {
            throw new DataIntegrityViolationException(
                    "Mobile unit state upsert must affect exactly one row"
            );
        }
    }
}
