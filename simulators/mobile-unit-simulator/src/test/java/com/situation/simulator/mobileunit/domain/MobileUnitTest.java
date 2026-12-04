package com.situation.simulator.mobileunit.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MobileUnitTest {

    @Test
    void shouldCreateValidMobileUnit() {

        var unit = new MobileUnit(
                "UNIT-001", 62.2426, 25.7473, 90.0, 40.0);

        assertAll(
                () -> assertEquals("UNIT-001", unit.id()),
                () -> assertEquals(62.2426, unit.latitude()),
                () -> assertEquals(25.7473, unit.longitude()),
                () -> assertEquals(90.0, unit.headingDegrees()),
                () -> assertEquals(40.0, unit.speedKmh())
        );
    }

    @Test
    void shouldCreateUpdatedPositionWithoutMutatingOriginal() {

        var original = new MobileUnit(
                "UNIT-001", 62.2426, 25.7473, 90.0, 40.0);

        var updated = original.withPosition(
                62.2500, 25.7500, 180.0);

        assertAll(
                () -> assertNotSame(original, updated),
                () -> assertEquals(original.id(), updated.id()),
                () -> assertEquals(
                        original.speedKmh(), updated.speedKmh()),
                () -> assertEquals(62.2500, updated.latitude()),
                () -> assertEquals(25.7500, updated.longitude()),
                () -> assertEquals(180.0, updated.headingDegrees()),
                () -> assertEquals(62.2426, original.latitude()),
                () -> assertEquals(25.7473, original.longitude()),
                () -> assertEquals(90.0, original.headingDegrees())
        );
    }

    @Test
    void shouldRejectBlankIdentifier() {

        assertThrows(IllegalArgumentException.class,
                () -> new MobileUnit(
                        "", 62.0, 25.0, 90.0, 40.0));

        assertThrows(IllegalArgumentException.class,
                () -> new MobileUnit(
                        " ", 62.0, 25.0, 90.0, 40.0));
    }

    @Test
    void shouldRejectInvalidLatitude() {

        for (double latitude : new double[]{
                -91.0, 91.0, Double.NaN,
                Double.POSITIVE_INFINITY}) {

            assertThrows(IllegalArgumentException.class,
                    () -> new MobileUnit(
                            "UNIT-001", latitude, 25.0,
                            90.0, 40.0));
        }
    }

    @Test
    void shouldRejectInvalidLongitude() {

        for (double longitude : new double[]{
                -181.0, 181.0, Double.NaN,
                Double.NEGATIVE_INFINITY}) {

            assertThrows(IllegalArgumentException.class,
                    () -> new MobileUnit(
                            "UNIT-001", 62.0, longitude,
                            90.0, 40.0));
        }
    }

    @Test
    void shouldRejectInvalidHeading() {

        for (double heading : new double[]{
                -1.0, 360.0, Double.NaN,
                Double.POSITIVE_INFINITY}) {

            assertThrows(IllegalArgumentException.class,
                    () -> new MobileUnit(
                            "UNIT-001", 62.0, 25.0,
                            heading, 40.0));
        }
    }

    @Test
    void shouldRejectInvalidSpeed() {

        for (double speed : new double[]{
                -1.0, Double.NaN,
                Double.POSITIVE_INFINITY}) {

            assertThrows(IllegalArgumentException.class,
                    () -> new MobileUnit(
                            "UNIT-001", 62.0, 25.0,
                            90.0, speed));
        }
    }

    @Test
    void shouldAcceptZeroSpeedAndBoundaryCoordinates() {

        var unit = new MobileUnit(
                "UNIT-001", 90.0, 180.0, 0.0, 0.0);

        assertAll(
                () -> assertEquals(90.0, unit.latitude()),
                () -> assertEquals(180.0, unit.longitude()),
                () -> assertEquals(0.0, unit.headingDegrees()),
                () -> assertEquals(0.0, unit.speedKmh())
        );
    }
}