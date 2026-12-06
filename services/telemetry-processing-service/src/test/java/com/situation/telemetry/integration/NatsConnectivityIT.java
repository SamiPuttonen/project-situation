package com.situation.telemetry.integration;

import io.nats.client.Connection;
import io.nats.client.Nats;
import io.nats.client.Options;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(15)
class NatsConnectivityIT {

    private static final String EXPECTED_NATS_URL =
            "nats://127.0.0.1:14222";

    // INT-INFRA-001
    @Test
    void shouldConnectToIsolatedNatsServer()
            throws Exception {

        String natsUrl = System.getProperty(
                "integration.nats.url",
                EXPECTED_NATS_URL
        );

        assertEquals(
                EXPECTED_NATS_URL,
                natsUrl,
                "Integration tests must use the isolated NATS server"
        );

        Options options = new Options.Builder()
                .server(natsUrl)
                .connectionName("telemetry-integration-test")
                .connectionTimeout(Duration.ofSeconds(5))
                .maxReconnects(0)
                .build();

        try (Connection connection = Nats.connect(options)) {

            assertEquals(
                    Connection.Status.CONNECTED,
                    connection.getStatus()
            );

            assertNotNull(connection.jetStream());

            assertNotNull(
                    connection.jetStreamManagement()
                            .getAccountStatistics()
            );
        }
    }
}
