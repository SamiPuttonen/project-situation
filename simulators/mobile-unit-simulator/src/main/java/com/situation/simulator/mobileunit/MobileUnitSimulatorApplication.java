
package com.situation.simulator.mobileunit;

import com.situation.simulator.mobileunit.config.SimulatorConfig;
import com.situation.simulator.mobileunit.simulation.SimulationEngine;
import com.situation.simulator.mobileunit.telemetry.TelemetryEventFactory;
import com.situation.simulator.mobileunit.messaging.JetStreamTelemetryPublisher;
import com.situation.simulator.mobileunit.messaging.TelemetryPublisher;
import com.situation.simulator.mobileunit.runtime.SimulatorRuntime;

import io.nats.client.Connection;
import io.nats.client.Nats;
import io.nats.client.Options;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class MobileUnitSimulatorApplication {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    MobileUnitSimulatorApplication.class);

    private MobileUnitSimulatorApplication() {
    }

    public static void main(String[] args) throws Exception {

        LOGGER.info(
                "Starting Project SITUATION Mobile Unit Simulator");

        SimulatorConfig config =
                SimulatorConfig.fromEnvironment();

        SimulationEngine simulationEngine =
                new SimulationEngine(config);

        TelemetryEventFactory eventFactory =
                new TelemetryEventFactory(config.source());

        Options options = new Options.Builder()
                .server(config.natsUrl())
                .connectionName("mobile-unit-simulator")
                .connectionTimeout(Duration.ofSeconds(5))
                .build();

        CountDownLatch shutdownComplete =
                new CountDownLatch(1);

        Thread shutdownHook = null;

        try (Connection connection = Nats.connect(options)) {

            LOGGER.info("NATS connection status: {}",
                    connection.getStatus());

            var streamInfo = connection.jetStreamManagement()
                    .getStreamInfo("TELEMETRY");

            LOGGER.info("JetStream stream available: {}",
                    streamInfo.getConfiguration().getName());

            TelemetryPublisher publisher =
                    new JetStreamTelemetryPublisher(
                            connection.jetStream());

            SimulatorRuntime simulatorRuntime =
                    new SimulatorRuntime(
                            config,
                            simulationEngine,
                            eventFactory,
                            publisher);

            shutdownHook = new Thread(() -> {

                LOGGER.info("Shutdown requested");

                simulatorRuntime.stop();

                try {

                    if (!shutdownComplete.await(
                            15, TimeUnit.SECONDS)) {

                        LOGGER.warn(
                                "Graceful shutdown timed out");
                    }

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();
                }

            }, "simulator-shutdown");

            Runtime.getRuntime()
                    .addShutdownHook(shutdownHook);

            simulatorRuntime.run();

        } finally {

            shutdownComplete.countDown();

            if (shutdownHook != null) {

                try {

                    Runtime.getRuntime()
                            .removeShutdownHook(shutdownHook);

                } catch (IllegalStateException ignored) {

                    // JVM shutdown is already in progress.
                }
            }

            LOGGER.info("Mobile Unit Simulator stopped");
        }
    }
}
