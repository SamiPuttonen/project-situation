package com.situation.telemetry.messaging;

import com.situation.telemetry.config.ConsumerProperties;
import com.situation.telemetry.config.NatsProperties;

import io.nats.client.JetStream;
import io.nats.client.JetStreamApiException;
import io.nats.client.JetStreamSubscription;
import io.nats.client.Message;
import io.nats.client.PullSubscribeOptions;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JetStreamTelemetryConsumerTest {

    private static final String STREAM = "TELEMETRY";
    private static final String CONSUMER = "TELEMETRY_PROCESSOR";

    private static final int BATCH_SIZE = 10;

    private static final Duration FETCH_TIMEOUT =
            Duration.ofSeconds(1);

    private JetStream jetStream;
    private JetStreamSubscription subscription;

    private NatsProperties natsProperties;
    private ConsumerProperties consumerProperties;

    @BeforeEach
    void setUp() throws Exception {

        jetStream = mock(JetStream.class);

        subscription = mock(JetStreamSubscription.class);

        natsProperties = new NatsProperties(
                "nats://127.0.0.1:4222",
                "telemetry-processing-service",
                Duration.ofSeconds(5),
                Duration.ofSeconds(2),
                -1,
                STREAM,
                CONSUMER
        );

        consumerProperties = new ConsumerProperties(
                BATCH_SIZE,
                FETCH_TIMEOUT
        );

        when(jetStream.subscribe(
                isNull(),
                any(PullSubscribeOptions.class)))
                .thenReturn(subscription);
    }

    // JSC-001

    @Test
    void shouldBindToConfiguredStreamAndConsumer()
            throws Exception {

        createConsumer();

        ArgumentCaptor<PullSubscribeOptions> captor =
                ArgumentCaptor.forClass(
                        PullSubscribeOptions.class);

        verify(jetStream).subscribe(
                isNull(),
                captor.capture()
        );

        PullSubscribeOptions options = captor.getValue();

        assertAll(
                () -> assertEquals(
                        STREAM, options.getStream()),
                () -> assertEquals(
                        CONSUMER, options.getName()),
                () -> assertTrue(options.isBind()),
                () -> assertTrue(options.isPull())
        );

        verifyNoInteractions(subscription);
    }
    // JSC-002

    @Test
    void shouldReturnFetchedMessages()
            throws Exception {

        Message first = mock(Message.class);
        Message second = mock(Message.class);

        List<Message> expected = List.of(first, second);

        when(subscription.fetch(
                BATCH_SIZE, FETCH_TIMEOUT))
                .thenReturn(expected);

        JetStreamTelemetryConsumer consumer =
                createConsumer();

        List<Message> actual = consumer.fetch();

        assertSame(expected, actual);

        verify(subscription).fetch(
                BATCH_SIZE,
                FETCH_TIMEOUT
        );
    }

    // JSC-003

    @Test
    void shouldReturnEmptyBatch()
            throws Exception {

        when(subscription.fetch(
                BATCH_SIZE, FETCH_TIMEOUT))
                .thenReturn(List.of());

        JetStreamTelemetryConsumer consumer =
                createConsumer();

        List<Message> messages = consumer.fetch();

        assertNotNull(messages);
        assertTrue(messages.isEmpty());

        verify(subscription).fetch(
                BATCH_SIZE,
                FETCH_TIMEOUT
        );
    }

    // JSC-004

    @Test
    void shouldUseConfiguredBatchSizeAndTimeout()
            throws Exception {

        int customBatchSize = 25;

        Duration customTimeout =
                Duration.ofMillis(750);

        ConsumerProperties customProperties =
                new ConsumerProperties(
                        customBatchSize,
                        customTimeout
                );

        when(subscription.fetch(
                customBatchSize, customTimeout))
                .thenReturn(List.of());

        JetStreamTelemetryConsumer consumer =
                new JetStreamTelemetryConsumer(
                        jetStream,
                        natsProperties,
                        customProperties
                );

        consumer.fetch();

        verify(subscription).fetch(
                customBatchSize,
                customTimeout
        );

        verifyNoMoreInteractions(subscription);
    }

    // JSC-005

    @Test
    void shouldSupportConsecutiveFetchOperations()
            throws Exception {

        List<Message> firstBatch =
                List.of(mock(Message.class));

        List<Message> secondBatch =
                List.of(
                        mock(Message.class),
                        mock(Message.class)
                );

        when(subscription.fetch(
                BATCH_SIZE, FETCH_TIMEOUT))
                .thenReturn(firstBatch)
                .thenReturn(secondBatch)
                .thenReturn(List.of());

        JetStreamTelemetryConsumer consumer =
                createConsumer();

        assertSame(firstBatch, consumer.fetch());
        assertSame(secondBatch, consumer.fetch());
        assertTrue(consumer.fetch().isEmpty());

        verify(subscription, times(3))
                .fetch(BATCH_SIZE, FETCH_TIMEOUT);

        verify(jetStream, times(1))
                .subscribe(
                        isNull(),
                        any(PullSubscribeOptions.class)
                );
    }

    // JSC-006

    @Test
    void shouldNotAcknowledgeFetchedMessages()
            throws Exception {

        Message first = mock(Message.class);
        Message second = mock(Message.class);

        when(subscription.fetch(
                BATCH_SIZE, FETCH_TIMEOUT))
                .thenReturn(List.of(first, second));

        JetStreamTelemetryConsumer consumer =
                createConsumer();

        List<Message> messages = consumer.fetch();

        assertEquals(2, messages.size());

        verifyNoInteractions(first, second);
    }

    // JSC-007

    @Test
    void shouldPropagateSubscriptionIOException()
            throws Exception {

        IOException expected =
                new IOException("Subscription unavailable");

        when(jetStream.subscribe(
                isNull(),
                any(PullSubscribeOptions.class)))
                .thenThrow(expected);

        IOException actual = assertThrows(
                IOException.class,
                this::createConsumer
        );

        assertSame(expected, actual);

        verifyNoInteractions(subscription);
    }

    // JSC-008

    @Test
    void shouldPropagateJetStreamApiException()
            throws Exception {

        JetStreamApiException expected =
                mock(JetStreamApiException.class);

        when(jetStream.subscribe(
                isNull(),
                any(PullSubscribeOptions.class)))
                .thenThrow(expected);

        JetStreamApiException actual = assertThrows(
                JetStreamApiException.class,
                this::createConsumer
        );

        assertSame(expected, actual);

        verifyNoInteractions(subscription);
    }

    // JSC-009

    @Test
    void shouldPropagateUnexpectedSubscriptionFailure()
            throws Exception {

        IllegalStateException expected =
                new IllegalStateException(
                        "Unexpected subscription failure");

        when(jetStream.subscribe(
                isNull(),
                any(PullSubscribeOptions.class)))
                .thenThrow(expected);

        IllegalStateException actual = assertThrows(
                IllegalStateException.class,
                this::createConsumer
        );

        assertSame(expected, actual);

        verifyNoInteractions(subscription);
    }

    // JSC-010

    @Test
    void shouldPropagateUnexpectedFetchFailure()
            throws Exception {

        IllegalStateException expected =
                new IllegalStateException(
                        "Unexpected fetch failure");

        when(subscription.fetch(
                BATCH_SIZE, FETCH_TIMEOUT))
                .thenThrow(expected);

        JetStreamTelemetryConsumer consumer =
                createConsumer();

        IllegalStateException actual = assertThrows(
                IllegalStateException.class,
                consumer::fetch
        );

        assertSame(expected, actual);

        verify(subscription).fetch(
                BATCH_SIZE,
                FETCH_TIMEOUT
        );
    }

    private JetStreamTelemetryConsumer createConsumer()
            throws IOException, JetStreamApiException {

        return new JetStreamTelemetryConsumer(
                jetStream,
                natsProperties,
                consumerProperties
        );
    }
}
