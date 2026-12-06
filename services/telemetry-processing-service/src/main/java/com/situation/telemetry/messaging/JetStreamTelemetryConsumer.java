package com.situation.telemetry.messaging;

import com.situation.telemetry.config.ConsumerProperties;
import com.situation.telemetry.config.NatsProperties;

import io.nats.client.JetStream;
import io.nats.client.JetStreamApiException;
import io.nats.client.JetStreamSubscription;
import io.nats.client.Message;
import io.nats.client.PullSubscribeOptions;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Component
public final class JetStreamTelemetryConsumer
        implements TelemetryConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(
                    JetStreamTelemetryConsumer.class
            );

    private final ConsumerProperties consumerProperties;
    private final JetStreamSubscription subscription;

    public JetStreamTelemetryConsumer(
            JetStream jetStream,
            NatsProperties natsProperties,
            ConsumerProperties consumerProperties
    ) throws IOException, JetStreamApiException {

        this.consumerProperties = consumerProperties;

        log.info(
                "Binding to JetStream consumer: stream={}, consumer={}",
                natsProperties.stream(),
                natsProperties.consumer()
        );

        PullSubscribeOptions options =
                PullSubscribeOptions.bind(
                        natsProperties.stream(),
                        natsProperties.consumer()
                );

        this.subscription = jetStream.subscribe(
                null,
                options
        );

        log.info(
                "JetStream consumer initialized: batchSize={}, fetchTimeout={}",
                consumerProperties.batchSize(),
                consumerProperties.fetchTimeout()
        );
    }

    @Override
    public List<Message> fetch()
            throws IOException, InterruptedException {

        return subscription.fetch(
                consumerProperties.batchSize(),
                consumerProperties.fetchTimeout()
        );
    }
}
