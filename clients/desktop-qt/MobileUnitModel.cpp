
#include "MobileUnitModel.h"

#include <QString>

MobileUnitModel::MobileUnitModel(QObject* parent)
    : QAbstractListModel(parent)
{
    units_.emplace_back(
        "UNIT-001", 62.2426, 25.7473, true
        );

    units_.emplace_back(
        "UNIT-002", 62.2391, 25.7512, false
        );

    units_.emplace_back(
        "UNIT-003", 62.2510, 25.7600, true
        );
}

int MobileUnitModel::rowCount(
    const QModelIndex& parent
    ) const
{
    if (parent.isValid()) {
        return 0;
    }

    return static_cast<int>(units_.size());
}

QVariant MobileUnitModel::data(
    const QModelIndex& index,
    int role
    ) const
{
    if (!index.isValid() ||
        index.row() < 0 ||
        index.row() >= rowCount()) {
        return {};
    }

    const auto& unit = units_.at(index.row());

    switch (role) {
    case Qt::DisplayRole:
    case IdRole:
        return QString::fromStdString(unit.id());

    case LatitudeRole:
        return unit.latitude();

    case LongitudeRole:
        return unit.longitude();

    case ActiveRole:
        return unit.isActive();

    default:
        return {};
    }
}

QHash<int, QByteArray>
MobileUnitModel::roleNames() const
{
    return {
        {IdRole, "unitId"},
        {LatitudeRole, "latitude"},
        {LongitudeRole, "longitude"},
        {ActiveRole, "active"}
    };
}

void MobileUnitModel::updateUnitPosition(
    const QString& unitId,
    double latitude,
    double longitude)
{
    const auto id = unitId.toStdString();

    for (std::size_t i = 0; i < units_.size(); ++i) {
        auto& unit = units_[i];

        if (unit.id() != id) {
            continue;
        }

        if (!unit.isActive()) {
            return;
        }

        unit.updatePosition(latitude, longitude);

        const QModelIndex modelIndex =
            index(static_cast<int>(i), 0);

        emit dataChanged(
            modelIndex,
            modelIndex,
            {LatitudeRole, LongitudeRole}
            );

        return;
    }
}

void MobileUnitModel::updateUnitStatus(
    const QString& unitId,
    bool active)
{
    const auto id = unitId.toStdString();

    for (std::size_t i = 0; i < units_.size(); ++i) {
        auto& unit = units_[i];

        if (unit.id() != id) {
            continue;
        }

        if (unit.isActive() == active) {
            return;
        }

        unit.setActive(active);

        const QModelIndex modelIndex =
            index(static_cast<int>(i), 0);

        emit dataChanged(
            modelIndex,
            modelIndex,
            {ActiveRole}
            );

        return;
    }
}

