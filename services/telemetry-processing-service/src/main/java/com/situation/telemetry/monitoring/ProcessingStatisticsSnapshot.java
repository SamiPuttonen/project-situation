package com.situation.telemetry.monitoring;

public record ProcessingStatisticsSnapshot(
        long fetchedBatches,
        long receivedMessages,
        long acknowledgedMessages,
        long retryRequestedMessages,
        long terminatedMessages,
        long fetchFailures,
        long handlingFailures
) {

    public long handledMessages() {

        return acknowledgedMessages
                + retryRequestedMessages
                + terminatedMessages;
    }

    public long accountedMessages() {

        return handledMessages()
                + handlingFailures;
    }

    public double acknowledgmentRate() {

        long handled = handledMessages();

        if (handled == 0) {
            return 0.0;
        }

        return 100.0 * acknowledgedMessages / handled;
    }
}
