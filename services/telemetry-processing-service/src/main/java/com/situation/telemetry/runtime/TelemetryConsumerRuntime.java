package com.situation.telemetry.runtime;

import com.situation.telemetry.config.RuntimeProperties;
import com.situation.telemetry.messaging.TelemetryConsumer;
import com.situation.telemetry.messaging.TelemetryMessageHandler;
import com.situation.telemetry.monitoring.ProcessingStatistics;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public final class TelemetryConsumerRuntime
        implements SmartLifecycle {

    private static final Logger log =
            LoggerFactory.getLogger(
                    TelemetryConsumerRuntime.class
            );

    private static final String WORKER_THREAD_NAME =
            "telemetry-consumer-worker";

    private final TelemetryConsumer consumer;

    private final TelemetryMessageHandler messageHandler;

    private final ProcessingStatistics statistics;

    private final RuntimeProperties properties;

    private TelemetryConsumerWorker worker;

    private Thread workerThread;

    public TelemetryConsumerRuntime(
            TelemetryConsumer consumer,
            TelemetryMessageHandler messageHandler,
            ProcessingStatistics statistics,
            RuntimeProperties properties
    ) {

        this.consumer = consumer;
        this.messageHandler = messageHandler;
        this.statistics = statistics;
        this.properties = properties;
    }

    @Override
    public synchronized void start() {

        if (isRunning()) {

            log.debug(
                    "Telemetry consumer runtime is already running"
            );

            return;
        }

        worker = new TelemetryConsumerWorker(
                consumer,
                messageHandler,
                statistics,
                properties
        );

        workerThread = Thread.ofPlatform()
                .name(WORKER_THREAD_NAME)
                .daemon(false)
                .unstarted(worker);

        workerThread.setUncaughtExceptionHandler(
                (thread, exception) -> log.error(
                        "Telemetry consumer worker terminated "
                                + "unexpectedly: thread={}",
                        thread.getName(),
                        exception
                )
        );

        workerThread.start();

        log.info(
                "Telemetry consumer runtime started: thread={}",
                workerThread.getName()
        );
    }


@Override
public void stop() {

    Thread threadToStop = requestWorkerStop();

    if (threadToStop == null) {
        return;
    }

    awaitWorkerTermination(threadToStop);
}

@Override
public void stop(Runnable callback) {

    Thread threadToStop = requestWorkerStop();

    if (threadToStop == null) {

        callback.run();

        return;
    }

    Thread.ofPlatform()
            .name("telemetry-consumer-shutdown")
            .daemon(true)
            .start(() -> {

                awaitWorkerTermination(threadToStop);

                try {

                    threadToStop.join();

                    clearTerminatedWorker(threadToStop);

                    callback.run();

                } catch (InterruptedException exception) {

                    Thread.currentThread().interrupt();

                    log.warn(
                            "Interrupted while waiting for "
                                    + "lifecycle shutdown completion"
                    );
                }
            });
}

    @Override
    public synchronized boolean isRunning() {

        return workerThread != null
                && workerThread.isAlive();
    }

    @Override
    public boolean isAutoStartup() {

        return properties.autoStartup();
    }

    @Override
    public int getPhase() {

        return Integer.MAX_VALUE;
    }

private synchronized Thread requestWorkerStop() {

    if (workerThread == null) {
        return null;
    }

    worker.requestStop();

    return workerThread;
}


private void awaitWorkerTermination(Thread threadToStop) {

    if (Thread.currentThread() == threadToStop) {
        return;
    }

    log.info("Stopping telemetry consumer runtime");

    try {

        threadToStop.join(
                properties.shutdownTimeout()
        );

        if (threadToStop.isAlive()) {

            log.warn(
                    "Graceful shutdown timeout exceeded. "
                            + "Interrupting consumer worker"
            );

            threadToStop.interrupt();

            threadToStop.join(
                    Duration.ofSeconds(2)
            );
        }

    } catch (InterruptedException exception) {

        threadToStop.interrupt();

        Thread.currentThread().interrupt();

        log.warn(
                "Interrupted while waiting for "
                        + "consumer worker shutdown"
        );
    }

    if (threadToStop.isAlive()) {

        log.error(
                "Telemetry consumer worker did not terminate"
        );

        return;
    }

    clearTerminatedWorker(threadToStop);

    log.info("Telemetry consumer runtime stopped");
}

private synchronized void clearTerminatedWorker(
        Thread terminatedThread
) {

    if (workerThread == terminatedThread
            && !terminatedThread.isAlive()) {

        worker = null;
        workerThread = null;
    }
}

}
