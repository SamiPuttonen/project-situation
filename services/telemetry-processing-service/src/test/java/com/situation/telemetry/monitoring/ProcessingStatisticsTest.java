package com.situation.telemetry.monitoring;

import com.situation.telemetry.messaging.MessageHandlingResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ProcessingStatisticsTest {

    private ProcessingStatistics statistics;

    @BeforeEach
    void setUp() {

        statistics = new ProcessingStatistics();
    }

    // STAT-001
    @Test
    void shouldInitializeAllCountersToZero() {

        var snapshot = statistics.snapshot();

        assertAll(
                () -> assertEquals(0, snapshot.fetchedBatches()),
                () -> assertEquals(0, snapshot.receivedMessages()),
                () -> assertEquals(0, snapshot.acknowledgedMessages()),
                () -> assertEquals(0, snapshot.retryRequestedMessages()),
                () -> assertEquals(0, snapshot.terminatedMessages()),
                () -> assertEquals(0, snapshot.fetchFailures()),
                () -> assertEquals(0, snapshot.handlingFailures())
        );
    }

    // STAT-002
    @Test
    void shouldRecordNonEmptyBatches() {

        statistics.recordFetchedBatch(10);
        statistics.recordFetchedBatch(5);

        var snapshot = statistics.snapshot();

        assertEquals(2, snapshot.fetchedBatches());
        assertEquals(15, snapshot.receivedMessages());
    }

    // STAT-003
    @Test
    void shouldIgnoreEmptyBatch() {

        statistics.recordFetchedBatch(0);

        var snapshot = statistics.snapshot();

        assertEquals(0, snapshot.fetchedBatches());
        assertEquals(0, snapshot.receivedMessages());
    }

    // STAT-004
    @Test
    void shouldRejectNegativeBatchSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> statistics.recordFetchedBatch(-1)
        );

        assertEquals(0, statistics.snapshot().fetchedBatches());
        assertEquals(0, statistics.snapshot().receivedMessages());
    }

    // STAT-005
    @Test
    void shouldRecordAcknowledgedMessage() {

        statistics.recordHandlingResult(
                MessageHandlingResult.ACKNOWLEDGED
        );

        var snapshot = statistics.snapshot();

        assertEquals(1, snapshot.acknowledgedMessages());
        assertEquals(0, snapshot.retryRequestedMessages());
        assertEquals(0, snapshot.terminatedMessages());
    }

    // STAT-006
    @Test
    void shouldRecordRetryRequestedMessage() {

        statistics.recordHandlingResult(
                MessageHandlingResult.RETRY_REQUESTED
        );

        var snapshot = statistics.snapshot();

        assertEquals(0, snapshot.acknowledgedMessages());
        assertEquals(1, snapshot.retryRequestedMessages());
        assertEquals(0, snapshot.terminatedMessages());
    }

    // STAT-007
    @Test
    void shouldRecordTerminatedMessage() {

        statistics.recordHandlingResult(
                MessageHandlingResult.TERMINATED
        );

        var snapshot = statistics.snapshot();

        assertEquals(0, snapshot.acknowledgedMessages());
        assertEquals(0, snapshot.retryRequestedMessages());
        assertEquals(1, snapshot.terminatedMessages());
    }

    // STAT-008
    @Test
    void shouldRecordFetchFailures() {

        statistics.recordFetchFailure();
        statistics.recordFetchFailure();

        assertEquals(
                2,
                statistics.snapshot().fetchFailures()
        );
    }

    // STAT-009
    @Test
    void shouldRecordHandlingFailures() {

        statistics.recordHandlingFailure();
        statistics.recordHandlingFailure();

        assertEquals(
                2,
                statistics.snapshot().handlingFailures()
        );
    }

    // STAT-010
    @Test
    void shouldRejectNullHandlingResult() {

        assertThrows(
                NullPointerException.class,
                () -> statistics.recordHandlingResult(null)
        );

        assertEquals(
                0,
                statistics.snapshot().handledMessages()
        );
    }

    // STAT-011
    @Test
    void shouldPreservePreviousSnapshot() {

        statistics.recordFetchedBatch(10);

        statistics.recordHandlingResult(
                MessageHandlingResult.ACKNOWLEDGED
        );

        var firstSnapshot = statistics.snapshot();

        statistics.recordFetchedBatch(5);

        statistics.recordHandlingResult(
                MessageHandlingResult.ACKNOWLEDGED
        );

        var secondSnapshot = statistics.snapshot();

        assertAll(
                () -> assertEquals(1, firstSnapshot.fetchedBatches()),
                () -> assertEquals(10, firstSnapshot.receivedMessages()),
                () -> assertEquals(1, firstSnapshot.acknowledgedMessages()),
                () -> assertEquals(2, secondSnapshot.fetchedBatches()),
                () -> assertEquals(15, secondSnapshot.receivedMessages()),
                () -> assertEquals(2, secondSnapshot.acknowledgedMessages())
        );
    }

    // STAT-012
    @Test
    void shouldCalculateAcknowledgmentRate() {

        statistics.recordFetchedBatch(4);

        statistics.recordHandlingResult(
                MessageHandlingResult.ACKNOWLEDGED
        );

        statistics.recordHandlingResult(
                MessageHandlingResult.ACKNOWLEDGED
        );

        statistics.recordHandlingResult(
                MessageHandlingResult.ACKNOWLEDGED
        );

        statistics.recordHandlingResult(
                MessageHandlingResult.RETRY_REQUESTED
        );

        assertEquals(
                75.0,
                statistics.snapshot().acknowledgmentRate(),
                0.0001
        );
    }

    // STAT-013
    @Test
    void shouldReturnZeroRateWithoutHandledMessages() {

        assertEquals(
                0.0,
                statistics.snapshot().acknowledgmentRate(),
                0.0001
        );
    }

    // STAT-014
    @Test
    void shouldSupportConcurrentCounterUpdates()
            throws Exception {

        int threadCount = 8;
        int iterationsPerThread = 10_000;

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        CountDownLatch readyLatch =
                new CountDownLatch(threadCount);

        CountDownLatch startLatch =
                new CountDownLatch(1);

        List<Future<?>> futures = new ArrayList<>();

        try {

            for (int i = 0; i < threadCount; i++) {

                futures.add(executor.submit(() -> {

                    readyLatch.countDown();

                    startLatch.await();

                    for (int j = 0; j < iterationsPerThread; j++) {

                        statistics.recordFetchedBatch(4);

                        statistics.recordHandlingResult(
                                MessageHandlingResult.ACKNOWLEDGED
                        );

                        statistics.recordHandlingResult(
                                MessageHandlingResult.RETRY_REQUESTED
                        );

                        statistics.recordHandlingResult(
                                MessageHandlingResult.TERMINATED
                        );

                        statistics.recordFetchFailure();
                        statistics.recordHandlingFailure();
                    }

                    return null;
                }));
            }

            assertTrue(
                    readyLatch.await(10, TimeUnit.SECONDS),
                    "Worker threads did not become ready"
            );

            startLatch.countDown();

            for (Future<?> future : futures) {

                future.get(15, TimeUnit.SECONDS);
            }

            long expected =
                    (long) threadCount * iterationsPerThread;

            var snapshot = statistics.snapshot();

            assertAll(
                    () -> assertEquals(expected, snapshot.fetchedBatches()),
                    () -> assertEquals(expected * 4, snapshot.receivedMessages()),
                    () -> assertEquals(expected, snapshot.acknowledgedMessages()),
                    () -> assertEquals(expected, snapshot.retryRequestedMessages()),
                    () -> assertEquals(expected, snapshot.terminatedMessages()),
                    () -> assertEquals(expected, snapshot.fetchFailures()),
                    () -> assertEquals(expected, snapshot.handlingFailures()),
                    () -> assertEquals(expected * 3, snapshot.handledMessages()),
                    () -> assertEquals(expected * 4, snapshot.accountedMessages())
            );

        } finally {

            startLatch.countDown();

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            5,
                            TimeUnit.SECONDS
                    ),
                    "Executor did not terminate"
            );
        }
    }

    // STAT-015
    @Test
    void shouldCalculateHandledAndAccountedMessages() {

        statistics.recordFetchedBatch(4);

        statistics.recordHandlingResult(
                MessageHandlingResult.ACKNOWLEDGED
        );

        statistics.recordHandlingResult(
                MessageHandlingResult.RETRY_REQUESTED
        );

        statistics.recordHandlingResult(
                MessageHandlingResult.TERMINATED
        );

        statistics.recordHandlingFailure();

        var snapshot = statistics.snapshot();

        assertEquals(3, snapshot.handledMessages());
        assertEquals(4, snapshot.accountedMessages());
        assertEquals(
                snapshot.receivedMessages(),
                snapshot.accountedMessages()
        );
    }
}
