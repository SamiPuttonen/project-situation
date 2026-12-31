package com.situation.telemetry.processing;

import com.google.protobuf.Timestamp;
import com.situation.contracts.common.v1.EventMetadata;
import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;
import com.situation.telemetry.persistence.MobileUnitState;
import com.situation.telemetry.persistence.MobileUnitStateRepository;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PersistentTelemetryEventProcessorTest {

    private static final String UNIT_ID = "UNIT-001";
    private static final double LATITUDE = 62.2426;
    private static final double LONGITUDE = 25.7473;
    private static final double ALTITUDE = 125.5;

    private static final UUID EVENT_ID =
            UUID.fromString(
                    "123e4567-e89b-12d3-a456-426614174000"
            );

    private static final long OCCURRED_SECONDS = 1_800_000_000L;
    private static final int OCCURRED_NANOS = 123_456_789;

    private final MobileUnitStateRepository repository =
            mock(MobileUnitStateRepository.class);

    private final PlatformTransactionManager transactionManager =
            mock(PlatformTransactionManager.class);

    private final SimpleTransactionStatus transactionStatus =
            new SimpleTransactionStatus(true);

    private final TransactionTemplate transactionTemplate =
            new TransactionTemplate(transactionManager);

    private final PersistentTelemetryEventProcessor processor =
            new PersistentTelemetryEventProcessor(
                    repository,
                    transactionTemplate
            );

    // PT-001
    @Test
    void shouldRejectNullRepository() {

        var exception = assertThrows(
                IllegalArgumentException.class,
                () -> new PersistentTelemetryEventProcessor(
                        null,
                        transactionTemplate
                )
        );

        assertEquals(
                "Mobile unit state repository must not be null",
                exception.getMessage()
        );

        verifyNoInteractions(repository, transactionManager);
    }

    // PT-002
    @Test
    void shouldRejectNullTransactionTemplate() {

        var exception = assertThrows(
                IllegalArgumentException.class,
                () -> new PersistentTelemetryEventProcessor(
                        repository,
                        null
                )
        );

        assertEquals(
                "Transaction template must not be null",
                exception.getMessage()
        );

        verifyNoInteractions(repository, transactionManager);
    }

    // PT-003
    @Test
    void shouldPersistValidEventWithAltitude() throws Exception {

        prepareTransaction();

        processor.process(createValidEvent());

        verify(repository).upsert(expectedState(ALTITUDE));
        verify(transactionManager).commit(transactionStatus);
        verify(transactionManager, never()).rollback(any());
    }

    // PT-004
    @Test
    void shouldPersistValidEventWithoutAltitude() throws Exception {

        prepareTransaction();

        var event = createValidEvent().toBuilder()
                .clearAltitudeMeters()
                .build();

        processor.process(event);

        verify(repository).upsert(expectedState(null));
        verify(transactionManager).commit(transactionStatus);
        verify(transactionManager, never()).rollback(any());
    }

    // PT-005
    @Test
    void shouldPreserveExplicitZeroCoordinates() throws Exception {

        prepareTransaction();

        var event = createValidEvent().toBuilder()
                .setLatitude(0.0)
                .setLongitude(0.0)
                .build();

        processor.process(event);

        verify(repository).upsert(new MobileUnitState(
                UNIT_ID,
                0.0,
                0.0,
                ALTITUDE,
                EVENT_ID,
                OCCURRED_SECONDS,
                OCCURRED_NANOS
        ));

        verify(transactionManager).commit(transactionStatus);
    }

    // PT-006
    @Test
    void shouldPreserveNanosecondTimestampPrecision()
            throws Exception {

        prepareTransaction();

        var metadata = createValidEvent().getMetadata()
                .toBuilder()
                .setOccurredAt(
                        Timestamp.newBuilder()
                                .setSeconds(OCCURRED_SECONDS)
                                .setNanos(999_999_999)
                                .build()
                )
                .build();

        var event = createValidEvent().toBuilder()
                .setMetadata(metadata)
                .build();

        processor.process(event);

        ArgumentCaptor<MobileUnitState> captor =
                ArgumentCaptor.forClass(MobileUnitState.class);

        verify(repository).upsert(captor.capture());

        assertEquals(
                OCCURRED_SECONDS,
                captor.getValue().lastPositionOccurredSeconds()
        );

        assertEquals(
                999_999_999,
                captor.getValue().lastPositionOccurredNanos()
        );

        verify(transactionManager).commit(transactionStatus);
    }

    // PT-007
    @Test
    void shouldRejectNullEventWithoutTransaction() {

        assertRejected(
                null,
                "Telemetry event must not be null"
        );
    }

    // PT-008
    @Test
    void shouldRejectMissingMetadataWithoutTransaction() {

        var event = createValidEvent().toBuilder()
                .clearMetadata()
                .build();

        assertRejected(
                event,
                "Required telemetry fields are missing"
        );
    }

    // PT-009
    @Test
    void shouldRejectMissingTimestampWithoutTransaction() {

        var metadata = createValidEvent().getMetadata()
                .toBuilder()
                .clearOccurredAt()
                .build();

        var event = createValidEvent().toBuilder()
                .setMetadata(metadata)
                .build();

        assertRejected(
                event,
                "Required telemetry fields are missing"
        );
    }

    // PT-010
    @Test
    void shouldRejectMissingLatitudeWithoutTransaction() {

        var event = createValidEvent().toBuilder()
                .clearLatitude()
                .build();

        assertRejected(
                event,
                "Required telemetry fields are missing"
        );
    }

    // PT-011
    @Test
    void shouldRejectMissingLongitudeWithoutTransaction() {

        var event = createValidEvent().toBuilder()
                .clearLongitude()
                .build();

        assertRejected(
                event,
                "Required telemetry fields are missing"
        );
    }

    // PT-012
    @Test
    void shouldRejectInvalidEventUuidWithoutTransaction() {

        var metadata = createValidEvent().getMetadata()
                .toBuilder()
                .setEventId("invalid-uuid")
                .build();

        var event = createValidEvent().toBuilder()
                .setMetadata(metadata)
                .build();

        var exception = assertRejected(
                event,
                "Failed to map telemetry event to mobile unit state"
        );

        assertInstanceOf(
                IllegalArgumentException.class,
                exception.getCause()
        );
    }

    // PT-013
    @Test
    void shouldRejectInvalidMobileUnitStateWithoutTransaction() {

        var event = createValidEvent().toBuilder()
                .setLatitude(95.0)
                .build();

        var exception = assertRejected(
                event,
                "Failed to map telemetry event to mobile unit state"
        );

        assertInstanceOf(
                IllegalArgumentException.class,
                exception.getCause()
        );
    }

    // PT-014
    @Test
    void shouldBeginTransactionBeforeUpsertAndCommit()
            throws Exception {

        prepareTransaction();

        processor.process(createValidEvent());

        InOrder order = inOrder(
                transactionManager,
                repository
        );

        order.verify(transactionManager)
                .getTransaction(transactionTemplate);

        order.verify(repository)
                .upsert(expectedState(ALTITUDE));

        order.verify(transactionManager)
                .commit(transactionStatus);

        verify(transactionManager, never()).rollback(any());

        verifyNoMoreInteractions(
                transactionManager,
                repository
        );
    }

    // PT-015
    @Test
    void shouldRollbackAndWrapRepositoryFailure() {

        prepareTransaction();

        var failure = new DataIntegrityViolationException(
                "Simulated database operation failure"
        );

        doThrow(failure)
                .when(repository)
                .upsert(any(MobileUnitState.class));

        assertPersistenceFailure(failure);

        InOrder order = inOrder(
                transactionManager,
                repository
        );

        order.verify(transactionManager)
                .getTransaction(transactionTemplate);

        order.verify(repository)
                .upsert(expectedState(ALTITUDE));

        order.verify(transactionManager)
                .rollback(transactionStatus);

        verify(transactionManager, never()).commit(any());

        verifyNoMoreInteractions(
                transactionManager,
                repository
        );
    }

    // PT-016
    @Test
    void shouldWrapTransactionBeginFailure() {

        var failure = new CannotCreateTransactionException(
                "Simulated transaction begin failure"
        );

        when(transactionManager.getTransaction(transactionTemplate))
                .thenThrow(failure);

        assertPersistenceFailure(failure);

        verify(transactionManager)
                .getTransaction(transactionTemplate);

        verify(transactionManager, never()).commit(any());
        verify(transactionManager, never()).rollback(any());

        verifyNoInteractions(repository);
        verifyNoMoreInteractions(transactionManager);
    }

    // PT-017
    @Test
    void shouldWrapTransactionCommitFailure() {

        prepareTransaction();

        var failure = new TransactionSystemException(
                "Simulated transaction commit failure"
        );

        doThrow(failure)
                .when(transactionManager)
                .commit(transactionStatus);

        assertPersistenceFailure(failure);

        InOrder order = inOrder(
                transactionManager,
                repository
        );

        order.verify(transactionManager)
                .getTransaction(transactionTemplate);

        order.verify(repository)
                .upsert(expectedState(ALTITUDE));

        order.verify(transactionManager)
                .commit(transactionStatus);

        verify(transactionManager, never()).rollback(any());

        verifyNoMoreInteractions(
                transactionManager,
                repository
        );
    }

    // PT-018
    @Test
    void shouldRollbackAndPropagateUnexpectedRuntimeFailure() {

        prepareTransaction();

        var failure = new IllegalStateException(
                "Simulated unexpected runtime failure"
        );

        doThrow(failure)
                .when(repository)
                .upsert(any(MobileUnitState.class));

        var exception = assertThrows(
                IllegalStateException.class,
                () -> processor.process(createValidEvent())
        );

        assertSame(failure, exception);

        InOrder order = inOrder(
                transactionManager,
                repository
        );

        order.verify(transactionManager)
                .getTransaction(transactionTemplate);

        order.verify(repository)
                .upsert(expectedState(ALTITUDE));

        order.verify(transactionManager)
                .rollback(transactionStatus);

        verify(transactionManager, never()).commit(any());

        verifyNoMoreInteractions(
                transactionManager,
                repository
        );
    }

    private void prepareTransaction() {

        when(transactionManager.getTransaction(transactionTemplate))
                .thenReturn(transactionStatus);
    }

    private TelemetryProcessingException assertRejected(
            MobileUnitPositionEvent event,
            String expectedMessage
    ) {

        var exception = assertThrows(
                TelemetryProcessingException.class,
                () -> processor.process(event)
        );

        assertEquals(
                expectedMessage,
                exception.getMessage()
        );

        verifyNoInteractions(
                transactionManager,
                repository
        );

        return exception;
    }

    private void assertPersistenceFailure(Throwable failure) {

        var exception = assertThrows(
                TelemetryProcessingException.class,
                () -> processor.process(createValidEvent())
        );

        assertEquals(
                "Failed to persist mobile unit state",
                exception.getMessage()
        );

        assertSame(failure, exception.getCause());
    }

    private static MobileUnitState expectedState(Double altitude) {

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

    private static MobileUnitPositionEvent createValidEvent() {

        var metadata = EventMetadata.newBuilder()
                .setEventId(EVENT_ID.toString())
                .setEventType("telemetry.mobileunit.position")
                .setSchemaVersion(1)
                .setOccurredAt(
                        Timestamp.newBuilder()
                                .setSeconds(OCCURRED_SECONDS)
                                .setNanos(OCCURRED_NANOS)
                                .build()
                )
                .setSource("telemetry-processor-unit-test")
                .build();

        return MobileUnitPositionEvent.newBuilder()
                .setMetadata(metadata)
                .setMobileUnitId(UNIT_ID)
                .setLatitude(LATITUDE)
                .setLongitude(LONGITUDE)
                .setAltitudeMeters(ALTITUDE)
                .build();
    }
}
