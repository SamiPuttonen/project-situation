
#include <QGuiApplication>
#include <QQmlApplicationEngine>
#include <QVariant>

#include "MobileUnitModel.h"
#include "MobileUnitSimulator.h"

int main(int argc, char *argv[])
{
    QGuiApplication app(argc, argv);

    MobileUnitModel mobileUnitModel;
    MobileUnitSimulator simulator;

    // Connect simulation events to the application model
    QObject::connect(
        &simulator,
        &MobileUnitSimulator::positionUpdated,
        &mobileUnitModel,
        &MobileUnitModel::updateUnitPosition
        );

    QObject::connect(
        &simulator,
        &MobileUnitSimulator::statusUpdated,
        &mobileUnitModel,
        &MobileUnitModel::updateUnitStatus
        );

    QQmlApplicationEngine engine;

    // Inject the application data model into QML
    engine.setInitialProperties({
        {
            "mobileUnitModel",
            QVariant::fromValue(&mobileUnitModel)
        }
    });

    QObject::connect(
        &engine,
        &QQmlApplicationEngine::objectCreationFailed,
        &app,
        []() { QCoreApplication::exit(-1); },
        Qt::QueuedConnection);

    engine.loadFromModule("SituationOperator", "Main");

    // Start generating simulation events
    simulator.start();

    return QGuiApplication::exec();
}
