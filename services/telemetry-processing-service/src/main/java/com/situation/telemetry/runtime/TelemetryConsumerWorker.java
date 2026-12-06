package com.situation.telemetry.runtime;

import com.situation.telemetry.config.RuntimeProperties;
import com.situation.telemetry.messaging.TelemetryConsumer;
import com.situation.telemetry.messaging.TelemetryMessageHandler;
import com.situation.telemetry.monitoring.ProcessingStatistics;

import io.nats.client.Message;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

public final class TelemetryConsumerWorker implements Runnable {

    private static final Logger log =
            LoggerFactory.getLogger(
                    TelemetryConsumerWorker.class
            );

    private static final Duration EMPTY_BATCH_DELAY =
            Duration.ofMillis(100);

    private final TelemetryConsumer consumer;

    private final TelemetryMessageHandler messageHandler;

    private final ProcessingStatistics statistics;

    private final RuntimeProperties properties;

    private final AtomicBoolean stopRequested =
            new AtomicBoolean(false);

    private final AtomicBoolean started =
            new AtomicBoolean(false);

    public TelemetryConsumerWorker(
            TelemetryConsumer consumer,
            TelemetryMessageHandler messageHandler,
            ProcessingStatistics statistics,
            RuntimeProperties properties
    ) {

        this.consumer = Objects.requireNonNull(consumer);

        this.messageHandler =
                Objects.requireNonNull(messageHandler);

        this.statistics =
                Objects.requireNonNull(statistics);

        this.properties =
                Objects.requireNonNull(properties);
    }

    @Override
    public void run() {

        if (!started.compareAndSet(false, true)) {

            throw new IllegalStateException(
                    "Consumer worker can only be started once"
            );
        }

        log.info("Telemetry consumer worker started");

        try {

            while (shouldContinue()) {

                List<Message> messages;

                try {

                    messages = consumer.fetch();

                } catch (IOException | RuntimeException exception) {

                    statistics.recordFetchFailure();

                    log.warn(
                            "Failed to fetch telemetry messages. "
                                    + "Retry backoff={}",
                            properties.failureBackoff(),
                            exception
                    );

                    if (shouldContinue()) {

                        Thread.sleep(
                                properties.failureBackoff()
                        );
                    }

                    continue;
                }

                statistics.recordFetchedBatch(
                        messages.size()
                );

                if (messages.isEmpty()) {

                    if (shouldContinue()) {

                        Thread.sleep(EMPTY_BATCH_DELAY);
                    }

                    continue;
                }

                processBatch(messages);
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            log.info(
                    "Telemetry consumer worker interrupted"
            );

        } finally {

            log.info(
                    "Telemetry consumer worker stopped. "
                            + "Statistics={}",
                    statistics.snapshot()
            );
        }
    }

    private void processBatch(List<Message> messages) {

        for (Message message : messages) {

            if (!shouldContinue()) {
                break;
            }

            try {

                var result = messageHandler.handle(message);

                statistics.recordHandlingResult(result);

            } catch (RuntimeException exception) {

                statistics.recordHandlingFailure();

                log.error(
                        "Unhandled telemetry message "
                                + "handling failure",
                        exception
                );
            }
        }
    }

    public void requestStop() {

        stopRequested.set(true);
    }

    public boolean isStopRequested() {

        return stopRequested.get();
    }

    private boolean shouldContinue() {

        return !stopRequested.get()
                && !Thread.currentThread().isInterrupted();
    }
}
