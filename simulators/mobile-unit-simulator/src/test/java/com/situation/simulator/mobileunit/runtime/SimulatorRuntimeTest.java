package com.situation.simulator.mobileunit.runtime;

import com.situation.simulator.mobileunit.config.SimulatorConfig;
import com.situation.simulator.mobileunit.messaging.PublishResult;
import com.situation.simulator.mobileunit.messaging.TelemetryPublisher;
import com.situation.simulator.mobileunit.messaging.TelemetryPublishException;
import com.situation.simulator.mobileunit.simulation.SimulationEngine;
import com.situation.simulator.mobileunit.telemetry.TelemetryEventFactory;
import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(5)
class SimulatorRuntimeTest {

    @Test
    void shouldPublishConfiguredNumberOfEvents()
            throws Exception {

        var config = createConfig(3, 5);

        List<MobileUnitPositionEvent> events =
                new ArrayList<>();

        TelemetryPublisher publisher = event -> {

            events.add(event);

            return new PublishResult(
                    "TELEMETRY", events.size(), false);
        };

        var runtime = createRuntime(config, publisher);

        runtime.run();

        assertEquals(15, events.size());
    }

    @Test
    void shouldPublishUniqueEventIdentifiers()
            throws Exception {

        var config = createConfig(3, 5);

        List<MobileUnitPositionEvent> events =
                new ArrayList<>();

        TelemetryPublisher publisher = event -> {

            events.add(event);

            return new PublishResult(
                    "TELEMETRY", events.size(), false);
        };

        createRuntime(config, publisher).run();

        long uniqueEventIds = events.stream()
                .map(event -> event.getMetadata().getEventId())
                .distinct()
                .count();

        assertEquals(15, events.size());
        assertEquals(15, uniqueEventIds);
    }

    @Test
    void shouldUseSameObservationTimestampWithinTick()
            throws Exception {

        var config = createConfig(3, 1);

        List<MobileUnitPositionEvent> events =
                new ArrayList<>();

        TelemetryPublisher publisher = event -> {

            events.add(event);

            return new PublishResult(
                    "TELEMETRY", events.size(), false);
        };

        createRuntime(config, publisher).run();

        assertEquals(3, events.size());

        long distinctTimestamps = events.stream()
                .map(event -> event.getMetadata().getOccurredAt())
                .distinct()
                .count();

        assertEquals(1, distinctTimestamps);
    }

    @Test
    void shouldNotPublishWhenStoppedBeforeExecution()
            throws Exception {

        var config = createConfig(3, 5);

        TelemetryPublisher publisher = event -> {

            fail("No event should be published");

            return new PublishResult(
                    "TELEMETRY", 1, false);
        };

        var runtime = createRuntime(config, publisher);

        runtime.stop();
        runtime.run();
    }

    @Test
    void shouldStopContinuousExecutionOnRequest()
            throws Exception {

        var config = createConfig(3, 0);

        List<MobileUnitPositionEvent> events =
                new ArrayList<>();

        AtomicReference<SimulatorRuntime> runtimeReference =
                new AtomicReference<>();

        TelemetryPublisher publisher = event -> {

            events.add(event);

            if (events.size() == 4) {

                runtimeReference.get().stop();
            }

            return new PublishResult(
                    "TELEMETRY", events.size(), false);
        };

        var runtime = createRuntime(config, publisher);

        runtimeReference.set(runtime);

        runtime.run();

        assertEquals(4, events.size());
    }

    @Test
    void shouldPropagatePublishingFailure() {

        var config = createConfig(3, 5);

        TelemetryPublisher publisher = event -> {

            throw new TelemetryPublishException(
                    "Simulated publishing failure",
                    new IOException("Connection unavailable"));
        };

        var runtime = createRuntime(config, publisher);

        var exception = assertThrows(
                TelemetryPublishException.class,
                runtime::run);

        assertEquals(
                "Simulated publishing failure",
                exception.getMessage());

        assertInstanceOf(
                IOException.class, exception.getCause());
    }

    @Test
    void shouldAcceptDuplicatePublishAcknowledgement()
            throws Exception {

        var config = createConfig(1, 1);

        List<MobileUnitPositionEvent> events =
                new ArrayList<>();

        TelemetryPublisher publisher = event -> {

            events.add(event);

            return new PublishResult(
                    "TELEMETRY", 1, true);
        };

        assertDoesNotThrow(
                () -> createRuntime(config, publisher).run());

        assertEquals(1, events.size());
    }

    private static SimulatorConfig createConfig(
            int unitCount, long maxTicks) {

        return SimulatorConfig.fromEnvironment(
                Map.of(
                        "MOBILE_UNIT_COUNT",
                        Integer.toString(unitCount),
                        "UPDATE_INTERVAL_MS", "1",
                        "MAX_TICKS",
                        Long.toString(maxTicks)));
    }

    private static SimulatorRuntime createRuntime(
            SimulatorConfig config,
            TelemetryPublisher publisher) {

        return new SimulatorRuntime(
                config,
                new SimulationEngine(config),
                new TelemetryEventFactory(config.source()),
                publisher);
    }
}