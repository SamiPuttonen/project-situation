package com.situation.telemetry.monitoring;

import com.situation.telemetry.config.NatsProperties;

import io.nats.client.Connection;
import io.nats.client.JetStreamManagement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import org.mockito.InOrder;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

import java.io.IOException;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NatsHealthIndicatorTest {

    private static final String STREAM = "TELEMETRY";
    private static final String CONSUMER = "TELEMETRY_PROCESSOR";

    private Connection connection;
    private JetStreamManagement jetStreamManagement;
    private NatsHealthIndicator healthIndicator;

    @BeforeEach
    void setUp() {

        connection = mock(Connection.class);
        jetStreamManagement = mock(JetStreamManagement.class);

        NatsProperties properties = new NatsProperties(
                "nats://127.0.0.1:4222",
                "telemetry-processing-service",
                Duration.ofSeconds(5),
                Duration.ofSeconds(2),
                -1,
                STREAM,
                CONSUMER
        );

        healthIndicator = new NatsHealthIndicator(
                connection,
                jetStreamManagement,
                properties
        );

        when(connection.getStatus())
                .thenReturn(Connection.Status.CONNECTED);
    }

    // NHEALTH-001

    @Test
    void shouldReturnUpWhenNatsResourcesAreAvailable()
            throws Exception {

        Health health = healthIndicator.health();

        assertAll(
                () -> assertEquals(
                        Status.UP, health.getStatus()),
                () -> assertEquals(
                        "CONNECTED",
                        health.getDetails().get("connectionStatus")),
                () -> assertEquals(
                        STREAM,
                        health.getDetails().get("stream")),
                () -> assertEquals(
                        CONSUMER,
                        health.getDetails().get("consumer")),
                () -> assertFalse(
                        health.getDetails().containsKey("error"))
        );

        verify(jetStreamManagement).getStreamInfo(STREAM);

        verify(jetStreamManagement)
                .getConsumerInfo(STREAM, CONSUMER);
    }

    // NHEALTH-002

    @ParameterizedTest
    @EnumSource(
            value = Connection.Status.class,
            names = "CONNECTED",
            mode = EnumSource.Mode.EXCLUDE
    )
    void shouldReturnDownForNonConnectedStatus(
            Connection.Status status) {

        when(connection.getStatus()).thenReturn(status);

        Health health = healthIndicator.health();

        assertAll(
                () -> assertEquals(
                        Status.DOWN, health.getStatus()),
                () -> assertEquals(
                        status.name(),
                        health.getDetails().get("connectionStatus")),
                () -> assertFalse(
                        health.getDetails().containsKey("stream")),
                () -> assertFalse(
                        health.getDetails().containsKey("consumer"))
        );

        verifyNoInteractions(jetStreamManagement);
    }

    // NHEALTH-003

    @Test
    void shouldReturnDownWhenStreamLookupFails()
            throws Exception {

        when(jetStreamManagement.getStreamInfo(STREAM))
                .thenThrow(new IOException("Stream unavailable"));

        Health health = healthIndicator.health();

        assertManagementFailure(health, "IOException");
    }

    // NHEALTH-004

    @Test
    void shouldReturnDownWhenConsumerLookupFails()
            throws Exception {

        when(jetStreamManagement.getConsumerInfo(STREAM, CONSUMER))
                .thenThrow(new IOException("Consumer unavailable"));

        Health health = healthIndicator.health();

        assertManagementFailure(health, "IOException");

        verify(jetStreamManagement).getStreamInfo(STREAM);

        verify(jetStreamManagement)
                .getConsumerInfo(STREAM, CONSUMER);
    }

    // NHEALTH-005

    @Test
    void shouldReturnDownWhenUnexpectedExceptionOccurs()
            throws Exception {

        when(jetStreamManagement.getStreamInfo(STREAM))
                .thenThrow(new IllegalStateException(
                        "Unexpected management failure"));

        Health health = healthIndicator.health();

        assertManagementFailure(
                health,
                "IllegalStateException"
        );
    }

    // NHEALTH-006

    @Test
    void shouldNotCheckConsumerWhenStreamLookupFails()
            throws Exception {

        when(jetStreamManagement.getStreamInfo(STREAM))
                .thenThrow(new IOException("Stream unavailable"));

        Health health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus());

        verify(jetStreamManagement).getStreamInfo(STREAM);

        verify(jetStreamManagement, never())
                .getConsumerInfo(anyString(), anyString());
    }

    // NHEALTH-007

    @Test
    void shouldNotCheckJetStreamWhenDisconnected() {

        when(connection.getStatus())
                .thenReturn(Connection.Status.DISCONNECTED);

        Health health = healthIndicator.health();

        assertEquals(Status.DOWN, health.getStatus());

        verifyNoInteractions(jetStreamManagement);
    }

    // NHEALTH-008

    @Test
    void shouldRecoverAfterReconnection()
            throws Exception {

        when(connection.getStatus())
                .thenReturn(
                        Connection.Status.DISCONNECTED,
                        Connection.Status.CONNECTED
                );

        Health disconnectedHealth = healthIndicator.health();

        Health recoveredHealth = healthIndicator.health();

        assertAll(
                () -> assertEquals(
                        Status.DOWN,
                        disconnectedHealth.getStatus()),
                () -> assertEquals(
                        Status.UP,
                        recoveredHealth.getStatus()),
                () -> assertEquals(
                        "CONNECTED",
                        recoveredHealth.getDetails()
                                .get("connectionStatus"))
        );

        verify(jetStreamManagement, times(1))
                .getStreamInfo(STREAM);

        verify(jetStreamManagement, times(1))
                .getConsumerInfo(STREAM, CONSUMER);
    }

    // NHEALTH-009

    @Test
    void shouldRecoverAfterTemporaryManagementFailure()
            throws Exception {

        when(jetStreamManagement.getStreamInfo(STREAM))
                .thenThrow(new IOException("Temporary failure"))
                .thenReturn(null);

        Health failedHealth = healthIndicator.health();

        Health recoveredHealth = healthIndicator.health();

        assertAll(
                () -> assertEquals(
                        Status.DOWN,
                        failedHealth.getStatus()),
                () -> assertEquals(
                        "IOException",
                        failedHealth.getDetails().get("error")),
                () -> assertEquals(
                        Status.UP,
                        recoveredHealth.getStatus()),
                () -> assertFalse(
                        recoveredHealth.getDetails()
                                .containsKey("error"))
        );

        verify(jetStreamManagement, times(2))
                .getStreamInfo(STREAM);

        verify(jetStreamManagement, times(1))
                .getConsumerInfo(STREAM, CONSUMER);
    }

    // NHEALTH-010

    @Test
    void shouldCheckResourcesInCorrectOrder()
            throws Exception {

        Health health = healthIndicator.health();

        assertEquals(Status.UP, health.getStatus());

        InOrder inOrder = inOrder(
                connection,
                jetStreamManagement
        );

        inOrder.verify(connection).getStatus();

        inOrder.verify(jetStreamManagement)
                .getStreamInfo(STREAM);

        inOrder.verify(jetStreamManagement)
                .getConsumerInfo(STREAM, CONSUMER);
    }

    private static void assertManagementFailure(
            Health health,
            String expectedError) {

        assertAll(
                () -> assertEquals(
                        Status.DOWN,
                        health.getStatus()),
                () -> assertEquals(
                        "CONNECTED",
                        health.getDetails().get("connectionStatus")),
                () -> assertEquals(
                        expectedError,
                        health.getDetails().get("error")),
                () -> assertFalse(
                        health.getDetails().containsKey("stream")),
                () -> assertFalse(
                        health.getDetails().containsKey("consumer"))
        );
    }
}
