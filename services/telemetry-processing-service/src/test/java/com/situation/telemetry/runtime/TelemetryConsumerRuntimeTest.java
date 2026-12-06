package com.situation.telemetry.runtime;

import com.situation.telemetry.config.RuntimeProperties;
import com.situation.telemetry.messaging.TelemetryConsumer;
import com.situation.telemetry.messaging.TelemetryMessageHandler;
import com.situation.telemetry.monitoring.ProcessingStatistics;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Timeout(10)
class TelemetryConsumerRuntimeTest {

    private TelemetryConsumer consumer;

    private TelemetryMessageHandler messageHandler;

    private ProcessingStatistics statistics;

    private TelemetryConsumerRuntime runtime;

    @BeforeEach
    void setUp() {

        consumer = mock(TelemetryConsumer.class);

        messageHandler =
                mock(TelemetryMessageHandler.class);

        statistics = new ProcessingStatistics();

        runtime = createRuntime(
                false,
                Duration.ofSeconds(2)
        );
    }

    @AfterEach
    void tearDown() {

        runtime.stop();

        assertFalse(
                runtime.isRunning(),
                "Consumer worker must terminate after test"
        );
    }

    // LIFE-001
    @Test
    void shouldInitiallyBeStopped() {

        assertFalse(runtime.isRunning());

        verifyNoInteractions(consumer);
    }

    // LIFE-002
    @Test
    void shouldDisableAutomaticStartup() {

        assertFalse(runtime.isAutoStartup());
    }

    // LIFE-003
    @Test
    void shouldEnableAutomaticStartup() {

        runtime = createRuntime(
                true,
                Duration.ofSeconds(2)
        );

        assertTrue(runtime.isAutoStartup());

        assertFalse(runtime.isRunning());
    }

    // LIFE-004
    @Test
    void shouldStartWorkerThread()
            throws Exception {

        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        configureBlockingFetch(entered, release);

        try {

            runtime.start();

            awaitLatch(entered);

            assertTrue(runtime.isRunning());

            verify(consumer).fetch();

        } finally {

            release.countDown();
        }
    }

    // LIFE-005
    @Test
    void shouldIgnoreRepeatedStart()
            throws Exception {

        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        configureBlockingFetch(entered, release);

        try {

            runtime.start();

            awaitLatch(entered);

            runtime.start();
            runtime.start();

            assertTrue(runtime.isRunning());

            verify(consumer, times(1)).fetch();

        } finally {

            release.countDown();
        }
    }

    // LIFE-006
    @Test
    void shouldStopWorkerGracefully()
            throws Exception {

        CountDownLatch entered = new CountDownLatch(1);

        AtomicBoolean interrupted =
                new AtomicBoolean(false);

        when(consumer.fetch())
                .thenAnswer(invocation -> {

                    entered.countDown();

                    try {

                        Thread.sleep(
                                Duration.ofMillis(100)
                        );

                    } catch (InterruptedException exception) {

                        interrupted.set(true);

                        throw exception;
                    }

                    return List.of();
                });

        runtime.start();

        awaitLatch(entered);

        runtime.stop();

        assertFalse(runtime.isRunning());

        assertFalse(interrupted.get());

        assertEquals(
                0,
                statistics.snapshot().fetchFailures()
        );
    }

    // LIFE-007
    @Test
    void shouldAllowStopBeforeStart() {

        assertDoesNotThrow(() -> runtime.stop());

        assertFalse(runtime.isRunning());

        verifyNoInteractions(consumer);
    }

    // LIFE-008
    @Test
    void shouldAllowRepeatedStop()
            throws Exception {

        CountDownLatch entered = new CountDownLatch(1);

        when(consumer.fetch())
                .thenAnswer(invocation -> {

                    entered.countDown();

                    return List.of();
                });

        runtime.start();

        awaitLatch(entered);

        runtime.stop();
        runtime.stop();
        runtime.stop();

        assertFalse(runtime.isRunning());
    }

    // LIFE-009
    @Test
    void shouldCreateNewThreadOnRestart()
            throws Exception {

        AtomicReference<Thread> firstThread =
                new AtomicReference<>();

        AtomicReference<Thread> secondThread =
                new AtomicReference<>();

        CountDownLatch firstEntered =
                new CountDownLatch(1);

        CountDownLatch secondEntered =
                new CountDownLatch(1);

        when(consumer.fetch())
                .thenAnswer(invocation -> {

                    firstThread.set(
                            Thread.currentThread()
                    );

                    firstEntered.countDown();

                    return List.of();
                });

        runtime.start();

        awaitLatch(firstEntered);

        runtime.stop();

        assertFalse(runtime.isRunning());

        assertFalse(firstThread.get().isAlive());

        when(consumer.fetch())
                .thenAnswer(invocation -> {

                    secondThread.set(
                            Thread.currentThread()
                    );

                    secondEntered.countDown();

                    return List.of();
                });

        runtime.start();

        awaitLatch(secondEntered);

        assertTrue(runtime.isRunning());

        assertNotSame(
                firstThread.get(),
                secondThread.get()
        );

        runtime.stop();

        assertFalse(secondThread.get().isAlive());
    }

    // LIFE-010
    @Test
    void shouldInvokeLifecycleCallback()
            throws Exception {

        CountDownLatch entered =
                new CountDownLatch(1);

        CountDownLatch callbackCompleted =
                new CountDownLatch(1);

        AtomicBoolean runningAtCallback =
                new AtomicBoolean(true);

        when(consumer.fetch())
                .thenAnswer(invocation -> {

                    entered.countDown();

                    return List.of();
                });

        runtime.start();

        awaitLatch(entered);

        runtime.stop(() -> {

            runningAtCallback.set(
                    runtime.isRunning()
            );

            callbackCompleted.countDown();
        });

        awaitLatch(callbackCompleted);

        assertFalse(runningAtCallback.get());

        assertFalse(runtime.isRunning());
    }

    // LIFE-011
    @Test
    void shouldInterruptWorkerAfterShutdownTimeout()
            throws Exception {

        runtime = createRuntime(
                false,
                Duration.ofMillis(50)
        );

        CountDownLatch entered =
                new CountDownLatch(1);

        CountDownLatch release =
                new CountDownLatch(1);

        AtomicBoolean interrupted =
                new AtomicBoolean(false);

        when(consumer.fetch())
                .thenAnswer(invocation -> {

                    entered.countDown();

                    try {

                        release.await();

                    } catch (InterruptedException exception) {

                        interrupted.set(true);

                        throw exception;
                    }

                    return List.of();
                });

        try {

            runtime.start();

            awaitLatch(entered);

            runtime.stop();

            assertTrue(interrupted.get());

            assertFalse(runtime.isRunning());

            assertEquals(
                    0,
                    statistics.snapshot().fetchFailures()
            );

        } finally {

            release.countDown();
        }
    }

    // LIFE-012
    @Test
    void shouldReflectUnexpectedWorkerTermination()
            throws Exception {

        AtomicReference<Thread> workerThread =
                new AtomicReference<>();

        CountDownLatch entered =
                new CountDownLatch(1);

        when(consumer.fetch())
                .thenAnswer(invocation -> {

                    workerThread.set(
                            Thread.currentThread()
                    );

                    entered.countDown();

                    throw new AssertionError(
                            "Simulated fatal worker failure"
                    );
                });

        runtime.start();

        awaitLatch(entered);

        workerThread.get().join(
                Duration.ofSeconds(2)
        );

        assertFalse(workerThread.get().isAlive());

        assertFalse(runtime.isRunning());
    }

    // LIFE-013
    @Test
    void shouldUseHighestLifecyclePhase() {

        assertEquals(
                Integer.MAX_VALUE,
                runtime.getPhase()
        );
    }

    // LIFE-014
    @Test
    void shouldUseExpectedWorkerThreadName()
            throws Exception {

        AtomicReference<Thread> workerThread =
                new AtomicReference<>();

        CountDownLatch entered =
                new CountDownLatch(1);

        CountDownLatch release =
                new CountDownLatch(1);

        when(consumer.fetch())
                .thenAnswer(invocation -> {

                    workerThread.set(
                            Thread.currentThread()
                    );

                    entered.countDown();

                    release.await();

                    return List.of();
                });

        try {

            runtime.start();

            awaitLatch(entered);

            Thread thread = workerThread.get();

            assertEquals(
                    "telemetry-consumer-worker",
                    thread.getName()
            );

            assertFalse(thread.isDaemon());

            assertFalse(thread.isVirtual());

            assertNotSame(
                    Thread.currentThread(),
                    thread
            );

        } finally {

            release.countDown();
        }
    }

// LIFE-015
@Test
void shouldAllowWorkerToRequestItsOwnShutdown()
        throws Exception {

    AtomicReference<Thread> workerThread =
            new AtomicReference<>();

    AtomicBoolean interrupted =
            new AtomicBoolean(false);

    CountDownLatch stopReturned =
            new CountDownLatch(1);

    when(consumer.fetch())
            .thenAnswer(invocation -> {

                workerThread.set(
                        Thread.currentThread()
                );

                runtime.stop();

                interrupted.set(
                        Thread.currentThread().isInterrupted()
                );

                stopReturned.countDown();

                return List.of();
            });

    runtime.start();

    awaitLatch(stopReturned);

    Thread thread = workerThread.get();

    thread.join(Duration.ofSeconds(2));

    assertAll(
            () -> assertFalse(thread.isAlive()),
            () -> assertFalse(runtime.isRunning()),
            () -> assertFalse(interrupted.get()),
            () -> assertEquals(
                    0, statistics.snapshot().fetchFailures())
    );

    verify(consumer, times(1)).fetch();

    verifyNoInteractions(messageHandler);
}


// LIFE-016
@Test
void shouldKeepRuntimeRunningWhenWorkerIgnoresInterrupt()
        throws Exception {

    runtime = createRuntime(
            false,
            Duration.ofMillis(50)
    );

    CountDownLatch entered =
            new CountDownLatch(1);

    CountDownLatch release =
            new CountDownLatch(1);

    AtomicBoolean interrupted =
            new AtomicBoolean(false);

    AtomicReference<Thread> workerThread =
            new AtomicReference<>();

    when(consumer.fetch())
            .thenAnswer(invocation -> {

                workerThread.set(
                        Thread.currentThread()
                );

                entered.countDown();

                while (true) {

                    try {

                        release.await();

                        break;

                    } catch (InterruptedException exception) {

                        interrupted.set(true);
                    }
                }

                return List.of();
            });

    try {

        runtime.start();

        awaitLatch(entered);

        runtime.stop();

        assertAll(
                () -> assertTrue(interrupted.get()),
                () -> assertTrue(runtime.isRunning()),
                () -> assertTrue(workerThread.get().isAlive())
        );

    } finally {

        release.countDown();

        runtime.stop();
    }

    assertFalse(runtime.isRunning());

    assertFalse(workerThread.get().isAlive());

    verify(consumer, times(1)).fetch();

    verifyNoInteractions(messageHandler);
}

@Test
void shouldInvokeCallbackWhenAlreadyStopped() {

    AtomicBoolean callbackInvoked =
            new AtomicBoolean(false);

    runtime.stop(() ->
            callbackInvoked.set(true)
    );

    assertTrue(callbackInvoked.get());

    assertFalse(runtime.isRunning());

    verifyNoInteractions(consumer);
}


@Test
void shouldWaitForWorkerBeforeInvokingCallback()
        throws Exception {

    CountDownLatch entered =
            new CountDownLatch(1);

    CountDownLatch release =
            new CountDownLatch(1);

    CountDownLatch callbackCompleted =
            new CountDownLatch(1);

    configureBlockingFetch(entered, release);

    try {

        runtime.start();

        awaitLatch(entered);

        runtime.stop(callbackCompleted::countDown);

        assertFalse(
                callbackCompleted.await(
                        100,
                        TimeUnit.MILLISECONDS
                )
        );

    } finally {

        release.countDown();
    }

    awaitLatch(callbackCompleted);

    assertFalse(runtime.isRunning());
}


@Test
void shouldInvokeCallbackAfterInterruptFallback()
        throws Exception {

    runtime = createRuntime(
            false,
            Duration.ofMillis(50)
    );

    CountDownLatch entered =
            new CountDownLatch(1);

    CountDownLatch release =
            new CountDownLatch(1);

    CountDownLatch callbackCompleted =
            new CountDownLatch(1);

    AtomicBoolean interrupted =
            new AtomicBoolean(false);

    AtomicBoolean runningAtCallback =
            new AtomicBoolean(true);

    when(consumer.fetch())
            .thenAnswer(invocation -> {

                entered.countDown();

                try {

                    release.await();

                } catch (InterruptedException exception) {

                    interrupted.set(true);

                    throw exception;
                }

                return List.of();
            });

    try {

        runtime.start();

        awaitLatch(entered);

        runtime.stop(() -> {

            runningAtCallback.set(
                    runtime.isRunning()
            );

            callbackCompleted.countDown();
        });

        awaitLatch(callbackCompleted);

        assertTrue(interrupted.get());

        assertFalse(runningAtCallback.get());

        assertFalse(runtime.isRunning());

    } finally {

        release.countDown();
    }
}



    private TelemetryConsumerRuntime createRuntime(
            boolean autoStartup,
            Duration shutdownTimeout
    ) {

        RuntimeProperties properties =
                new RuntimeProperties(
                        autoStartup,
                        Duration.ofMillis(1),
                        shutdownTimeout
                );

        return new TelemetryConsumerRuntime(
                consumer,
                messageHandler,
                statistics,
                properties
        );
    }

    private void configureBlockingFetch(
            CountDownLatch entered,
            CountDownLatch release
    ) throws Exception {

        when(consumer.fetch())
                .thenAnswer(invocation -> {

                    entered.countDown();

                    release.await();

                    return List.of();
                });
    }

    private void awaitLatch(CountDownLatch latch)
            throws InterruptedException {

        assertTrue(
                latch.await(2, TimeUnit.SECONDS),
                "Worker did not reach expected state"
        );
    }
}
