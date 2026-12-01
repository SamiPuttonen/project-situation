#include "MobileUnitSimulator.h"

#include <QRandomGenerator>

MobileUnitSimulator::MobileUnitSimulator(QObject* parent)
    : QObject(parent),
    units_{
        {"UNIT-001", 62.2426, 25.7473, true},
        {"UNIT-002", 62.2391, 25.7512, false},
        {"UNIT-003", 62.2510, 25.7600, true}
    }
{
    timer_.setInterval(1000);

    connect(
        &timer_,
        &QTimer::timeout,
        this,
        &MobileUnitSimulator::simulate
        );
}

void MobileUnitSimulator::start()
{
    timer_.start();
}

void MobileUnitSimulator::stop()
{
    timer_.stop();
}

void MobileUnitSimulator::simulate()
{
    auto* random = QRandomGenerator::global();

    for (auto& unit : units_) {
        const QString unitId =
            QString::fromStdString(unit.id());

        // Randomly change unit status (5% probability)
        if (random->bounded(100) < 5) {
            unit.setActive(!unit.isActive());

            emit statusUpdated(
                unitId,
                unit.isActive()
                );
        }

        // Offline units do not move
        if (!unit.isActive()) {
            continue;
        }

        // Generate simulated GPS movement
        const double latitudeDelta =
            (random->generateDouble() - 0.5) * 0.0004;

        const double longitudeDelta =
            (random->generateDouble() - 0.5) * 0.0004;

        const double latitude =
            unit.latitude() + latitudeDelta;

        const double longitude =
            unit.longitude() + longitudeDelta;

        unit.updatePosition(latitude, longitude);

        emit positionUpdated(
            unitId,
            latitude,
            longitude
            );
    }
}
