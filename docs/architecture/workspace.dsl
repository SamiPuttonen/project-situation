workspace "Project SITUATION" "Distributed Real-Time Situational Awareness Platform" {

    model {
        operator = person "Operator" "Monitors operational information and acknowledges alerts."

        administrator = person "Administrator" "Monitors and configures the system."

        situation = softwareSystem "Project SITUATION" "Collects, processes and visualizes real-time operational information."

        mobileUnitSimulator = softwareSystem "Mobile Unit Simulator" "Generates synthetic mobile unit position and status events." {
            tags "External"
        }

        sensorSimulator = softwareSystem "Sensor Simulator" "Generates synthetic sensor telemetry events." {
            tags "External"
        }

        operator -> situation "Monitors operational information and acknowledges alerts"

        administrator -> situation "Monitors and configures the system"

        mobileUnitSimulator -> situation "Publishes position and status events"

        sensorSimulator -> situation "Publishes sensor telemetry events"
    }

    views {
        systemContext situation "SystemContext" {
            include *
            autoLayout tb
            title "Project SITUATION - System Context"
            description "Target system context for the initial MVP."
        }

        styles {
            element "Person" {
                shape Person
                background #08427b
                color #ffffff
            }

            element "Software System" {
                background #1168bd
                color #ffffff
            }

            element "External" {
                background #737373
                color #ffffff
            }

            relationship "Relationship" {
                color #707070
            }
        }
    }
}
