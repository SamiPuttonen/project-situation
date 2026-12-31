package com.situation.telemetry.processing;

import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;
import com.situation.telemetry.persistence.MobileUnitState;
import com.situation.telemetry.persistence.MobileUnitStateRepository;

import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

/**
 * Persists the operational position state of a mobile unit
 * within an explicitly managed database transaction.
 *
 * <p>Events are expected to have been validated by the caller.
 * Successful completion allows the caller to acknowledge
 * the corresponding telemetry message.
 *
 * <p>Event deduplication and stale event protection are not
 * provided by this implementation.
 */
public final class PersistentTelemetryEventProcessor
        implements TelemetryEventProcessor {

    private final MobileUnitStateRepository repository;
    private final TransactionTemplate transactionTemplate;

    public PersistentTelemetryEventProcessor(
            MobileUnitStateRepository repository,
            TransactionTemplate transactionTemplate
    ) {

        if (repository == null) {
            throw new IllegalArgumentException(
                    "Mobile unit state repository must not be null"
            );
        }

        if (transactionTemplate == null) {
            throw new IllegalArgumentException(
                    "Transaction template must not be null"
            );
        }

        this.repository = repository;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public void process(MobileUnitPositionEvent event)
            throws TelemetryProcessingException {

        MobileUnitState state = toMobileUnitState(event);

        try {

            transactionTemplate.executeWithoutResult(
                    status -> repository.upsert(state)
            );

        } catch (DataAccessException
                 | TransactionException exception) {

            throw new TelemetryProcessingException(
                    "Failed to persist mobile unit state",
                    exception
            );
        }
    }

    private MobileUnitState toMobileUnitState(
            MobileUnitPositionEvent event
    ) throws TelemetryProcessingException {

        if (event == null) {
            throw new TelemetryProcessingException(
                    "Telemetry event must not be null"
            );
        }

        if (!event.hasMetadata()
                || !event.getMetadata().hasOccurredAt()
                || !event.hasLatitude()
                || !event.hasLongitude()) {

            throw new TelemetryProcessingException(
                    "Required telemetry fields are missing"
            );
        }

        var metadata = event.getMetadata();
        var occurredAt = metadata.getOccurredAt();

        try {

            return new MobileUnitState(
                    event.getMobileUnitId(),
                    event.getLatitude(),
                    event.getLongitude(),
                    event.hasAltitudeMeters()
                            ? event.getAltitudeMeters()
                            : null,
                    UUID.fromString(metadata.getEventId()),
                    occurredAt.getSeconds(),
                    occurredAt.getNanos()
            );

        } catch (IllegalArgumentException exception) {

            throw new TelemetryProcessingException(
                    "Failed to map telemetry event to mobile unit state",
                    exception
            );
        }
    }
}
