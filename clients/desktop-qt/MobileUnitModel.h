
#ifndef MOBILEUNITMODEL_H
#define MOBILEUNITMODEL_H

#include <QAbstractListModel>
#include <QString>
#include <vector>

#include "MobileUnit.h"

class MobileUnitModel : public QAbstractListModel
{
    Q_OBJECT

public:
    enum MobileUnitRoles {
        IdRole = Qt::UserRole + 1,
        LatitudeRole,
        LongitudeRole,
        ActiveRole
    };

    explicit MobileUnitModel(QObject* parent = nullptr);

    int rowCount(
        const QModelIndex& parent = QModelIndex()
        ) const override;

    QVariant data(
        const QModelIndex& index,
        int role = Qt::DisplayRole
        ) const override;

    QHash<int, QByteArray> roleNames() const override;

public slots:
    void updateUnitPosition(
        const QString& unitId,
        double latitude,
        double longitude
        );

    void updateUnitStatus(
        const QString& unitId,
        bool active
        );

private:
    std::vector<MobileUnit> units_;
};

#endif // MOBILEUNITMODEL_H
