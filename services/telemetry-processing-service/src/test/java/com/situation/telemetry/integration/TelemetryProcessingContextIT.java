package com.situation.telemetry.integration;

import com.situation.telemetry.TelemetryProcessingApplication;
import com.situation.telemetry.config.ConsumerProperties;
import com.situation.telemetry.config.NatsProperties;
import com.situation.telemetry.config.RuntimeProperties;
import com.situation.telemetry.messaging.TelemetryConsumer;
import com.situation.telemetry.messaging.TelemetryEventDeserializer;
import com.situation.telemetry.messaging.TelemetryMessageHandler;
import com.situation.telemetry.monitoring.NatsHealthIndicator;
import com.situation.telemetry.monitoring.ProcessingStatistics;
import com.situation.telemetry.monitoring.TelemetryWorkerHealthIndicator;
import com.situation.telemetry.processing.TelemetryEventProcessor;
import com.situation.telemetry.runtime.TelemetryConsumerRuntime;
import com.situation.telemetry.validation.TelemetryEventValidator;

import io.nats.client.Connection;
import io.nats.client.JetStream;
import io.nats.client.JetStreamManagement;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.contributor.Status;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.annotation.DirtiesContext;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        classes = TelemetryProcessingApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "situation.nats.url=nats://127.0.0.1:14222",
                "situation.nats.connection-name=telemetry-context-it",
                "situation.nats.stream=TELEMETRY",
                "situation.nats.consumer=TELEMETRY_PROCESSOR",
                "situation.nats.connection-timeout=5s",
                "situation.consumer.batch-size=10",
                "situation.consumer.fetch-timeout=1s",
                "situation.runtime.auto-startup=false",
                "situation.runtime.failure-backoff=2s",
                "situation.runtime.shutdown-timeout=15s"
        }
)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(15)
class TelemetryProcessingContextIT {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private NatsProperties natsProperties;

    @Autowired
    private ConsumerProperties consumerProperties;

    @Autowired
    private RuntimeProperties runtimeProperties;

    @Autowired
    private Connection connection;

    @Autowired
    private JetStream jetStream;

    @Autowired
    private JetStreamManagement jetStreamManagement;

    @Autowired
    private TelemetryConsumerRuntime runtime;

    @Autowired
    private ProcessingStatistics statistics;

    @Autowired
    private NatsHealthIndicator natsHealthIndicator;

    @Autowired
    private TelemetryWorkerHealthIndicator workerHealthIndicator;

    // CTX-001
    @Test
    void shouldLoadApplicationContext() {

        assertNotNull(applicationContext);
    }

    // CTX-002
    @Test
    void shouldUseIsolatedNatsEndpoint() {

        assertEquals(
                "nats://127.0.0.1:14222",
                natsProperties.url()
        );

        assertEquals(
                "telemetry-context-it",
                natsProperties.connectionName()
        );
    }

    // CTX-003
    @Test
    void shouldBindConfigurationProperties() {

        assertAll(
                () -> assertEquals(
                        "TELEMETRY",
                        natsProperties.stream()
                ),
                () -> assertEquals(
                        "TELEMETRY_PROCESSOR",
                        natsProperties.consumer()
                ),
                () -> assertEquals(
                        Duration.ofSeconds(5),
                        natsProperties.connectionTimeout()
                ),
                () -> assertEquals(
                        10,
                        consumerProperties.batchSize()
                ),
                () -> assertEquals(
                        Duration.ofSeconds(1),
                        consumerProperties.fetchTimeout()
                ),
                () -> assertFalse(
                        runtimeProperties.autoStartup()
                ),
                () -> assertEquals(
                        Duration.ofSeconds(2),
                        runtimeProperties.failureBackoff()
                ),
                () -> assertEquals(
                        Duration.ofSeconds(15),
                        runtimeProperties.shutdownTimeout()
                )
        );
    }

    // CTX-004
    @Test
    void shouldEstablishRealNatsConnection() {

        assertEquals(
                Connection.Status.CONNECTED,
                connection.getStatus()
        );
    }

    // CTX-005
    @Test
    void shouldExposeJetStreamApis() throws Exception {

        assertNotNull(jetStream);
        assertNotNull(jetStreamManagement);

        assertNotNull(
                jetStreamManagement.getAccountStatistics()
        );
    }

    // CTX-006
    @Test
    void shouldAccessTelemetryStream() throws Exception {

        var streamInfo = jetStreamManagement.getStreamInfo(
                natsProperties.stream()
        );

        assertEquals(
                "TELEMETRY",
                streamInfo.getConfiguration().getName()
        );

        assertTrue(
                streamInfo.getConfiguration()
                        .getSubjects()
                        .contains("situation.telemetry.>")
        );
    }

    // CTX-007
    @Test
    void shouldAccessDurableConsumer() throws Exception {

        var consumerInfo = jetStreamManagement.getConsumerInfo(
                natsProperties.stream(),
                natsProperties.consumer()
        );

        assertEquals(
                "TELEMETRY_PROCESSOR",
                consumerInfo.getName()
        );
    }

    // CTX-008
    @Test
    void shouldInitializeMessagingComponents() {

        assertAll(
                () -> assertNotNull(
                        applicationContext.getBean(
                                TelemetryConsumer.class
                        )
                ),
                () -> assertNotNull(
                        applicationContext.getBean(
                                TelemetryEventDeserializer.class
                        )
                ),
                () -> assertNotNull(
                        applicationContext.getBean(
                                TelemetryEventValidator.class
                        )
                ),
                () -> assertNotNull(
                        applicationContext.getBean(
                                TelemetryMessageHandler.class
                        )
                )
        );
    }

    // CTX-009
    @Test
    void shouldInitializeProcessingComponents() {

        assertAll(
                () -> assertNotNull(
                        applicationContext.getBean(
                                TelemetryEventProcessor.class
                        )
                ),
                () -> assertNotNull(statistics),
                () -> assertNotNull(runtime)
        );
    }

    // CTX-010
    @Test
    void shouldKeepConsumerRuntimeDisabled() {

        assertFalse(runtime.isAutoStartup());
        assertFalse(runtime.isRunning());
    }

    // CTX-011
    @Test
    void shouldHaveEmptyProcessingStatistics() {

        var snapshot = statistics.snapshot();

        assertAll(
                () -> assertEquals(0, snapshot.fetchedBatches()),
                () -> assertEquals(0, snapshot.receivedMessages()),
                () -> assertEquals(0, snapshot.acknowledgedMessages()),
                () -> assertEquals(0, snapshot.retryRequestedMessages()),
                () -> assertEquals(0, snapshot.terminatedMessages()),
                () -> assertEquals(0, snapshot.fetchFailures()),
                () -> assertEquals(0, snapshot.handlingFailures())
        );
    }

    // CTX-012
    @Test
    void shouldReportNatsHealthUp() {

        assertEquals(
                Status.UP,
                natsHealthIndicator.health().getStatus()
        );
    }

    // CTX-013
    @Test
    void shouldReportDisabledWorkerAsHealthy() {

        var health = workerHealthIndicator.health();

        assertAll(
                () -> assertEquals(
                        Status.UP,
                        health.getStatus()
                ),
                () -> assertEquals(
                        false,
                        health.getDetails().get("workerRunning")
                ),
                () -> assertEquals(
                        false,
                        health.getDetails().get("autoStartup")
                ),
                () -> assertEquals(
                        "DISABLED",
                        health.getDetails().get("state")
                )
        );
    }
}
