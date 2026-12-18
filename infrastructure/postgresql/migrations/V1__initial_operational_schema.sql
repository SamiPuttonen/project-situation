-- Project SITUATION
-- Initial operational database schema.
--
-- Owned by the Telemetry Processing Service.
-- Physical objects are owned by situation_migrator.
--
-- Event timestamps retain the full Protocol Buffers
-- seconds and nanoseconds precision.

CREATE TABLE telemetry.mobile_unit_state (
    mobile_unit_id TEXT PRIMARY KEY,
    position public.geometry(Point, 4326) NOT NULL,
    altitude_meters DOUBLE PRECISION,
    last_position_event_id UUID NOT NULL,
    last_position_occurred_seconds BIGINT NOT NULL,
    last_position_occurred_nanos INTEGER NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT mobile_unit_state_id_not_blank
        CHECK (mobile_unit_id ~ '[^[:space:]]'),

    CONSTRAINT mobile_unit_state_position_valid
        CHECK (
            NOT public.ST_IsEmpty(position)
            AND public.ST_X(position) BETWEEN -180 AND 180
            AND public.ST_Y(position) BETWEEN -90 AND 90
        ),

    CONSTRAINT mobile_unit_state_altitude_finite
        CHECK (
            altitude_meters IS NULL
            OR (
                altitude_meters > '-Infinity'::DOUBLE PRECISION
                AND altitude_meters < 'Infinity'::DOUBLE PRECISION
            )
        ),

    CONSTRAINT mobile_unit_state_seconds_valid
        CHECK (
            last_position_occurred_seconds
                BETWEEN -62135596800 AND 253402300799
        ),

    CONSTRAINT mobile_unit_state_nanos_valid
        CHECK (
            last_position_occurred_nanos
                BETWEEN 0 AND 999999999
        )
);

CREATE INDEX mobile_unit_state_position_gist_idx
    ON telemetry.mobile_unit_state
    USING GIST (position);

CREATE TABLE telemetry.processed_events (
    event_id UUID PRIMARY KEY,
    event_type TEXT NOT NULL,
    schema_version BIGINT NOT NULL,
    mobile_unit_id TEXT NOT NULL,
    occurred_seconds BIGINT NOT NULL,
    occurred_nanos INTEGER NOT NULL,
    source TEXT NOT NULL,
    correlation_id UUID,
    processed_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT processed_events_type_not_blank
        CHECK (event_type ~ '[^[:space:]]'),

    CONSTRAINT processed_events_schema_version_valid
        CHECK (
            schema_version BETWEEN 1 AND 4294967295
        ),

    CONSTRAINT processed_events_unit_id_not_blank
        CHECK (mobile_unit_id ~ '[^[:space:]]'),

    CONSTRAINT processed_events_seconds_valid
        CHECK (
            occurred_seconds
                BETWEEN -62135596800 AND 253402300799
        ),

    CONSTRAINT processed_events_nanos_valid
        CHECK (
            occurred_nanos BETWEEN 0 AND 999999999
        ),

    CONSTRAINT processed_events_source_not_blank
        CHECK (source ~ '[^[:space:]]')
);

-- Explicit runtime privileges.
-- No implicit access through PUBLIC.

REVOKE ALL ON TABLE telemetry.mobile_unit_state
    FROM PUBLIC;

REVOKE ALL ON TABLE telemetry.processed_events
    FROM PUBLIC;

GRANT SELECT, INSERT, UPDATE
    ON TABLE telemetry.mobile_unit_state
    TO situation_telemetry;

GRANT SELECT, INSERT
    ON TABLE telemetry.processed_events
    TO situation_telemetry;
