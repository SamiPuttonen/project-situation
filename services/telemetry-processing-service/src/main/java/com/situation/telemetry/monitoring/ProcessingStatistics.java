package com.situation.telemetry.monitoring;

import com.situation.telemetry.messaging.MessageHandlingResult;

import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

@Component
public final class ProcessingStatistics {

    private final AtomicLong fetchedBatches =
            new AtomicLong();

    private final AtomicLong receivedMessages =
            new AtomicLong();

    private final AtomicLong acknowledgedMessages =
            new AtomicLong();

    private final AtomicLong retryRequestedMessages =
            new AtomicLong();

    private final AtomicLong terminatedMessages =
            new AtomicLong();

    private final AtomicLong fetchFailures =
            new AtomicLong();

    private final AtomicLong handlingFailures =
            new AtomicLong();

    public void recordFetchedBatch(int messageCount) {

        if (messageCount < 0) {

            throw new IllegalArgumentException(
                    "Message count must not be negative"
            );
        }

        if (messageCount == 0) {
            return;
        }

        fetchedBatches.incrementAndGet();

        receivedMessages.addAndGet(messageCount);
    }

    public void recordHandlingResult(
            MessageHandlingResult result
    ) {

        Objects.requireNonNull(
                result,
                "Handling result must not be null"
        );

        switch (result) {

            case ACKNOWLEDGED ->
                    acknowledgedMessages.incrementAndGet();

            case RETRY_REQUESTED ->
                    retryRequestedMessages.incrementAndGet();

            case TERMINATED ->
                    terminatedMessages.incrementAndGet();
        }
    }

    public void recordFetchFailure() {

        fetchFailures.incrementAndGet();
    }

    public void recordHandlingFailure() {

        handlingFailures.incrementAndGet();
    }

    public ProcessingStatisticsSnapshot snapshot() {

        return new ProcessingStatisticsSnapshot(
                fetchedBatches.get(),
                receivedMessages.get(),
                acknowledgedMessages.get(),
                retryRequestedMessages.get(),
                terminatedMessages.get(),
                fetchFailures.get(),
                handlingFailures.get()
        );
    }
}
