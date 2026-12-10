package com.situation.telemetry.integration;

import com.google.protobuf.Timestamp;
import com.situation.contracts.common.v1.EventMetadata;
import com.situation.contracts.telemetry.v1.MobileUnitPositionEvent;
import com.situation.telemetry.config.ConsumerProperties;
import com.situation.telemetry.config.NatsProperties;
import com.situation.telemetry.messaging.JetStreamTelemetryConsumer;

import io.nats.client.Connection;
import io.nats.client.JetStream;
import io.nats.client.JetStreamManagement;
import io.nats.client.Nats;
import io.nats.client.Options;
import io.nats.client.PublishOptions;
import io.nats.client.api.AckPolicy;
import io.nats.client.api.ConsumerConfiguration;
import io.nats.client.api.ConsumerInfo;
import io.nats.client.api.DeliverPolicy;
import io.nats.client.api.PublishAck;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

final class NatsIntegrationTestSupport implements AutoCloseable {

    static final String NATS_URL =
            "nats://127.0.0.1:24222";

    static final String STREAM = "TELEMETRY";

    static final String POSITION_SUBJECT =
            "situation.telemetry.mobileunit.position.v1";

    private final Connection connection;
    private final JetStream jetStream;
    private final JetStreamManagement management;
    private final String consumerName;

    private NatsIntegrationTestSupport(
            Connection connection,
            JetStream jetStream,
            JetStreamManagement management,
            String consumerName
    ) {
        this.connection = connection;
        this.jetStream = jetStream;
        this.management = management;
        this.consumerName = consumerName;
    }

    static NatsIntegrationTestSupport open() throws Exception {
        return open(Duration.ofSeconds(30));
    }

    static NatsIntegrationTestSupport open(Duration ackWait) throws Exception {

        Objects.requireNonNull(ackWait, "ackWait");

        if (ackWait.isZero() || ackWait.isNegative()) {
            throw new IllegalArgumentException(
                    "ACK wait must be positive"
            );
        }

        String consumerName = "IT_" +
                UUID.randomUUID().toString().replace("-", "");

        Options options = new Options.Builder()
                .server(NATS_URL)
                .connectionName("telemetry-processing-it")
                .connectionTimeout(Duration.ofSeconds(5))
                .maxReconnects(0)
                .build();

        Connection connection = Nats.connect(options);

        try {
            JetStream jetStream = connection.jetStream();

            JetStreamManagement management =
                    connection.jetStreamManagement();

            management.getStreamInfo(STREAM);

            ConsumerConfiguration configuration =
                    ConsumerConfiguration.builder()
                            .durable(consumerName)
                            .filterSubject(POSITION_SUBJECT)
                            .deliverPolicy(DeliverPolicy.New)
                            .ackPolicy(AckPolicy.Explicit)
                            .ackWait(ackWait)
                            .maxDeliver(5)
                            .maxAckPending(1000)
                            .build();

            management.addOrUpdateConsumer(
                    STREAM,
                    configuration
            );

            return new NatsIntegrationTestSupport(
                    connection,
                    jetStream,
                    management,
                    consumerName
            );

        } catch (Exception exception) {

            try {
                connection.close();
            } catch (Exception closeException) {
                exception.addSuppressed(closeException);
            }

            throw exception;
        }
    }

    String consumerName() {
        return consumerName;
    }

    Connection connection() {
        return connection;
    }

    JetStreamManagement management() {
        return management;
    }

JetStreamTelemetryConsumer createConsumer()
        throws Exception {

    return createConsumer(connection);
}

JetStreamTelemetryConsumer createConsumer(
        Connection consumerConnection
) throws Exception {

    Objects.requireNonNull(
            consumerConnection,
            "consumerConnection"
    );

    NatsProperties natsProperties = new NatsProperties(
            NATS_URL,
            "telemetry-processing-it",
            Duration.ofSeconds(5),
            Duration.ofSeconds(2),
            0,
            STREAM,
            consumerName
    );

    ConsumerProperties consumerProperties =
            new ConsumerProperties(
                    1,
                    Duration.ofSeconds(2)
            );

    return new JetStreamTelemetryConsumer(
            consumerConnection.jetStream(),
            natsProperties,
            consumerProperties
    );
}

    MobileUnitPositionEvent createPositionEvent() {

        Instant now = Instant.now();

        EventMetadata metadata = EventMetadata.newBuilder()
                .setEventId(UUID.randomUUID().toString())
                .setEventType("telemetry.mobileunit.position")
                .setSchemaVersion(1)
                .setOccurredAt(
                        Timestamp.newBuilder()
                                .setSeconds(now.getEpochSecond())
                                .setNanos(now.getNano())
                                .build()
                )
                .setSource("telemetry-integration-test")
                .build();

        return MobileUnitPositionEvent.newBuilder()
                .setMetadata(metadata)
                .setMobileUnitId("IT-UNIT-001")
                .setLatitude(62.2426)
                .setLongitude(25.7473)
                .build();
    }

    PublishAck publish(MobileUnitPositionEvent event)
            throws Exception {

        Objects.requireNonNull(event, "event");

        PublishOptions options = PublishOptions.builder()
                .expectedStream(STREAM)
                .messageId(event.getMetadata().getEventId())
                .build();

        return jetStream.publish(
                POSITION_SUBJECT,
                event.toByteArray(),
                options
        );
    }

    ConsumerInfo consumerInfo() throws Exception {

        return management.getConsumerInfo(
                STREAM,
                consumerName
        );
    }

    ConsumerInfo awaitConsumerState(
            Predicate<ConsumerInfo> condition,
            Duration timeout
    ) throws Exception {

        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(timeout, "timeout");

        if (timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException(
                    "Timeout must be positive"
            );
        }

        long startedAt = System.nanoTime();
        long timeoutNanos = timeout.toNanos();

        ConsumerInfo lastInfo;

        do {
            lastInfo = consumerInfo();

            if (condition.test(lastInfo)) {
                return lastInfo;
            }

            Thread.sleep(50);

        } while (System.nanoTime() - startedAt < timeoutNanos);

        throw new AssertionError(
                "Expected consumer state not reached within "
                        + timeout
                        + ". Consumer: "
                        + consumerName
                        + ". Last state: "
                        + lastInfo
        );
    }

    @Override
    public void close() throws Exception {

        try (Connection ignored = connection) {

            if (!management.deleteConsumer(
                    STREAM,
                    consumerName
            )) {
                throw new IllegalStateException(
                        "Failed to delete test consumer: "
                                + consumerName
                );
            }
        }
    }

    PublishAck publishRaw(byte[] payload) throws Exception {

        Objects.requireNonNull(payload, "payload");

        PublishOptions options = PublishOptions.builder()
            .expectedStream(STREAM)
            .messageId(UUID.randomUUID().toString())
            .build();


        return jetStream.publish(
            POSITION_SUBJECT,
            payload,
            options
        );
    }

    Connection openConsumerConnection() throws Exception {

        Options options = new Options.Builder()
                .server(NATS_URL)
                .connectionName(
                        "telemetry-durable-consumer-it-"
                                + UUID.randomUUID()
                )
                .connectionTimeout(Duration.ofSeconds(5))
                .maxReconnects(0)
                .build();

        return Nats.connect(options);
    }

}
