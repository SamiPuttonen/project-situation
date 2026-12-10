package com.situation.simulator.mobileunit.simulation;

import com.situation.simulator.mobileunit.config.SimulatorConfig;
import com.situation.simulator.mobileunit.domain.MobileUnit;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SimulationEngineTest {

    private static final double EARTH_RADIUS_METERS =
            6_371_000.0;

    private final SimulatorConfig config =
            SimulatorConfig.fromEnvironment(Map.of());

    @Test
    void shouldInitializeConfiguredNumberOfUnits() {

        var engine = new SimulationEngine(config);

        assertEquals(
                config.mobileUnitCount(),
                engine.getMobileUnits().size());
    }

    @Test
    void shouldGenerateUniqueUnitIdentifiers() {

        var engine = new SimulationEngine(config);

        long uniqueIds = engine.getMobileUnits().stream()
                .map(MobileUnit::id)
                .distinct()
                .count();

        assertEquals(config.mobileUnitCount(), uniqueIds);
    }

    @Test
    void shouldInitializeUnitsWithinSimulationBoundary() {

        var engine = new SimulationEngine(config);

        for (var unit : engine.getMobileUnits()) {

            assertWithinBoundary(unit);
        }
    }

    @Test
    void shouldInitializeUnitsWithinConfiguredSpeedRange() {

        var engine = new SimulationEngine(config);

        for (var unit : engine.getMobileUnits()) {

            assertTrue(
                    unit.speedKmh() >= config.minSpeedKmh());

            assertTrue(
                    unit.speedKmh() <= config.maxSpeedKmh());
        }
    }

    @Test
    void shouldProduceDeterministicInitialState() {

        var first = new SimulationEngine(config);
        var second = new SimulationEngine(config);

        assertEquals(
                first.getMobileUnits(),
                second.getMobileUnits());
    }

    @Test
    void shouldProduceDeterministicMovement() {

        var first = new SimulationEngine(config);
        var second = new SimulationEngine(config);

        for (int i = 0; i < 100; i++) {

            assertEquals(
                    first.tick(Duration.ofSeconds(1)),
                    second.tick(Duration.ofSeconds(1)));
        }
    }

    @Test
    void shouldUpdateMobileUnitPositions() {

        var engine = new SimulationEngine(config);

        var before = engine.getMobileUnits();
        var after = engine.tick(Duration.ofSeconds(1));

        boolean positionChanged = false;

        for (int i = 0; i < before.size(); i++) {

            var original = before.get(i);
            var updated = after.get(i);

            if (original.latitude() != updated.latitude()
                    || original.longitude() != updated.longitude()) {

                positionChanged = true;
            }
        }

        assertTrue(positionChanged);
    }

    @Test
    void shouldNotFreezeMovingUnitsWithinSmallSimulationArea() {

        var smallAreaConfig = SimulatorConfig.fromEnvironment(
                Map.of(
                        "SIMULATION_RADIUS_METERS", "1",
                        "MOBILE_UNIT_COUNT", "10",
                        "RANDOM_SEED", "42"));

        var engine = new SimulationEngine(smallAreaConfig);

        var before = engine.getMobileUnits();

        var after = engine.tick(
                smallAreaConfig.updateInterval());

        for (int i = 0; i < before.size(); i++) {

            var original = before.get(i);
            var updated = after.get(i);

            double movement = distanceMeters(
                    original.latitude(),
                    original.longitude(),
                    updated.latitude(),
                    updated.longitude());


            assertTrue(
                    movement > 0.001,
                    () -> original.id()
                            + " remained stationary despite positive speed: "
                            + original.speedKmh()
                            + " km/h");
        }
    }

    @Test
    void shouldPreserveUnitIdentifiersAndSpeeds() {

        var engine = new SimulationEngine(config);

        var before = engine.getMobileUnits();
        var after = engine.tick(Duration.ofSeconds(1));

        for (int i = 0; i < before.size(); i++) {

            assertEquals(before.get(i).id(), after.get(i).id());

            assertEquals(
                    before.get(i).speedKmh(),
                    after.get(i).speedKmh());
        }
    }

    @Test
    void shouldKeepUnitsWithinBoundaryDuringExtendedSimulation() {

        var engine = new SimulationEngine(config);

        for (int tick = 0; tick < 3600; tick++) {

            var units = engine.tick(Duration.ofSeconds(1));

            for (var unit : units) {

                assertWithinBoundary(unit);

                assertTrue(unit.headingDegrees() >= 0.0);
                assertTrue(unit.headingDegrees() < 360.0);
            }
        }
    }

    @Test
    void shouldReturnImmutableSnapshot() {

        var engine = new SimulationEngine(config);

        var snapshot = engine.getMobileUnits();

        assertThrows(
                UnsupportedOperationException.class,
                snapshot::clear);
    }

    @Test
    void shouldPreservePreviousSnapshot() {

        var engine = new SimulationEngine(config);

        var snapshot = engine.getMobileUnits();
        var expected = new SimulationEngine(config)
                .getMobileUnits();

        engine.tick(Duration.ofSeconds(1));

        assertEquals(expected, snapshot);
    }

    @Test
    void shouldNotChangeStateForZeroDuration() {

        var engine = new SimulationEngine(config);

        var before = engine.getMobileUnits();

        assertEquals(before, engine.tick(Duration.ZERO));
    }

    @Test
    void shouldRejectNegativeDuration() {

        var engine = new SimulationEngine(config);

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.tick(Duration.ofSeconds(-1)));
    }

    private void assertWithinBoundary(MobileUnit unit) {

        double distance = distanceMeters(
                config.centerLatitude(),
                config.centerLongitude(),
                unit.latitude(),
                unit.longitude());

        assertTrue(
                distance <= config.simulationRadiusMeters() + 0.01,
                () -> unit.id()
                        + " exceeded simulation boundary: "
                        + distance);
    }

    @Test
    void shouldKeepMovingUnitsWithinSmallSimulationBoundary() {

        var smallAreaConfig = SimulatorConfig.fromEnvironment(
                Map.of(
                        "SIMULATION_RADIUS_METERS", "1",
                        "RANDOM_SEED", "42"));

        var engine = new SimulationEngine(smallAreaConfig);

        for (int tick = 0; tick < 100; tick++) {

            var units = engine.tick(
                    smallAreaConfig.updateInterval());

            for (var unit : units) {

                double distance = distanceMeters(
                        smallAreaConfig.centerLatitude(),
                        smallAreaConfig.centerLongitude(),
                        unit.latitude(),
                        unit.longitude());

                assertTrue(
                        distance <= smallAreaConfig
                                .simulationRadiusMeters() + 0.000001,
                        () -> unit.id()
                                + " exceeded simulation boundary: "
                                + distance);
            }
        }
    }

    @Test
    void shouldProduceDeterministicSubstepMovement() {

        var smallAreaConfig = SimulatorConfig.fromEnvironment(
                Map.of(
                        "SIMULATION_RADIUS_METERS", "1",
                        "RANDOM_SEED", "42"));

        var first = new SimulationEngine(smallAreaConfig);
        var second = new SimulationEngine(smallAreaConfig);

        for (int tick = 0; tick < 100; tick++) {

            assertEquals(
                    first.tick(smallAreaConfig.updateInterval()),
                    second.tick(smallAreaConfig.updateInterval()));
        }
    }

    @Test
    void shouldMaintainMovementAcrossMultipleSmallAreaTicks() {

        var smallAreaConfig = SimulatorConfig.fromEnvironment(
                Map.of(
                        "SIMULATION_RADIUS_METERS", "1",
                        "RANDOM_SEED", "42"));

        var engine = new SimulationEngine(smallAreaConfig);

        double[] accumulatedDisplacement =
                new double[smallAreaConfig.mobileUnitCount()];

        for (int tick = 0; tick < 100; tick++) {

            var before = engine.getMobileUnits();

            var after = engine.tick(
                    smallAreaConfig.updateInterval());

            for (int i = 0; i < before.size(); i++) {

                var original = before.get(i);
                var updated = after.get(i);

                accumulatedDisplacement[i] += distanceMeters(
                        original.latitude(),
                        original.longitude(),
                        updated.latitude(),
                        updated.longitude());

                assertEquals(original.id(), updated.id());

                assertEquals(
                        original.speedKmh(),
                        updated.speedKmh());
            }
        }

        for (int i = 0; i < accumulatedDisplacement.length; i++) {

            assertTrue(
                    accumulatedDisplacement[i] > 0.001,
                    "Unit index " + i
                            + " remained stationary across multiple ticks");
        }
    }

    @Test
    void shouldKeepZeroSpeedUnitsStationary() {

        var stationaryConfig = SimulatorConfig.fromEnvironment(
                Map.of(
                        "MIN_SPEED_KMH", "0",
                        "MAX_SPEED_KMH", "0",
                        "SIMULATION_RADIUS_METERS", "1"));

        var engine = new SimulationEngine(stationaryConfig);

        var before = engine.getMobileUnits();

        var after = engine.tick(
                stationaryConfig.updateInterval());

        for (int i = 0; i < before.size(); i++) {

            var original = before.get(i);
            var updated = after.get(i);

            double displacement = distanceMeters(
                    original.latitude(),
                    original.longitude(),
                    updated.latitude(),
                    updated.longitude());

            assertEquals(0.0, displacement, 0.000001);
            assertEquals(0.0, updated.speedKmh());
        }
    }

    @Test
    void shouldRejectExcessiveSubstepsWithoutChangingState() {

        var smallAreaConfig = SimulatorConfig.fromEnvironment(
                Map.of(
                        "SIMULATION_RADIUS_METERS", "1",
                        "RANDOM_SEED", "42"));

        var engine = new SimulationEngine(smallAreaConfig);
        var reference = new SimulationEngine(smallAreaConfig);

        var before = engine.getMobileUnits();

        var exception = assertThrows(
                IllegalArgumentException.class,
                () -> engine.tick(Duration.ofHours(1)));

        assertTrue(
                exception.getMessage().contains(
                        "too many simulation substeps"));

        assertEquals(before, engine.getMobileUnits());

        assertEquals(
                reference.tick(smallAreaConfig.updateInterval()),
                engine.tick(smallAreaConfig.updateInterval()));
    }

    private static double distanceMeters(
            double latitude1,
            double longitude1,
            double latitude2,
            double longitude2) {

        double lat1 = Math.toRadians(latitude1);
        double lat2 = Math.toRadians(latitude2);

        double deltaLat =
                Math.toRadians(latitude2 - latitude1);

        double deltaLon =
                Math.toRadians(longitude2 - longitude1);

        double a =
                Math.pow(Math.sin(deltaLat / 2.0), 2)
                + Math.cos(lat1)
                * Math.cos(lat2)
                * Math.pow(Math.sin(deltaLon / 2.0), 2);

        a = Math.max(0.0, Math.min(1.0, a));

        return 2.0 * EARTH_RADIUS_METERS
                * Math.asin(Math.sqrt(a));
    }
}