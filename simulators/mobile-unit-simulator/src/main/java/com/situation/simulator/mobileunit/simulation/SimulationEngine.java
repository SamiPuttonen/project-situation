package com.situation.simulator.mobileunit.simulation;

import com.situation.simulator.mobileunit.config.SimulatorConfig;
import com.situation.simulator.mobileunit.domain.MobileUnit;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;

public final class SimulationEngine {

    private static final double EARTH_RADIUS_METERS = 6_371_000.0;
    private static final double MAX_HEADING_CHANGE = 10.0;

    private final SimulatorConfig config;
    private final Random random;
    private final List<MobileUnit> mobileUnits;

    public SimulationEngine(SimulatorConfig config) {

        this.config = Objects.requireNonNull(config);
        this.random = new Random(config.randomSeed());
        this.mobileUnits = new ArrayList<>();

        initializeMobileUnits();
    }

    private void initializeMobileUnits() {

        for (int i = 1; i <= config.mobileUnitCount(); i++) {

            String id = String.format(
                    Locale.ROOT, "UNIT-%03d", i);

            double distance = config.simulationRadiusMeters()
                    * Math.sqrt(random.nextDouble());

            double bearing = random.nextDouble() * 360.0;

            Position position = move(
                    config.centerLatitude(),
                    config.centerLongitude(),
                    bearing,
                    distance);

            double heading = random.nextDouble() * 360.0;

            double speed = config.minSpeedKmh()
                    + random.nextDouble()
                    * (config.maxSpeedKmh()
                    - config.minSpeedKmh());

            mobileUnits.add(new MobileUnit(
                    id,
                    position.latitude(),
                    position.longitude(),
                    heading,
                    speed));
        }
    }

    public List<MobileUnit> getMobileUnits() {
        return List.copyOf(mobileUnits);
    }

    public List<MobileUnit> tick(Duration elapsed) {

        Objects.requireNonNull(elapsed);

        if (elapsed.isNegative()) {
            throw new IllegalArgumentException(
                    "Elapsed duration must not be negative");
        }

        if (elapsed.isZero()) {
            return getMobileUnits();
        }

        double elapsedSeconds = elapsed.toSeconds()
                + elapsed.toNanosPart() / 1_000_000_000.0;

        for (int i = 0; i < mobileUnits.size(); i++) {

            MobileUnit unit = mobileUnits.get(i);

            double headingChange =
                    (random.nextDouble() * 2.0 - 1.0)
                            * MAX_HEADING_CHANGE;

            double heading = normalizeHeading(
                    unit.headingDegrees() + headingChange);

            double distance = unit.speedKmh()
                    / 3.6 * elapsedSeconds;

            Position candidate = move(
                    unit.latitude(),
                    unit.longitude(),
                    heading,
                    distance);

            if (distanceFromCenter(candidate)
                    > config.simulationRadiusMeters()) {

                heading = bearingTo(
                        unit.latitude(),
                        unit.longitude(),
                        config.centerLatitude(),
                        config.centerLongitude());

                candidate = move(
                        unit.latitude(),
                        unit.longitude(),
                        heading,
                        distance);

                if (distanceFromCenter(candidate)
                        > config.simulationRadiusMeters()) {

                    candidate = new Position(
                            unit.latitude(),
                            unit.longitude());
                }
            }

            mobileUnits.set(i, unit.withPosition(
                    candidate.latitude(),
                    candidate.longitude(),
                    heading));
        }

        return getMobileUnits();
    }

    private double distanceFromCenter(Position position) {

        double lat1 = Math.toRadians(config.centerLatitude());
        double lat2 = Math.toRadians(position.latitude());

        double deltaLat = lat2 - lat1;

        double deltaLon = Math.toRadians(
                position.longitude() - config.centerLongitude());

        double a = Math.pow(Math.sin(deltaLat / 2.0), 2)
                + Math.cos(lat1) * Math.cos(lat2)
                * Math.pow(Math.sin(deltaLon / 2.0), 2);

        a = Math.max(0.0, Math.min(1.0, a));

        return EARTH_RADIUS_METERS
                * 2.0 * Math.atan2(
                        Math.sqrt(a),
                        Math.sqrt(1.0 - a));
    }

    private static Position move(
            double latitude,
            double longitude,
            double headingDegrees,
            double distanceMeters) {

        double lat = Math.toRadians(latitude);
        double lon = Math.toRadians(longitude);
        double heading = Math.toRadians(headingDegrees);

        double angularDistance =
                distanceMeters / EARTH_RADIUS_METERS;

        double newLat = Math.asin(
                Math.sin(lat) * Math.cos(angularDistance)
                + Math.cos(lat) * Math.sin(angularDistance)
                * Math.cos(heading));

        double newLon = lon + Math.atan2(
                Math.sin(heading) * Math.sin(angularDistance)
                        * Math.cos(lat),

                Math.cos(angularDistance)
                        - Math.sin(lat) * Math.sin(newLat));

        return new Position(
                Math.toDegrees(newLat),
                normalizeHeading(
                        Math.toDegrees(newLon) + 180.0) - 180.0);
    }

    private static double bearingTo(
            double fromLatitude,
            double fromLongitude,
            double toLatitude,
            double toLongitude) {

        double lat1 = Math.toRadians(fromLatitude);
        double lat2 = Math.toRadians(toLatitude);

        double deltaLon = Math.toRadians(
                toLongitude - fromLongitude);

        double y = Math.sin(deltaLon) * Math.cos(lat2);

        double x = Math.cos(lat1) * Math.sin(lat2)
                - Math.sin(lat1) * Math.cos(lat2)
                * Math.cos(deltaLon);

        return normalizeHeading(
                Math.toDegrees(Math.atan2(y, x)));
    }

    private static double normalizeHeading(double heading) {
        return ((heading % 360.0) + 360.0) % 360.0;
    }

    private record Position(
            double latitude,
            double longitude) {
    }
}