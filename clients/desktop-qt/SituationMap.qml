pragma ComponentBehavior: Bound

import QtQuick
import QtLocation
import QtPositioning

Item {
    id: root

    required property var mobileUnitModel

    property string selectedUnitId: ""

    signal unitSelected(string unitId)

    function centerOnUnit(latitude: real, longitude: real) {
        situationMap.center = QtPositioning.coordinate(
            latitude,
            longitude
        )
    }

    Plugin {
        id: mapPlugin
        name: "osm"

        PluginParameter {
            name: "osm.useragent"
            value: "ProjectSITUATION"
        }

        PluginParameter {
            name: "osm.mapping.prefetching_style"
            value: "NoPrefetching"
        }

        PluginParameter {
            name: "osm.mapping.custom.host"
            value: "https://tile.openstreetmap.org/"
        }

        PluginParameter {
            name: "osm.mapping.custom.datacopyright"
            value: '<a href="https://www.openstreetmap.org/copyright">OpenStreetMap contributors</a>'
        }

        PluginParameter {
            name: "osm.mapping.providersrepository.disabled"
            value: true
        }
    }

    Map {
        id: situationMap

        anchors.fill: parent
        plugin: mapPlugin

        center: QtPositioning.coordinate(
            62.2426,
            25.7473
        )

        zoomLevel: 13
        copyrightsVisible: true

        onCopyrightLinkActivated: (link) => {
            Qt.openUrlExternally(link)
        }

        onMapReadyChanged: {
            if (mapReady) {
                let customMapFound = false

                for (let i = 0; i < supportedMapTypes.length; ++i) {
                    console.log(
                        "Map type:",
                        i,
                        supportedMapTypes[i].name
                    )

                    if (supportedMapTypes[i].style === MapType.CustomMap) {
                        activeMapType = supportedMapTypes[i]
                        customMapFound = true
                        break
                    }
                }

                if (customMapFound) {
                    console.log("Active map type:", activeMapType.name)
                } else {
                    console.error("Custom map type is not available")
                }
            }
        }

        // Map navigation
        PinchHandler {
            target: null

            onScaleChanged: (delta) => {
                situationMap.zoomLevel += Math.log2(delta)
            }
        }

        DragHandler {
            target: null

            onTranslationChanged: (delta) => {
                situationMap.pan(-delta.x, -delta.y)
            }
        }

        WheelHandler {
            target: situationMap
            property: "zoomLevel"
            rotationScale: 1 / 120
        }

        // Mobile unit markers
        MapItemView {
            model: root.mobileUnitModel

            delegate: MapQuickItem {
                id: unitMarker

                required property string unitId
                required property real latitude
                required property real longitude
                required property bool active

                readonly property bool selected:
                    root.selectedUnitId === unitMarker.unitId

                coordinate: QtPositioning.coordinate(
                    unitMarker.latitude,
                    unitMarker.longitude
                )

                anchorPoint.x: markerBody.width / 2
                anchorPoint.y: markerBody.height / 2

                z: unitMarker.selected ? 10 : 1

                sourceItem: Rectangle {
                    id: markerBody

                    width: unitMarker.selected ? 30 : 22
                    height: width
                    radius: width / 2

                    color: unitMarker.active
                           ? "#54d69a"
                           : "#f08080"

                    border.color: unitMarker.selected
                                  ? "#65c8ed"
                                  : "#ffffff"

                    border.width: unitMarker.selected ? 4 : 2

                    TapHandler {
                        onTapped: {
                            root.unitSelected(unitMarker.unitId)
                        }
                    }

                    Rectangle {
                        anchors.horizontalCenter: parent.horizontalCenter
                        anchors.top: parent.bottom
                        anchors.topMargin: 5

                        width: markerLabel.implicitWidth + 16
                        height: 24
                        radius: 4

                        color: unitMarker.selected
                               ? "#234354"
                               : "#101923"

                        border.color: unitMarker.selected
                                      ? "#65c8ed"
                                      : "#334155"

                        border.width: 1

                        Text {
                            id: markerLabel

                            anchors.centerIn: parent

                            text: unitMarker.unitId
                            color: "#ffffff"
                            font.pixelSize: 12
                            font.bold: true
                        }

                        TapHandler {
                            onTapped: {
                                root.unitSelected(unitMarker.unitId)
                            }
                        }
                    }
                }
            }
        }
    }
}