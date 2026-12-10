package com.situation.telemetry.config;

import io.nats.client.Connection;
import io.nats.client.JetStream;
import io.nats.client.JetStreamManagement;
import io.nats.client.Nats;
import io.nats.client.Options;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

@Configuration(proxyBeanMethods = false)
public class NatsConfiguration {

    private static final Logger log =
            LoggerFactory.getLogger(NatsConfiguration.class);

    @Bean(destroyMethod = "close")
    public Connection natsConnection(
            NatsProperties properties
    ) throws IOException, InterruptedException {

        var options = new Options.Builder()
                .server(properties.url())
                .connectionName(properties.connectionName())
                .connectionTimeout(properties.connectionTimeout())
                .reconnectWait(properties.reconnectWait())
                .maxReconnects(properties.maxReconnects())
                .connectionListener((connection, event) ->
                        log.info(
                                "NATS connection event: {}",
                                event
                        )
                )
                .build();

        log.info(
                "Connecting to NATS: {}",
                properties.url()
        );

        Connection connection = Nats.connect(options);

        log.info(
                "NATS connection established: status={}",
                connection.getStatus()
        );

        return connection;
    }

    @Bean
    public JetStream jetStream(
            Connection connection
    ) throws IOException {

        log.info("Initializing JetStream context");

        return connection.jetStream();
    }

    @Bean
    public JetStreamManagement jetStreamManagement(
            Connection connection
    ) throws IOException {

        log.info("Initializing JetStream management context");

        return connection.jetStreamManagement();
    }
}
