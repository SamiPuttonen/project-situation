package com.situation.telemetry.runtime;

import com.situation.telemetry.config.RuntimeProperties;
import com.situation.telemetry.messaging.MessageHandlingResult;
import com.situation.telemetry.messaging.TelemetryConsumer;
import com.situation.telemetry.messaging.TelemetryMessageHandler;
import com.situation.telemetry.monitoring.ProcessingStatistics;

import io.nats.client.Message;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Timeout(5)
class TelemetryConsumerWorkerTest {

    private TelemetryConsumer consumer;

    private TelemetryMessageHandler messageHandler;

    private ProcessingStatistics statistics;

    private TelemetryConsumerWorker worker;

    @BeforeEach
    void setUp() {

        consumer = mock(TelemetryConsumer.class);

        messageHandler =
                mock(TelemetryMessageHandler.class);

        statistics = new ProcessingStatistics();

        RuntimeProperties properties =
                new RuntimeProperties(
                        false,
                        Duration.ofMillis(1),
                        Duration.ofSeconds(2)
                );

        worker = new TelemetryConsumerWorker(
                consumer,
                messageHandler,
                statistics,
                properties
        );
    }

    // WORK-001
    @Test
    void shouldProcessFetchedMessages()
            throws Exception {

        Message first = mock(Message.class);
        Message second = mock(Message.class);

        when(consumer.fetch())
                .thenReturn(List.of(first, second))
                .thenAnswer(invocation -> {

                    worker.requestStop();

                    return List.of();
                });

        when(messageHandler.handle(first))
                .thenReturn(
                        MessageHandlingResult.ACKNOWLEDGED
                );

        when(messageHandler.handle(second))
                .thenReturn(
                        MessageHandlingResult.ACKNOWLEDGED
                );

        worker.run();

        var order = inOrder(messageHandler);

        order.verify(messageHandler).handle(first);
        order.verify(messageHandler).handle(second);

        verify(consumer, times(2)).fetch();

        assertEquals(
                2,
                statistics.snapshot().acknowledgedMessages()
        );
    }

    // WORK-002
    @Test
    void shouldRecordBatchStatistics()
            throws Exception {

        Message first = mock(Message.class);
        Message second = mock(Message.class);

        when(consumer.fetch())
                .thenReturn(List.of(first, second))
                .thenAnswer(invocation -> {

                    worker.requestStop();

                    return List.of();
                });

        when(messageHandler.handle(any(Message.class)))
                .thenReturn(
                        MessageHandlingResult.ACKNOWLEDGED
                );

        worker.run();

        var snapshot = statistics.snapshot();

        assertEquals(1, snapshot.fetchedBatches());
        assertEquals(2, snapshot.receivedMessages());
        assertEquals(2, snapshot.accountedMessages());
    }

    // WORK-003
    @Test
    void shouldRecordAcknowledgment()
            throws Exception {

        processSingleMessage(
                MessageHandlingResult.ACKNOWLEDGED
        );

        var snapshot = statistics.snapshot();

        assertEquals(1, snapshot.acknowledgedMessages());
        assertEquals(0, snapshot.retryRequestedMessages());
        assertEquals(0, snapshot.terminatedMessages());
    }

    // WORK-004
    @Test
    void shouldRecordRetryRequest()
            throws Exception {

        processSingleMessage(
                MessageHandlingResult.RETRY_REQUESTED
        );

        var snapshot = statistics.snapshot();

        assertEquals(0, snapshot.acknowledgedMessages());
        assertEquals(1, snapshot.retryRequestedMessages());
        assertEquals(0, snapshot.terminatedMessages());
    }

    // WORK-005
    @Test
    void shouldRecordTermination()
            throws Exception {

        processSingleMessage(
                MessageHandlingResult.TERMINATED
        );

        var snapshot = statistics.snapshot();

        assertEquals(0, snapshot.acknowledgedMessages());
        assertEquals(0, snapshot.retryRequestedMessages());
        assertEquals(1, snapshot.terminatedMessages());
    }

    // WORK-006
    @Test
    void shouldRecoverFromFetchIOException()
            throws Exception {

        Message message = mock(Message.class);

        when(consumer.fetch())
                .thenThrow(
                        new IOException(
                                "Simulated connection failure"
                        )
                )
                .thenReturn(List.of(message));

        when(messageHandler.handle(message))
                .thenAnswer(invocation -> {

                    worker.requestStop();

                    return MessageHandlingResult.ACKNOWLEDGED;
                });

        worker.run();

        var snapshot = statistics.snapshot();

        assertEquals(1, snapshot.fetchFailures());
        assertEquals(1, snapshot.receivedMessages());
        assertEquals(1, snapshot.acknowledgedMessages());

        verify(consumer, times(2)).fetch();
    }

    // WORK-007
    @Test
    void shouldRecoverFromFetchRuntimeException()
            throws Exception {

        Message message = mock(Message.class);

        when(consumer.fetch())
                .thenThrow(
                        new IllegalStateException(
                                "Simulated fetch failure"
                        )
                )
                .thenReturn(List.of(message));

        when(messageHandler.handle(message))
                .thenAnswer(invocation -> {

                    worker.requestStop();

                    return MessageHandlingResult.ACKNOWLEDGED;
                });

        worker.run();

        var snapshot = statistics.snapshot();

        assertEquals(1, snapshot.fetchFailures());
        assertEquals(1, snapshot.acknowledgedMessages());

        verify(consumer, times(2)).fetch();
    }

    // WORK-008
    @Test
    void shouldContinueAfterHandlingFailure()
            throws Exception {

        Message first = mock(Message.class);
        Message second = mock(Message.class);

        when(consumer.fetch())
                .thenReturn(List.of(first, second));

        when(messageHandler.handle(first))
                .thenThrow(
                        new IllegalStateException(
                                "Simulated ACK failure"
                        )
                );

        when(messageHandler.handle(second))
                .thenAnswer(invocation -> {

                    worker.requestStop();

                    return MessageHandlingResult.ACKNOWLEDGED;
                });

        worker.run();

        var snapshot = statistics.snapshot();

        assertEquals(2, snapshot.receivedMessages());
        assertEquals(1, snapshot.handlingFailures());
        assertEquals(1, snapshot.acknowledgedMessages());
        assertEquals(2, snapshot.accountedMessages());

        verify(messageHandler).handle(first);
        verify(messageHandler).handle(second);

        verifyNoInteractions(first, second);
    }

    // WORK-009
    @Test
    void shouldContinueAfterEmptyBatch()
            throws Exception {

        Message message = mock(Message.class);

        when(consumer.fetch())
                .thenReturn(List.of())
                .thenReturn(List.of(message));

        when(messageHandler.handle(message))
                .thenAnswer(invocation -> {

                    worker.requestStop();

                    return MessageHandlingResult.ACKNOWLEDGED;
                });

        worker.run();

        var snapshot = statistics.snapshot();

        assertEquals(1, snapshot.fetchedBatches());
        assertEquals(1, snapshot.receivedMessages());
        assertEquals(1, snapshot.acknowledgedMessages());

        verify(consumer, times(2)).fetch();
    }

    // WORK-010
    @Test
    void shouldStopBeforeFirstFetch() {

        worker.requestStop();

        worker.run();

        assertTrue(worker.isStopRequested());

        verifyNoInteractions(
                consumer,
                messageHandler
        );

        assertEquals(
                0,
                statistics.snapshot().receivedMessages()
        );
    }

    // WORK-011
    @Test
    void shouldStopDuringBatchProcessing()
            throws Exception {

        Message first = mock(Message.class);
        Message second = mock(Message.class);
        Message third = mock(Message.class);

        when(consumer.fetch())
                .thenReturn(
                        List.of(first, second, third)
                );

        when(messageHandler.handle(first))
                .thenAnswer(invocation -> {

                    worker.requestStop();

                    return MessageHandlingResult.ACKNOWLEDGED;
                });

        worker.run();

        var snapshot = statistics.snapshot();

        assertEquals(3, snapshot.receivedMessages());
        assertEquals(1, snapshot.acknowledgedMessages());
        assertEquals(1, snapshot.accountedMessages());

        verify(messageHandler).handle(first);

        verify(messageHandler, never()).handle(second);
        verify(messageHandler, never()).handle(third);

        verifyNoInteractions(second, third);

        verify(consumer).fetch();
    }

    // WORK-012
    @Test
    void shouldExitWhenFetchIsInterrupted()
            throws Exception {

        when(consumer.fetch())
                .thenThrow(
                        new InterruptedException(
                                "Simulated interruption"
                        )
                );

        try {

            worker.run();

            verify(consumer).fetch();

            verifyNoInteractions(messageHandler);

            assertEquals(
                    0,
                    statistics.snapshot().fetchFailures()
            );

        } finally {

            Thread.interrupted();
        }
    }

    // WORK-013
    @Test
    void shouldRejectRepeatedExecution() {

        worker.requestStop();

        worker.run();

        assertThrows(
                IllegalStateException.class,
                worker::run
        );

        verifyNoInteractions(consumer);
    }

    // WORK-014
    @Test
    void shouldPreserveInterruptStatus()
            throws Exception {

        when(consumer.fetch())
                .thenThrow(
                        new InterruptedException(
                                "Simulated interruption"
                        )
                );

        try {

            worker.run();

            assertTrue(
                    Thread.currentThread().isInterrupted()
            );

        } finally {

            Thread.interrupted();
        }
    }

// WORK-015
@Test
void shouldStopAfterFetchFailureWhenStopRequested()
        throws Exception {

    when(consumer.fetch())
            .thenAnswer(invocation -> {

                worker.requestStop();

                throw new IOException(
                        "Fetch failed during shutdown"
                );
            });

    worker.run();

    var snapshot = statistics.snapshot();

    assertAll(
            () -> assertTrue(worker.isStopRequested()),
            () -> assertEquals(1, snapshot.fetchFailures()),
            () -> assertEquals(0, snapshot.fetchedBatches()),
            () -> assertEquals(0, snapshot.receivedMessages()),
            () -> assertEquals(0, snapshot.handlingFailures())
    );

    verify(consumer, times(1)).fetch();

    verifyNoInteractions(messageHandler);
}

// WORK-016
@Test
void shouldNotFetchWhenThreadIsAlreadyInterrupted() {

    try {

        Thread.currentThread().interrupt();

        worker.run();

        assertAll(
                () -> assertTrue(
                        Thread.currentThread().isInterrupted()),
                () -> assertFalse(worker.isStopRequested()),
                () -> assertEquals(
                        0, statistics.snapshot().fetchFailures()),
                () -> assertEquals(
                        0, statistics.snapshot().receivedMessages())
        );

        verifyNoInteractions(
                consumer,
                messageHandler
        );

    } finally {

        Thread.interrupted();
    }
}

    private void processSingleMessage(
            MessageHandlingResult result
    ) throws Exception {

        Message message = mock(Message.class);

        when(consumer.fetch())
                .thenReturn(List.of(message));

        when(messageHandler.handle(message))
                .thenAnswer(invocation -> {

                    worker.requestStop();

                    return result;
                });

        worker.run();

        verify(messageHandler).handle(message);
        verify(consumer).fetch();
    }
}
