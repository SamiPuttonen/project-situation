package com.situation.simulator.mobileunit.telemetry;

import com.google.protobuf.Timestamp;

import com.situation.contracts.common.v1.EventMetadata;
import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;
import com.situation.simulator.mobileunit.domain.MobileUnit;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

public final class TelemetryEventFactory {

    private static final String POSITION_EVENT_TYPE =
            "telemetry.mobileunit.position";

    private static final int SCHEMA_VERSION = 1;

    private final String source;
    private final Clock clock;
    private final Supplier<UUID> eventIdSupplier;

    public TelemetryEventFactory(String source) {

        this(source, Clock.systemUTC(), UUID::randomUUID);
    }

    public TelemetryEventFactory(
            String source,
            Clock clock,
            Supplier<UUID> eventIdSupplier) {

        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException(
                    "Event source must not be empty");
        }

        this.source = source;
        this.clock = Objects.requireNonNull(clock);
        this.eventIdSupplier =
                Objects.requireNonNull(eventIdSupplier);
    }

    public MobileUnitPositionEvent createPositionEvent(
            MobileUnit mobileUnit) {

        return createPositionEvent(
                mobileUnit, clock.instant());
    }

    public MobileUnitPositionEvent createPositionEvent(
            MobileUnit mobileUnit,
            Instant occurredAt) {

        Objects.requireNonNull(mobileUnit);
        Objects.requireNonNull(occurredAt);

        EventMetadata metadata = EventMetadata.newBuilder()
                .setEventId(eventIdSupplier.get().toString())
                .setEventType(POSITION_EVENT_TYPE)
                .setSchemaVersion(SCHEMA_VERSION)
                .setOccurredAt(toTimestamp(occurredAt))
                .setSource(source)
                .build();

        return MobileUnitPositionEvent.newBuilder()
                .setMetadata(metadata)
                .setMobileUnitId(mobileUnit.id())
                .setLatitude(mobileUnit.latitude())
                .setLongitude(mobileUnit.longitude())
                .build();
    }

    private static Timestamp toTimestamp(Instant instant) {

        return Timestamp.newBuilder()
                .setSeconds(instant.getEpochSecond())
                .setNanos(instant.getNano())
                .build();
    }
}