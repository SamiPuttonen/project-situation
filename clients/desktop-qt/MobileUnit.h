#ifndef MOBILEUNIT_H
#define MOBILEUNIT_H

#include <string>

class MobileUnit
{
public:
    MobileUnit(std::string id,
               double latitude,
               double longitude,
               bool active);

    [[nodiscard]] const std::string& id() const noexcept;
    [[nodiscard]] double latitude() const noexcept;
    [[nodiscard]] double longitude() const noexcept;
    [[nodiscard]] bool isActive() const noexcept;

    void updatePosition(double latitude,
                        double longitude) noexcept;

    void setActive(bool active) noexcept;

private:
    std::string id_;
    double latitude_;
    double longitude_;
    bool active_;
};

#endif // MOBILEUNIT_H
