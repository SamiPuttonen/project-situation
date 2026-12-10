
package com.situation.simulator.mobileunit.domain;

public record MobileUnit(
        String id,
        double latitude,
        double longitude,
        double headingDegrees,
        double speedKmh) {

    public MobileUnit {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "Mobile unit ID must not be empty");
        }

        if (!Double.isFinite(latitude)
                || latitude < -90.0
                || latitude > 90.0) {
            throw new IllegalArgumentException(
                    "Invalid latitude");
        }

        if (!Double.isFinite(longitude)
                || longitude < -180.0
                || longitude > 180.0) {
            throw new IllegalArgumentException(
                    "Invalid longitude");
        }

        if (!Double.isFinite(headingDegrees)
                || headingDegrees < 0.0
                || headingDegrees >= 360.0) {
            throw new IllegalArgumentException(
                    "Invalid heading");
        }

        if (!Double.isFinite(speedKmh)
                || speedKmh < 0.0) {
            throw new IllegalArgumentException(
                    "Invalid speed");
        }
    }

    public MobileUnit withPosition(
            double latitude,
            double longitude,
            double headingDegrees) {

        return new MobileUnit(
                id,
                latitude,
                longitude,
                headingDegrees,
                speedKmh);
    }
}