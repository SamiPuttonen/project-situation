package com.situation.telemetry.config;

import java.io.IOException;
import java.time.Duration;

import io.nats.client.Connection;
import io.nats.client.ConnectionListener;
import io.nats.client.JetStream;
import io.nats.client.JetStreamManagement;
import io.nats.client.Nats;
import io.nats.client.Options;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
class NatsConfigurationTest {

    private static final String URL =
            "nats://127.0.0.1:14222";

    private static final String CONNECTION_NAME =
            "configuration-unit-test";

    private static final Duration CONNECTION_TIMEOUT =
            Duration.ofSeconds(7);

    private static final Duration RECONNECT_WAIT =
            Duration.ofSeconds(3);

    private static final int MAX_RECONNECTS = 12;

    private final NatsConfiguration configuration =
            new NatsConfiguration();

    private final Connection connection =
            mock(Connection.class);

    @Test
    void shouldConnectUsingConfiguredOptions() throws Exception {

        when(connection.getStatus())
                .thenReturn(Connection.Status.CONNECTED);

        try (MockedStatic<Nats> nats = mockStatic(Nats.class)) {

            nats.when(() -> Nats.connect(any(Options.class)))
                    .thenReturn(connection);

            Connection actual =
                    configuration.natsConnection(createProperties());

            assertSame(connection, actual);

            ArgumentCaptor<Options> captor =
                    ArgumentCaptor.forClass(Options.class);

            nats.verify(() -> Nats.connect(captor.capture()));

            Options options = captor.getValue();

            assertAll(
                    () -> assertEquals(
                            1, options.getServers().size()),
                    () -> assertEquals(
                            URL,
                            options.getServers().get(0).toString()),
                    () -> assertEquals(
                            CONNECTION_NAME,
                            options.getConnectionName()),
                    () -> assertEquals(
                            CONNECTION_TIMEOUT,
                            options.getConnectionTimeout()),
                    () -> assertEquals(
                            RECONNECT_WAIT,
                            options.getReconnectWait()),
                    () -> assertEquals(
                            MAX_RECONNECTS,
                            options.getMaxReconnect()),
                    () -> assertNotNull(
                            options.getConnectionListener())
            );

            verify(connection).getStatus();
        }
    }

    @Test
    void shouldLogConnectionEvent(
            CapturedOutput output
    ) throws Exception {

        when(connection.getStatus())
                .thenReturn(Connection.Status.CONNECTED);

        try (MockedStatic<Nats> nats = mockStatic(Nats.class)) {

            nats.when(() -> Nats.connect(any(Options.class)))
                    .thenReturn(connection);

            configuration.natsConnection(createProperties());

            ArgumentCaptor<Options> captor =
                    ArgumentCaptor.forClass(Options.class);

            nats.verify(() -> Nats.connect(captor.capture()));

            ConnectionListener listener =
                    captor.getValue().getConnectionListener();

            assertNotNull(listener);

            listener.connectionEvent(
                    connection,
                    ConnectionListener.Events.DISCONNECTED
            );

            assertTrue(output.getAll().contains(
                    "NATS connection event: "
                            + ConnectionListener.Events.DISCONNECTED
            ));
        }
    }

    @Test
    void shouldPropagateConnectionIOException() {

        IOException failure =
                new IOException("Simulated connection failure");

        try (MockedStatic<Nats> nats = mockStatic(Nats.class)) {

            nats.when(() -> Nats.connect(any(Options.class)))
                    .thenThrow(failure);

            IOException actual = assertThrows(
                    IOException.class,
                    () -> configuration.natsConnection(
                            createProperties())
            );

            assertSame(failure, actual);
        }
    }

    @Test
    void shouldPropagateInterruptedException() {

        InterruptedException failure =
                new InterruptedException(
                        "Simulated connection interruption"
                );

        try (MockedStatic<Nats> nats = mockStatic(Nats.class)) {

            nats.when(() -> Nats.connect(any(Options.class)))
                    .thenThrow(failure);

            InterruptedException actual = assertThrows(
                    InterruptedException.class,
                    () -> configuration.natsConnection(
                            createProperties())
            );

            assertSame(failure, actual);
        }
    }

    @Test
    void shouldReturnJetStreamContext() throws IOException {

        JetStream jetStream = mock(JetStream.class);

        when(connection.jetStream()).thenReturn(jetStream);

        assertSame(
                jetStream,
                configuration.jetStream(connection)
        );

        verify(connection).jetStream();
    }

    @Test
    void shouldReturnJetStreamManagementContext()
            throws IOException {

        JetStreamManagement management =
                mock(JetStreamManagement.class);

        when(connection.jetStreamManagement())
                .thenReturn(management);

        assertSame(
                management,
                configuration.jetStreamManagement(connection)
        );

        verify(connection).jetStreamManagement();
    }

    @Test
    void shouldPropagateJetStreamIOException()
            throws IOException {

        IOException failure =
                new IOException("Simulated JetStream failure");

        when(connection.jetStream()).thenThrow(failure);

        IOException actual = assertThrows(
                IOException.class,
                () -> configuration.jetStream(connection)
        );

        assertSame(failure, actual);
    }

    private static NatsProperties createProperties() {

        return new NatsProperties(
                URL,
                CONNECTION_NAME,
                CONNECTION_TIMEOUT,
                RECONNECT_WAIT,
                MAX_RECONNECTS,
                "TELEMETRY",
                "TELEMETRY_PROCESSOR"
        );
    }
}
