
package com.situation.simulator.mobileunit.config;

import java.time.Duration;
import java.util.Map;

public record SimulatorConfig(
        String natsUrl,
        String source,
        int mobileUnitCount,
        Duration updateInterval,
        double centerLatitude,
        double centerLongitude,
        double simulationRadiusMeters,
        double minSpeedKmh,
        double maxSpeedKmh,
        long randomSeed,
        long maxTicks) {

    public SimulatorConfig {

        if (natsUrl == null || natsUrl.isBlank()) {
            throw new IllegalArgumentException(
                    "NATS URL must not be empty");
        }

        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException(
                    "Simulator source must not be empty");
        }

        if (mobileUnitCount < 1 || mobileUnitCount > 10000) {
            throw new IllegalArgumentException(
                    "Mobile unit count must be between 1 and 10000");
        }

        if (updateInterval == null
                || updateInterval.compareTo(Duration.ofMillis(1)) < 0) {
            throw new IllegalArgumentException(
                    "Update interval must be at least one millisecond");
        }

        if (!Double.isFinite(centerLatitude)
                || centerLatitude <= -89.0
                || centerLatitude >= 89.0) {
            throw new IllegalArgumentException(
                    "Invalid center latitude");
        }

        if (!Double.isFinite(centerLongitude)
                || centerLongitude < -180.0
                || centerLongitude > 180.0) {
            throw new IllegalArgumentException(
                    "Invalid center longitude");
        }

        if (!Double.isFinite(simulationRadiusMeters)
                || simulationRadiusMeters <= 0.0
                || simulationRadiusMeters > 10000.0) {
            throw new IllegalArgumentException(
                    "Simulation radius must be between 0 and 10000 meters");
        }

        if (!Double.isFinite(minSpeedKmh)
                || !Double.isFinite(maxSpeedKmh)
                || minSpeedKmh < 0.0
                || maxSpeedKmh < minSpeedKmh
                || maxSpeedKmh > 200.0) {
            throw new IllegalArgumentException(
                    "Invalid speed range");
        }

        if (maxTicks < 0) {
                throw new IllegalArgumentException(
                 "Maximum ticks must not be negative");
        }
    }

    public static SimulatorConfig fromEnvironment() {
        return fromEnvironment(System.getenv());
    }

    public static SimulatorConfig fromEnvironment(
            Map<String, String> environment) {

        return new SimulatorConfig(
                environment.getOrDefault(
                        "NATS_URL",
                        "nats://127.0.0.1:4222"),

                environment.getOrDefault(
                        "SIMULATOR_SOURCE",
                        "mobile-unit-simulator"),

                Integer.parseInt(environment.getOrDefault(
                        "MOBILE_UNIT_COUNT", "10")),

                Duration.ofMillis(Long.parseLong(
                        environment.getOrDefault(
                                "UPDATE_INTERVAL_MS", "1000"))),

                Double.parseDouble(environment.getOrDefault(
                        "CENTER_LATITUDE", "62.2426")),

                Double.parseDouble(environment.getOrDefault(
                        "CENTER_LONGITUDE", "25.7473")),

                Double.parseDouble(environment.getOrDefault(
                        "SIMULATION_RADIUS_METERS", "3000")),

                Double.parseDouble(environment.getOrDefault(
                        "MIN_SPEED_KMH", "10")),

                Double.parseDouble(environment.getOrDefault(
                        "MAX_SPEED_KMH", "60")),

                Long.parseLong(environment.getOrDefault(
                        "RANDOM_SEED", "42")),

                Long.parseLong(environment.getOrDefault(
                        "MAX_TICKS", "0"))

        );
    }
}