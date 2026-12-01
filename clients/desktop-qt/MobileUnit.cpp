#include "MobileUnit.h"

#include <utility>

MobileUnit::MobileUnit(std::string id,
                       double latitude,
                       double longitude,
                       bool active)
    : id_(std::move(id)),
    latitude_(latitude),
    longitude_(longitude),
    active_(active)
{
}

const std::string& MobileUnit::id() const noexcept
{
    return id_;
}

double MobileUnit::latitude() const noexcept
{
    return latitude_;
}

double MobileUnit::longitude() const noexcept
{
    return longitude_;
}

bool MobileUnit::isActive() const noexcept
{
    return active_;
}

void MobileUnit::updatePosition(double latitude,
                                double longitude) noexcept
{
    latitude_ = latitude;
    longitude_ = longitude;
}

void MobileUnit::setActive(bool active) noexcept
{
    active_ = active;
}
