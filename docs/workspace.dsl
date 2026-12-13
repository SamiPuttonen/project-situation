
workspace "Project SITUATION" "Distributed Real-Time Situational Awareness Platform" {

    model {
        operator = person "Operator" "Monitors operational information and acknowledges alerts."

        administrator = person "Administrator" "Monitors and configures the system."

        situation = softwareSystem "Project SITUATION" "Collects, processes and visualizes real-time operational information." {
            !docs architecture
            !adrs adr/decisions adrtools

            operatorClient = container "Operator Client" "Provides interactive situational awareness, map visualization and alert management." "C++20, Qt, QML" {
                tags "Desktop Application"
            }

            situationApi = container "Situation API Service" "Provides operational queries, alert acknowledgement and real-time client updates." "Java 21, Spring Boot" {
                tags "Backend Service"
            }

            telemetryProcessor = container "Telemetry Processing Service" "Validates telemetry, processes operational events, maintains state and generates alerts." "Java 21, Spring Boot" {
                tags "Backend Service"
            }

            eventBroker = container "Event Broker" "Provides asynchronous event distribution, durable streams and event replay." "NATS JetStream" {
                tags "Message Broker"
            }

            operationalDatabase = container "Operational Database" "Stores operational state, historical events and alert information." "PostgreSQL, PostGIS" {
                tags "Database"
            }
        }

        mobileUnitSimulator = softwareSystem "Mobile Unit Simulator" "Generates synthetic mobile unit position and status events." {
            tags "External"
        }

        sensorSimulator = softwareSystem "Sensor Simulator" "Generates synthetic sensor telemetry events." {
            tags "External"
        }

        // System context relationships

        operator -> situation "Monitors operational information and acknowledges alerts" "Desktop application"

        administrator -> situation "Monitors and configures the system" "HTTPS"

        mobileUnitSimulator -> situation "Publishes position and status events" "NATS / Protobuf"

        sensorSimulator -> situation "Publishes sensor telemetry events" "NATS / Protobuf"

        // Container relationships

        operator -> operatorClient "Monitors operational state and manages alerts" "Qt desktop GUI"

        administrator -> situationApi "Accesses administrative and health interfaces" "HTTPS"

        administrator -> telemetryProcessor "Accesses health and operational metrics" "HTTPS"

        operatorClient -> situationApi "Retrieves operational information and acknowledges alerts" "HTTPS / REST / JSON"

        operatorClient -> situationApi "Subscribes to real-time operational updates" "WSS / WebSocket"

        mobileUnitSimulator -> eventBroker "Publishes position and status events" "NATS / Protobuf"

        sensorSimulator -> eventBroker "Publishes sensor telemetry events" "NATS / Protobuf"

        telemetryProcessor -> eventBroker "Consumes telemetry and publishes processed events" "NATS JetStream / Protobuf"

        telemetryProcessor -> operationalDatabase "Persists telemetry, operational state and generated alerts" "JDBC / SQL"

        situationApi -> operationalDatabase "Queries operational information and persists alert acknowledgements" "JDBC / SQL"

        situationApi -> eventBroker "Consumes operational updates and publishes acknowledgement events" "NATS / Protobuf"
    }

    views {
        systemContext situation "SystemContext" {
            include *
            autoLayout tb
            title "Project SITUATION - System Context"
            description "Target system context for the initial MVP."
        }

        container situation "Containers" {
            include *
            autoLayout tb
            title "Project SITUATION - Container Diagram"
            description "Target container architecture for the distributed MVP."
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

            element "Database" {
                shape Cylinder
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

