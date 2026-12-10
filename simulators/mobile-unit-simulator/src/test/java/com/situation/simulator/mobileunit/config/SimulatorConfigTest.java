package com.situation.simulator.mobileunit.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SimulatorConfigTest {

    @Test
    void shouldLoadDefaultConfiguration() {

        var config = SimulatorConfig.fromEnvironment(
                Map.of());

        assertAll(
                () -> assertEquals(
                        "nats://127.0.0.1:4222",
                        config.natsUrl()),
                () -> assertEquals(
                        "mobile-unit-simulator",
                        config.source()),
                () -> assertEquals(
                        10, config.mobileUnitCount()),
                () -> assertEquals(
                        Duration.ofSeconds(1),
                        config.updateInterval()),
                () -> assertEquals(
                        62.2426, config.centerLatitude()),
                () -> assertEquals(
                        25.7473, config.centerLongitude()),
                () -> assertEquals(
                        3000.0, config.simulationRadiusMeters()),
                () -> assertEquals(
                        10.0, config.minSpeedKmh()),
                () -> assertEquals(
                        60.0, config.maxSpeedKmh()),
                () -> assertEquals(
                        42L, config.randomSeed()),
                () -> assertEquals(
                        0L, config.maxTicks())
        );
    }

    @Test
    void shouldOverrideDefaultConfiguration() {

        var config = SimulatorConfig.fromEnvironment(
                Map.of(
                        "NATS_URL", "nats://localhost:14222",
                        "SIMULATOR_SOURCE", "test-simulator",
                        "MOBILE_UNIT_COUNT", "3",
                        "UPDATE_INTERVAL_MS", "2000",
                        "RANDOM_SEED", "123",
                        "MAX_TICKS", "5"));

        assertAll(
                () -> assertEquals(
                        "nats://localhost:14222",
                        config.natsUrl()),
                () -> assertEquals(
                        "test-simulator", config.source()),
                () -> assertEquals(
                        3, config.mobileUnitCount()),
                () -> assertEquals(
                        Duration.ofSeconds(2),
                        config.updateInterval()),
                () -> assertEquals(
                        123L, config.randomSeed()),
                () -> assertEquals(
                        5L, config.maxTicks())
        );
    }

    @Test
    void shouldRejectInvalidMobileUnitCount() {

        assertInvalid("MOBILE_UNIT_COUNT", "0");
        assertInvalid("MOBILE_UNIT_COUNT", "-1");
        assertInvalid("MOBILE_UNIT_COUNT", "10001");
    }

    @Test
    void shouldRejectInvalidUpdateInterval() {

        assertInvalid("UPDATE_INTERVAL_MS", "0");
        assertInvalid("UPDATE_INTERVAL_MS", "-100");
    }

    @Test
    void shouldRejectInvalidCoordinates() {

        assertInvalid("CENTER_LATITUDE", "90");
        assertInvalid("CENTER_LATITUDE", "-90");
        assertInvalid("CENTER_LONGITUDE", "181");
        assertInvalid("CENTER_LONGITUDE", "-181");
        assertInvalid("CENTER_LATITUDE", "NaN");
    }

    @Test
    void shouldRejectInvalidSimulationRadius() {

        assertInvalid("SIMULATION_RADIUS_METERS", "0");
        assertInvalid("SIMULATION_RADIUS_METERS", "-100");
        assertInvalid("SIMULATION_RADIUS_METERS", "10001");
        assertInvalid("SIMULATION_RADIUS_METERS", "NaN");
    }

    @Test
    void shouldRejectInvalidSpeedConfiguration() {

        assertInvalid("MIN_SPEED_KMH", "-1");
        assertInvalid("MIN_SPEED_KMH", "100");
        assertInvalid("MAX_SPEED_KMH", "201");
        assertInvalid("MAX_SPEED_KMH", "5");
    }

    @Test
    void shouldRejectNegativeMaximumTicks() {

        assertInvalid("MAX_TICKS", "-1");
    }

    @Test
    void shouldRejectBlankRequiredValues() {

        assertInvalid("NATS_URL", "");
        assertInvalid("SIMULATOR_SOURCE", " ");
    }

    @Test
    void shouldRejectMalformedNumericValues() {

        assertInvalid("MOBILE_UNIT_COUNT", "abc");
        assertInvalid("UPDATE_INTERVAL_MS", "abc");
        assertInvalid("RANDOM_SEED", "abc");
        assertInvalid("MAX_TICKS", "abc");
    }

    private static void assertInvalid(
            String key, String value) {

        assertThrows(
                IllegalArgumentException.class,
                () -> SimulatorConfig.fromEnvironment(
                        Map.of(key, value)),
                key + "=" + value);
    }
}