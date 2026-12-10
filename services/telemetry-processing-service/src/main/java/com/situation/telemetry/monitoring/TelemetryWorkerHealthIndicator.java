package com.situation.telemetry.monitoring;

import com.situation.telemetry.config.RuntimeProperties;
import com.situation.telemetry.runtime.TelemetryConsumerRuntime;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;

import org.springframework.stereotype.Component;

@Component("telemetryWorkerHealthIndicator")
public final class TelemetryWorkerHealthIndicator
        implements HealthIndicator {

    private final TelemetryConsumerRuntime runtime;

    private final RuntimeProperties properties;

    public TelemetryWorkerHealthIndicator(
            TelemetryConsumerRuntime runtime,
            RuntimeProperties properties
    ) {

        this.runtime = runtime;
        this.properties = properties;
    }

    @Override
    public Health health() {

        boolean running = runtime.isRunning();

        boolean autoStartup = properties.autoStartup();

        if (running) {

            return Health.up()
                    .withDetail("workerRunning", true)
                    .withDetail("autoStartup", autoStartup)
                    .withDetail("state", "RUNNING")
                    .build();
        }

        if (!autoStartup) {

            return Health.up()
                    .withDetail("workerRunning", false)
                    .withDetail("autoStartup", false)
                    .withDetail("state", "DISABLED")
                    .build();
        }

        return Health.down()
                .withDetail("workerRunning", false)
                .withDetail("autoStartup", true)
                .withDetail("state", "NOT_RUNNING")
                .build();
    }
}
