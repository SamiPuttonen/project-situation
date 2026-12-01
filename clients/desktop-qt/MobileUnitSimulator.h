#ifndef MOBILEUNITSIMULATOR_H
#define MOBILEUNITSIMULATOR_H

#include <QObject>
#include <QString>
#include <QTimer>
#include <vector>

#include "MobileUnit.h"

class MobileUnitSimulator : public QObject
{
    Q_OBJECT

public:
    explicit MobileUnitSimulator(
        QObject* parent = nullptr
        );

    void start();
    void stop();

signals:
    void positionUpdated(
        const QString& unitId,
        double latitude,
        double longitude
        );

    void statusUpdated(
        const QString& unitId,
        bool active
        );

private slots:
    void simulate();

private:
    QTimer timer_;
    std::vector<MobileUnit> units_;
};

#endif // MOBILEUNITSIMULATOR_H
