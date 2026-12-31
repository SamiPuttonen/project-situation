package com.situation.telemetry.messaging;

import com.google.protobuf.Timestamp;
import com.situation.contracts.common.v1.EventMetadata;
import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;
import com.situation.telemetry.persistence.MobileUnitState;
import com.situation.telemetry.persistence.MobileUnitStateRepository;
import com.situation.telemetry.processing.PersistentTelemetryEventProcessor;
import com.situation.telemetry.validation.TelemetryEventValidator;

import io.nats.client.Message;

import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PersistentTelemetryMessageHandlerTest {

    private static final String POSITION_SUBJECT =
            TelemetryEventDeserializer.POSITION_SUBJECT;

    private static final Duration RETRY_DELAY =
            Duration.ofSeconds(5);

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

    private final TelemetryMessageHandler handler =
            new TelemetryMessageHandler(
                    new TelemetryEventDeserializer(),
                    new TelemetryEventValidator(),
                    processor
            );

    // TXACK-001
    @Test
    void shouldCommitTransactionBeforeAcknowledgement() {

        prepareTransaction();

        Message message = createMessage(createValidEvent());

        var result = handler.handle(message);

        assertEquals(
                MessageHandlingResult.ACKNOWLEDGED,
                result
        );

        InOrder order = inOrder(
                transactionManager,
                repository,
                message
        );

        order.verify(transactionManager)
                .getTransaction(transactionTemplate);

        order.verify(repository)
                .upsert(expectedState());

        order.verify(transactionManager)
                .commit(transactionStatus);

        order.verify(message).ack();

        verify(message, never()).term();
        verify(message, never()).nakWithDelay(any(Duration.class));

        verify(transactionManager, never()).rollback(any());

        verifyNoMoreInteractions(
                transactionManager,
                repository
        );
    }

    // TXACK-002
    @Test
    void shouldRollbackBeforeNegativeAcknowledgement() {

        prepareTransaction();

        var failure = new DataIntegrityViolationException(
                "Simulated repository failure"
        );

        doThrow(failure)
                .when(repository)
                .upsert(any(MobileUnitState.class));

        Message message = createMessage(createValidEvent());

        assertRetryRequested(message);

        InOrder order = inOrder(
                transactionManager,
                repository,
                message
        );

        order.verify(transactionManager)
                .getTransaction(transactionTemplate);

        order.verify(repository)
                .upsert(expectedState());

        order.verify(transactionManager)
                .rollback(transactionStatus);

        order.verify(message).nakWithDelay(RETRY_DELAY);

        verify(transactionManager, never()).commit(any());

        verifyNoMoreInteractions(
                transactionManager,
                repository
        );
    }

    // TXACK-003
    @Test
    void shouldRequestRetryWhenTransactionCannotBegin() {

        var failure = new CannotCreateTransactionException(
                "Simulated transaction begin failure"
        );

        when(transactionManager.getTransaction(transactionTemplate))
                .thenThrow(failure);

        Message message = createMessage(createValidEvent());

        assertRetryRequested(message);

        InOrder order = inOrder(
                transactionManager,
                message
        );

        order.verify(transactionManager)
                .getTransaction(transactionTemplate);

        order.verify(message).nakWithDelay(RETRY_DELAY);

        verify(transactionManager, never()).commit(any());
        verify(transactionManager, never()).rollback(any());

        verifyNoInteractions(repository);
        verifyNoMoreInteractions(transactionManager);
    }

    // TXACK-004
    @Test
    void shouldRequestRetryWhenTransactionCommitFails() {

        prepareTransaction();

        var failure = new TransactionSystemException(
                "Simulated transaction commit failure"
        );

        doThrow(failure)
                .when(transactionManager)
                .commit(transactionStatus);

        Message message = createMessage(createValidEvent());

        assertRetryRequested(message);

        InOrder order = inOrder(
                transactionManager,
                repository,
                message
        );

        order.verify(transactionManager)
                .getTransaction(transactionTemplate);

        order.verify(repository)
                .upsert(expectedState());

        order.verify(transactionManager)
                .commit(transactionStatus);

        order.verify(message).nakWithDelay(RETRY_DELAY);

        verify(transactionManager, never()).rollback(any());

        verifyNoMoreInteractions(
                transactionManager,
                repository
        );
    }

    // TXACK-005
    @Test
    void shouldTerminateInvalidEventWithoutTransaction() {

        var event = createValidEvent().toBuilder()
                .clearLatitude()
                .build();

        Message message = createMessage(event);

        var result = handler.handle(message);

        assertEquals(
                MessageHandlingResult.TERMINATED,
                result
        );

        verify(message).term();
        verify(message, never()).ack();
        verify(message, never()).nakWithDelay(any(Duration.class));

        verifyNoInteractions(
                transactionManager,
                repository
        );
    }

    // TXACK-006
    @Test
    void shouldPropagateAcknowledgementFailureAfterCommit() {

        prepareTransaction();

        Message message = createMessage(createValidEvent());

        var failure = new IllegalStateException(
                "Simulated acknowledgement failure"
        );

        doThrow(failure).when(message).ack();

        var exception = assertThrows(
                IllegalStateException.class,
                () -> handler.handle(message)
        );

        assertSame(failure, exception);

        InOrder order = inOrder(
                transactionManager,
                repository,
                message
        );

        order.verify(transactionManager)
                .getTransaction(transactionTemplate);

        order.verify(repository)
                .upsert(expectedState());

        order.verify(transactionManager)
                .commit(transactionStatus);

        order.verify(message).ack();

        verify(message, never()).term();
        verify(message, never()).nakWithDelay(any(Duration.class));

        verify(transactionManager, never()).rollback(any());

        verifyNoMoreInteractions(
                transactionManager,
                repository
        );
    }

    private void prepareTransaction() {

        when(transactionManager.getTransaction(transactionTemplate))
                .thenReturn(transactionStatus);
    }

    private void assertRetryRequested(Message message) {

        var result = handler.handle(message);

        assertEquals(
                MessageHandlingResult.RETRY_REQUESTED,
                result
        );

        verify(message).nakWithDelay(RETRY_DELAY);
        verify(message, never()).ack();
        verify(message, never()).term();
    }

    private static Message createMessage(
            MobileUnitPositionEvent event
    ) {

        Message message = mock(Message.class);

        when(message.getSubject())
                .thenReturn(POSITION_SUBJECT);

        when(message.getData())
                .thenReturn(event.toByteArray());

        return message;
    }

    private static MobileUnitState expectedState() {

        return new MobileUnitState(
                UNIT_ID,
                LATITUDE,
                LONGITUDE,
                ALTITUDE,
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
                .setSource("telemetry-transaction-ack-unit-test")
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
