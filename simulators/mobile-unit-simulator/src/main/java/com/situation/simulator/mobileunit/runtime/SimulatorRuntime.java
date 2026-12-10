package com.situation.simulator.mobileunit.runtime;

import com.situation.simulator.mobileunit.config.SimulatorConfig;
import com.situation.simulator.mobileunit.simulation.SimulationEngine;
import com.situation.simulator.mobileunit.telemetry.TelemetryEventFactory;
import com.situation.simulator.mobileunit.messaging.TelemetryPublisher;
import com.situation.simulator.mobileunit.messaging.TelemetryPublishException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

public final class SimulatorRuntime {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(SimulatorRuntime.class);

    private final SimulatorConfig config;
    private final SimulationEngine simulationEngine;
    private final TelemetryEventFactory eventFactory;
    private final TelemetryPublisher publisher;

    private final AtomicBoolean running =
            new AtomicBoolean(true);

    private long completedTicks;
    private long acknowledgedEvents;
    private long duplicateEvents;

    public SimulatorRuntime(
            SimulatorConfig config,
            SimulationEngine simulationEngine,
            TelemetryEventFactory eventFactory,
            TelemetryPublisher publisher) {

        this.config = Objects.requireNonNull(config);
        this.simulationEngine =
                Objects.requireNonNull(simulationEngine);
        this.eventFactory =
                Objects.requireNonNull(eventFactory);
        this.publisher = Objects.requireNonNull(publisher);
    }

    public void run()
            throws TelemetryPublishException,
                   InterruptedException {

        LOGGER.info(
                "Simulator runtime started: units={} "
                        + "interval={} ms maxTicks={}",
                config.mobileUnitCount(),
                config.updateInterval().toMillis(),
                config.maxTicks());

        try {

            while (running.get() && !maximumTicksReached()) {

                long startedAt = System.nanoTime();

                if (!executeTick()) {
                    break;
                }

                completedTicks++;

                LOGGER.info(
                        "Simulation tick completed: tick={} "
                                + "acknowledgedEvents={} "
                                + "duplicates={}",
                        completedTicks,
                        acknowledgedEvents,
                        duplicateEvents);

                if (running.get() && !maximumTicksReached()) {

                    long elapsedNanos =
                            System.nanoTime() - startedAt;

                    long remainingNanos =
                            config.updateInterval().toNanos()
                                    - elapsedNanos;

                    if (remainingNanos > 0) {

                        Thread.sleep(
                                remainingNanos / 1_000_000,
                                (int) (remainingNanos
                                        % 1_000_000));
                    }
                }
            }

        } finally {

            running.set(false);

            LOGGER.info(
                    "Simulator runtime stopped: "
                            + "completedTicks={} "
                            + "acknowledgedEvents={} "
                            + "duplicates={}",
                    completedTicks,
                    acknowledgedEvents,
                    duplicateEvents);
        }
    }

    private boolean executeTick()
            throws TelemetryPublishException {

        var units = simulationEngine.tick(
                config.updateInterval());

        Instant observationTime = Instant.now();

        for (var unit : units) {

            if (!running.get()) {
                return false;
            }

            var event = eventFactory.createPositionEvent(
                    unit, observationTime);

            var result = publisher.publish(event);

            acknowledgedEvents++;

            if (result.duplicate()) {
                duplicateEvents++;
            }

            LOGGER.debug(
                    "Published position: unit={} "
                            + "eventId={} sequence={}",
                    unit.id(),
                    event.getMetadata().getEventId(),
                    result.sequence());
        }

        return true;
    }

    private boolean maximumTicksReached() {

        return config.maxTicks() > 0
                && completedTicks >= config.maxTicks();
    }

    public void stop() {

        running.set(false);
    }
}