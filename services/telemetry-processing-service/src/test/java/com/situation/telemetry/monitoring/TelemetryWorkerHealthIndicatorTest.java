package com.situation.telemetry.monitoring;

import com.situation.telemetry.config.RuntimeProperties;
import com.situation.telemetry.runtime.TelemetryConsumerRuntime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.boot.health.contributor.Status;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TelemetryWorkerHealthIndicatorTest {

    private TelemetryConsumerRuntime runtime;

    @BeforeEach
    void setUp() {

        runtime = mock(TelemetryConsumerRuntime.class);
    }

    // HEALTH-001
    @Test
    void shouldReportUpWhenWorkerIsRunning() {

        when(runtime.isRunning()).thenReturn(true);

        var indicator = createIndicator(true);

        var health = indicator.health();

        assertEquals(Status.UP, health.getStatus());

        assertEquals(
                true,
                health.getDetails().get("workerRunning")
        );

        assertEquals(
                true,
                health.getDetails().get("autoStartup")
        );

        assertEquals(
                "RUNNING",
                health.getDetails().get("state")
        );
    }

    // HEALTH-002
    @Test
    void shouldReportUpWhenWorkerIsDisabled() {

        when(runtime.isRunning()).thenReturn(false);

        var indicator = createIndicator(false);

        var health = indicator.health();

        assertEquals(Status.UP, health.getStatus());

        assertEquals(
                false,
                health.getDetails().get("workerRunning")
        );

        assertEquals(
                false,
                health.getDetails().get("autoStartup")
        );

        assertEquals(
                "DISABLED",
                health.getDetails().get("state")
        );
    }

    // HEALTH-003
    @Test
    void shouldReportUpWhenWorkerIsManuallyStarted() {

        when(runtime.isRunning()).thenReturn(true);

        var indicator = createIndicator(false);

        var health = indicator.health();

        assertEquals(Status.UP, health.getStatus());

        assertEquals(
                true,
                health.getDetails().get("workerRunning")
        );

        assertEquals(
                false,
                health.getDetails().get("autoStartup")
        );

        assertEquals(
                "RUNNING",
                health.getDetails().get("state")
        );
    }

    // HEALTH-004
    @Test
    void shouldReportDownWhenExpectedWorkerIsStopped() {

        when(runtime.isRunning()).thenReturn(false);

        var indicator = createIndicator(true);

        var health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());

        assertEquals(
                false,
                health.getDetails().get("workerRunning")
        );

        assertEquals(
                true,
                health.getDetails().get("autoStartup")
        );

        assertEquals(
                "NOT_RUNNING",
                health.getDetails().get("state")
        );
    }

    // HEALTH-005
    @Test
    void shouldReflectWorkerFailure() {

        when(runtime.isRunning())
                .thenReturn(true, false);

        var indicator = createIndicator(true);

        assertEquals(
                Status.UP,
                indicator.health().getStatus()
        );

        assertEquals(
                Status.DOWN,
                indicator.health().getStatus()
        );
    }

    // HEALTH-006
    @Test
    void shouldReflectWorkerRecovery() {

        when(runtime.isRunning())
                .thenReturn(false, true);

        var indicator = createIndicator(true);

        assertEquals(
                Status.DOWN,
                indicator.health().getStatus()
        );

        assertEquals(
                Status.UP,
                indicator.health().getStatus()
        );
    }

    private TelemetryWorkerHealthIndicator createIndicator(
            boolean autoStartup
    ) {

        RuntimeProperties properties =
                new RuntimeProperties(
                        autoStartup,
                        Duration.ofSeconds(2),
                        Duration.ofSeconds(15)
                );

        return new TelemetryWorkerHealthIndicator(
                runtime,
                properties
        );
    }
}
