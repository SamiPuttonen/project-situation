
pragma ComponentBehavior: Bound

import QtQuick
import QtQuick.Layouts
import QtQuick.Controls.Basic

ApplicationWindow {
    id: window

    required property var mobileUnitModel

    // Shared application selection state
    property string selectedUnitId: ""

    width: 1200
    height: 750
    minimumWidth: 850
    minimumHeight: 500

    visible: true
    title: "Project SITUATION - Operator"
    color: "#101923"

    // Centralized unit selection
    function selectUnit(unitId: string) {
        window.selectedUnitId = unitId
    }

    ColumnLayout {
        anchors.fill: parent
        anchors.margins: 24
        spacing: 16

        // Application header
        Label {
            text: "SITUATION"
            font.pixelSize: 32
            font.bold: true
            color: "#65c8ed"
        }

        Label {
            text: "Real-Time Situational Awareness"
            font.pixelSize: 16
            color: "#a5b5c5"
        }

        Rectangle {
            Layout.fillWidth: true
            Layout.preferredHeight: 1
            color: "#334155"
        }

        // Main content
        RowLayout {
            Layout.fillWidth: true
            Layout.fillHeight: true
            spacing: 16

            // Mobile units panel
            ColumnLayout {
                Layout.preferredWidth: 320
                Layout.minimumWidth: 300
                Layout.maximumWidth: 360
                Layout.fillHeight: true

                spacing: 12

                RowLayout {
                    Layout.fillWidth: true

                    Label {
                        text: "Mobile units"
                        font.pixelSize: 20
                        font.bold: true
                        color: "#ffffff"
                    }

                    Item {
                        Layout.fillWidth: true
                    }

                    Label {
                        text: unitList.count + " units"
                        color: "#a5b5c5"
                    }
                }

                ListView {
                    id: unitList

                    Layout.fillWidth: true
                    Layout.fillHeight: true

                    model: window.mobileUnitModel
                    spacing: 10
                    clip: true

                    delegate: Rectangle {
                        id: unitDelegate

                        required property string unitId
                        required property real latitude
                        required property real longitude
                        required property bool active

                        readonly property bool selected:
                            window.selectedUnitId === unitDelegate.unitId

                        width: unitList.width
                        height: 90
                        radius: 8

                        color: unitDelegate.selected
                               ? "#234354"
                               : "#1c2835"

                        border.color: unitDelegate.selected
                                      ? "#65c8ed"
                                      : "transparent"

                        border.width: unitDelegate.selected ? 2 : 0

                        TapHandler {
                            onTapped: {
                                window.selectUnit(unitDelegate.unitId)

                                liveMap.centerOnUnit(
                                    unitDelegate.latitude,
                                    unitDelegate.longitude
                                )
                            }
                        }

                        ColumnLayout {
                            anchors.fill: parent
                            anchors.margins: 12
                            spacing: 6

                            RowLayout {
                                Layout.fillWidth: true

                                Label {
                                    text: unitDelegate.unitId
                                    font.pixelSize: 16
                                    font.bold: true
                                    color: "#ffffff"
                                }

                                Item {
                                    Layout.fillWidth: true
                                }

                                Rectangle {
                                    Layout.preferredWidth: 10
                                    Layout.preferredHeight: 10
                                    radius: 5

                                    color: unitDelegate.active
                                           ? "#54d69a"
                                           : "#f08080"
                                }

                                Label {
                                    text: unitDelegate.active
                                          ? "ACTIVE"
                                          : "OFFLINE"

                                    font.bold: true

                                    color: unitDelegate.active
                                           ? "#54d69a"
                                           : "#f08080"
                                }
                            }

                            Label {
                                text: "Lat: " +
                                      unitDelegate.latitude.toFixed(4) +
                                      " | Lon: " +
                                      unitDelegate.longitude.toFixed(4)

                                color: "#a5b5c5"
                            }
                        }
                    }
                }
            }

            // Vertical separator
            Rectangle {
                Layout.fillHeight: true
                Layout.preferredWidth: 1
                color: "#334155"
            }

            // Map panel
            ColumnLayout {
                Layout.fillWidth: true
                Layout.fillHeight: true
                spacing: 12

                Label {
                    text: "Live situation map"
                    font.pixelSize: 20
                    font.bold: true
                    color: "#ffffff"
                }

                Rectangle {
                    Layout.fillWidth: true
                    Layout.fillHeight: true

                    color: "#1c2835"
                    radius: 8
                    clip: true

                    SituationMap {
                        id: liveMap

                        anchors.fill: parent

                        mobileUnitModel: window.mobileUnitModel
                        selectedUnitId: window.selectedUnitId

                        onUnitSelected: (unitId) => {
                            window.selectUnit(unitId)
                        }
                    }
                }
            }
        }

        // Selected unit details panel
        Rectangle {
            Layout.fillWidth: true
            Layout.preferredHeight: 100

            color: "#1c2835"
            radius: 8
            border.color: "#334155"
            border.width: 1

            ColumnLayout {
                anchors.fill: parent
                anchors.margins: 16
                spacing: 8

                Label {
                    text: "Selected unit"
                    font.pixelSize: 16
                    font.bold: true
                    color: "#65c8ed"
                }

                Label {
                    visible: window.selectedUnitId === ""
                    text: "Select a mobile unit from the list or map."
                    color: "#a5b5c5"
                }

                Repeater {
                    model: window.mobileUnitModel

                    delegate: RowLayout {
                        id: unitDetails

                        required property string unitId
                        required property real latitude
                        required property real longitude
                        required property bool active

                        visible:
                            window.selectedUnitId === unitDetails.unitId

                        Layout.fillWidth: true
                        spacing: 24

                        Label {
                            text: unitDetails.unitId
                            font.pixelSize: 18
                            font.bold: true
                            color: "#ffffff"
                        }

                        Label {
                            text: "Latitude: " +
                                  unitDetails.latitude.toFixed(6)
                            color: "#a5b5c5"
                        }

                        Label {
                            text: "Longitude: " +
                                  unitDetails.longitude.toFixed(6)
                            color: "#a5b5c5"
                        }

                        Item {
                            Layout.fillWidth: true
                        }

                        Label {
                            text: unitDetails.active
                                  ? "ACTIVE"
                                  : "OFFLINE"

                            font.bold: true

                            color: unitDetails.active
                                   ? "#54d69a"
                                   : "#f08080"
                        }

                        Button {
                            text: "Locate"

                            onClicked: {
                                liveMap.centerOnUnit(
                                    unitDetails.latitude,
                                    unitDetails.longitude
                                )
                            }
                        }

                        Button {
                            text: "Clear"

                            onClicked: {
                                window.selectUnit("")
                            }
                        }
                    }
                }
            }
        }

        Rectangle {
            Layout.fillWidth: true
            Layout.preferredHeight: 1
            color: "#334155"
        }

        // Application footer
        RowLayout {
            Layout.fillWidth: true

            Label {
                text: "Local simulation | C++20 / Qt"
                color: "#a5b5c5"
            }

            Item {
                Layout.fillWidth: true
            }

            Label {
                text: "v0.3.0"
                color: "#a5b5c5"
            }
        }
    }
}
