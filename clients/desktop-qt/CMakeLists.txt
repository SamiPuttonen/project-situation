cmake_minimum_required(VERSION 3.21)

project(SituationOperator VERSION 0.1.0 LANGUAGES CXX)

# C++ language configuration
set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

# Qt dependencies
find_package(Qt6 6.10 REQUIRED COMPONENTS
    Quick
    Location
    Positioning
)

qt_standard_project_setup(REQUIRES 6.10)

# Application executable
qt_add_executable(appSituationOperator
    main.cpp
)

# QML module
qt_add_qml_module(appSituationOperator
    URI SituationOperator
    VERSION 1.0

    QML_FILES
        Main.qml
        SituationMap.qml

    SOURCES MobileUnit.h MobileUnit.cpp
    MobileUnitModel.h MobileUnitModel.cpp
    MobileUnitSimulator.h MobileUnitSimulator.cpp
)

# Platform-specific application properties
set_target_properties(appSituationOperator PROPERTIES
    MACOSX_BUNDLE_GUI_IDENTIFIER org.projectsituation.operator
    MACOSX_BUNDLE_BUNDLE_VERSION ${PROJECT_VERSION}
    MACOSX_BUNDLE_SHORT_VERSION_STRING ${PROJECT_VERSION}
    MACOSX_BUNDLE TRUE
    WIN32_EXECUTABLE TRUE
)

# Link dependencies
target_link_libraries(appSituationOperator
    PRIVATE
        Qt6::Quick
        Qt6::Location
        Qt6::Positioning
)

# Installation configuration
include(GNUInstallDirs)

install(TARGETS appSituationOperator
    BUNDLE DESTINATION .
    LIBRARY DESTINATION ${CMAKE_INSTALL_LIBDIR}
    RUNTIME DESTINATION ${CMAKE_INSTALL_BINDIR}
)
