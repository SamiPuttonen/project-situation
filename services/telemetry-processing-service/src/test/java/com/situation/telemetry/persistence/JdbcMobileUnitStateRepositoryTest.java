package com.situation.telemetry.persistence;

import java.sql.Types;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class JdbcMobileUnitStateRepositoryTest {

    private static final String UNIT_ID = "UNIT-001";
    private static final double LATITUDE = 62.2426;
    private static final double LONGITUDE = 25.7473;
    private static final Double ALTITUDE = 125.5;

    private static final UUID EVENT_ID =
            UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    private static final long OCCURRED_SECONDS = 1_800_000_000L;
    private static final int OCCURRED_NANOS = 123_456_789;

    private final JdbcClient jdbcClient =
            mock(JdbcClient.class);

    private final JdbcClient.StatementSpec statement =
            mock(JdbcClient.StatementSpec.class, RETURNS_SELF);

    private final JdbcMobileUnitStateRepository repository =
            new JdbcMobileUnitStateRepository(jdbcClient);

    @Test
    void shouldRejectMissingJdbcClient() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new JdbcMobileUnitStateRepository(null)
        );

        assertEquals(
                "JdbcClient must not be null",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectMissingStateWithoutDatabaseAccess() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> repository.upsert(null)
        );

        assertEquals(
                "Mobile unit state must not be null",
                exception.getMessage()
        );

        verifyNoInteractions(jdbcClient, statement);
    }

    @Test
    void shouldExecuteParameterizedUpsert() {

        when(jdbcClient.sql(anyString())).thenReturn(statement);
        when(statement.update()).thenReturn(1);

        repository.upsert(createState(ALTITUDE));

        ArgumentCaptor<String> sqlCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(jdbcClient).sql(sqlCaptor.capture());

        String sql = sqlCaptor.getValue()
                .replaceAll("\\s+", " ")
                .trim();

        assertTrue(sql.startsWith(
                "INSERT INTO telemetry.mobile_unit_state ("
        ));

        assertTrue(sql.contains(
                "mobile_unit_id, position, altitude_meters, "
                + "last_position_event_id, "
                + "last_position_occurred_seconds, "
                + "last_position_occurred_nanos, updated_at"
        ));

        assertTrue(sql.contains(
                "public.ST_SetSRID( "
                + "public.ST_MakePoint(:longitude, :latitude), "
                + "4326 )"
        ));

        assertTrue(sql.contains(
                "ON CONFLICT (mobile_unit_id) DO UPDATE SET"
        ));

        assertTrue(sql.contains(
                "position = EXCLUDED.position"
        ));

        assertTrue(sql.contains(
                "altitude_meters = EXCLUDED.altitude_meters"
        ));

        assertTrue(sql.contains(
                "last_position_event_id = "
                + "EXCLUDED.last_position_event_id"
        ));

        assertTrue(sql.contains(
                "last_position_occurred_seconds = "
                + "EXCLUDED.last_position_occurred_seconds"
        ));

        assertTrue(sql.contains(
                "last_position_occurred_nanos = "
                + "EXCLUDED.last_position_occurred_nanos"
        ));

        assertTrue(sql.contains(
                "updated_at = CURRENT_TIMESTAMP"
        ));

        assertFalse(sql.contains(UNIT_ID));
        assertFalse(sql.contains(EVENT_ID.toString()));
        assertFalse(sql.contains(Double.toString(LATITUDE)));
        assertFalse(sql.contains(Double.toString(LONGITUDE)));

        verifyParameters(ALTITUDE);

        verify(statement).update();

        verifyNoMoreInteractions(jdbcClient, statement);
    }

    @Test
    void shouldBindAbsentAltitudeAsTypedNull() {

        when(jdbcClient.sql(anyString())).thenReturn(statement);
        when(statement.update()).thenReturn(1);

        repository.upsert(createState(null));

        verify(jdbcClient).sql(anyString());

        verifyParameters(null);

        verify(statement).update();

        verifyNoMoreInteractions(jdbcClient, statement);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 2})
    void shouldRejectUnexpectedAffectedRowCount(int affectedRows) {

        when(jdbcClient.sql(anyString())).thenReturn(statement);
        when(statement.update()).thenReturn(affectedRows);

        DataIntegrityViolationException exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.upsert(createState(ALTITUDE))
        );

        assertEquals(
                "Mobile unit state upsert must affect exactly one row",
                exception.getMessage()
        );

        verify(statement).update();
    }

    @Test
    void shouldPropagateDatabaseConnectionFailure() {

        when(jdbcClient.sql(anyString())).thenReturn(statement);

        CannotGetJdbcConnectionException failure =
                new CannotGetJdbcConnectionException(
                        "Simulated database connection failure"
                );

        when(statement.update()).thenThrow(failure);

        CannotGetJdbcConnectionException actual = assertThrows(
                CannotGetJdbcConnectionException.class,
                () -> repository.upsert(createState(ALTITUDE))
        );

        assertSame(failure, actual);

        verify(statement).update();
    }

    @Test
    void shouldPropagateDatabaseIntegrityViolation() {

        when(jdbcClient.sql(anyString())).thenReturn(statement);

        DataIntegrityViolationException failure =
                new DataIntegrityViolationException(
                        "Simulated database integrity violation"
                );

        when(statement.update()).thenThrow(failure);

        DataIntegrityViolationException actual = assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.upsert(createState(ALTITUDE))
        );

        assertSame(failure, actual);

        verify(statement).update();
    }

    private void verifyParameters(Double altitude) {

        verify(statement).param("mobileUnitId", UNIT_ID);
        verify(statement).param("longitude", LONGITUDE);
        verify(statement).param("latitude", LATITUDE);

        verify(statement).param(
                "altitudeMeters",
                altitude,
                Types.DOUBLE
        );

        verify(statement).param(
                "lastPositionEventId",
                EVENT_ID,
                Types.OTHER
        );

        verify(statement).param(
                "lastPositionOccurredSeconds",
                OCCURRED_SECONDS
        );

        verify(statement).param(
                "lastPositionOccurredNanos",
                OCCURRED_NANOS
        );
    }

    private static MobileUnitState createState(Double altitude) {

        return new MobileUnitState(
                UNIT_ID,
                LATITUDE,
                LONGITUDE,
                altitude,
                EVENT_ID,
                OCCURRED_SECONDS,
                OCCURRED_NANOS
        );
    }
}
