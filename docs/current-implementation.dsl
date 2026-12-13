workspace "Project SITUATION - Current Implementation" "Implemented architecture following Sprint 2 and public repository preparation." {

    model {
        operator = person "Operator" "Interacts with the local situational awareness prototype."

        situation = softwareSystem "Project SITUATION" "Current implementation of the distributed situational awareness platform." {

            operatorClient = container "Operator Client" "Displays simulated mobile units on a map using an in-process simulator. Not connected to the backend." "C++20, Qt 6, QML" {
                tags "Desktop Application"
            }

            eventBroker = container "Event Broker" "Provides the durable TELEMETRY stream and TELEMETRY_PROCESSOR pull consumer." "NATS JetStream" {
                tags "Message Broker"
            }

            telemetryProcessor = container "Telemetry Processing Service" "Deserializes, validates and logs position events. Provides health and metrics endpoints. No operational state persistence." "Java 21, Spring Boot" {
                tags "Backend Service"
            }
        }

        mobileUnitSimulator = softwareSystem "Mobile Unit Simulator" "Java 21 application generating synthetic mobile unit position events." {
            tags "External"
        }

        mapTileService = softwareSystem "OpenStreetMap Tile Service" "External map tile provider used by the desktop prototype." {
            tags "External"
        }

        operator -> operatorClient "Views and selects simulated mobile units" "Qt desktop GUI"

        mobileUnitSimulator -> eventBroker "Publishes position events and receives publish acknowledgements" "NATS JetStream / Protobuf"

        telemetryProcessor -> eventBroker "Fetches position events and settles messages using ACK, delayed NAK or TERM" "NATS JetStream / Protobuf"

        operatorClient -> mapTileService "Requests map tiles" "HTTPS"
    }

    views {
        container situation "CurrentImplementation" {
            include *
            autoLayout tb
            title "Project SITUATION - Current Implementation"
            description "Implemented architecture following Sprint 2 and public repository preparation. The desktop prototype is not integrated with the backend."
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

            element "Container" {
                background #438dd5
                color #ffffff
            }

            element "External" {
                background #737373
                color #ffffff
            }

            element "Desktop Application" {
                shape RoundedBox
            }

            element "Backend Service" {
                shape RoundedBox
            }

            element "Message Broker" {
                shape Pipe
                background #0d9488
                color #ffffff
            }

            relationship "Relationship" {
                color #707070
            }
        }
    }

    configuration {
        scope softwaresystem
    }
}
