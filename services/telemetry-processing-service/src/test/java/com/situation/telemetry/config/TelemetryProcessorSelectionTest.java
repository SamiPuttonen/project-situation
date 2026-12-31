package com.situation.telemetry.config;

import com.situation.telemetry.messaging.TelemetryEventDeserializer;
import com.situation.telemetry.messaging.TelemetryMessageHandler;
import com.situation.telemetry.persistence.MobileUnitStateRepository;
import com.situation.telemetry.processing.LoggingTelemetryEventProcessor;
import com.situation.telemetry.processing.PersistentTelemetryEventProcessor;
import com.situation.telemetry.processing.TelemetryEventProcessor;
import com.situation.telemetry.validation.TelemetryEventValidator;

import com.zaxxer.hikari.HikariDataSource;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Verifies conditional telemetry processor registration
 * and message handler dependency resolution.
 *
 * No external database or messaging infrastructure
 * is required by these tests.
 */
class TelemetryProcessorSelectionTest {

    private final HikariDataSource mockDataSource =
            mock(HikariDataSource.class);

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withUserConfiguration(
                            PersistenceConfiguration.class,
                            LoggingTelemetryEventProcessor.class,
                            TelemetryEventDeserializer.class,
                            TelemetryEventValidator.class,
                            TelemetryMessageHandler.class
                    )
                    .withAllowBeanDefinitionOverriding(true)
                    .withInitializer(context ->
                            context.addBeanFactoryPostProcessor(
                                    beanFactory -> {

                                        if (beanFactory.containsBeanDefinition(
                                                "persistenceDataSource")) {

                                            beanFactory.registerSingleton(
                                                    "persistenceDataSource",
                                                    mockDataSource
                                            );
                                        }
                                    }
                            )
                    );

    // PS-001
    @Test
    void shouldSelectLoggingProcessorByDefault() {

        contextRunner.run(context -> {

            assertThat(context).hasNotFailed();

            assertThat(context)
                    .hasSingleBean(TelemetryEventProcessor.class);

            assertThat(context.getBean(
                    TelemetryEventProcessor.class))
                    .isExactlyInstanceOf(
                            LoggingTelemetryEventProcessor.class
                    );

            assertThat(context)
                    .doesNotHaveBean(DataSource.class);

            assertThat(context)
                    .doesNotHaveBean(
                            MobileUnitStateRepository.class
                    );

            assertThat(context)
                    .hasSingleBean(TelemetryMessageHandler.class);
        });

        verifyNoInteractions(mockDataSource);
    }

    // PS-002
    @Test
    void shouldSelectLoggingProcessorWhenDisabled() {

        contextRunner
                .withPropertyValues(
                        "situation.persistence.enabled=false"
                )
                .run(context -> {

                    assertThat(context).hasNotFailed();

                    assertThat(context)
                            .hasSingleBean(
                                    TelemetryEventProcessor.class
                            );

                    assertThat(context.getBean(
                            TelemetryEventProcessor.class))
                            .isExactlyInstanceOf(
                                    LoggingTelemetryEventProcessor.class
                            );

                    assertThat(context)
                            .doesNotHaveBean(DataSource.class);

                    assertThat(context)
                            .doesNotHaveBean(
                                    MobileUnitStateRepository.class
                            );

                    assertThat(context)
                            .hasSingleBean(
                                    TelemetryMessageHandler.class
                            );
                });

        verifyNoInteractions(mockDataSource);
    }

    // PS-003
    @Test
    void shouldSelectPersistentProcessorWhenEnabled() {

        enabledContext()
                .withPropertyValues(
                        "situation.persistence.password=test-only-password"
                )
                .run(context -> {

                    assertThat(context).hasNotFailed();

                    assertThat(context)
                            .hasSingleBean(
                                    TelemetryEventProcessor.class
                            );

                    assertThat(context.getBean(
                            TelemetryEventProcessor.class))
                            .isExactlyInstanceOf(
                                    PersistentTelemetryEventProcessor.class
                            );

                    assertThat(context)
                            .doesNotHaveBean(
                                    LoggingTelemetryEventProcessor.class
                            );

                    assertThat(context)
                            .hasSingleBean(
                                    MobileUnitStateRepository.class
                            );

                    assertThat(context.getBean(DataSource.class))
                            .isSameAs(mockDataSource);

                    assertThat(context)
                            .hasSingleBean(
                                    TelemetryMessageHandler.class
                            );
                });

        verifyNoInteractions(mockDataSource);
    }

    // PS-004
    @Test
    void shouldRegisterExactlyOneProcessorInEachMode() {

        contextRunner
                .withPropertyValues(
                        "situation.persistence.enabled=false"
                )
                .run(context -> {

                    assertThat(context).hasNotFailed();

                    assertThat(context.getBeansOfType(
                            TelemetryEventProcessor.class))
                            .containsOnlyKeys(
                                    "loggingTelemetryEventProcessor"
                            );

                    assertThat(context)
                            .hasSingleBean(
                                    TelemetryMessageHandler.class
                            );
                });

        enabledContext()
                .withPropertyValues(
                        "situation.persistence.password=test-only-password"
                )
                .run(context -> {

                    assertThat(context).hasNotFailed();

                    assertThat(context.getBeansOfType(
                            TelemetryEventProcessor.class))
                            .containsOnlyKeys(
                                    "persistentTelemetryEventProcessor"
                            );

                    assertThat(context)
                            .hasSingleBean(
                                    TelemetryMessageHandler.class
                            );
                });

        verifyNoInteractions(mockDataSource);
    }

    // PS-005
    @Test
    void shouldRejectInvalidPersistenceConfigurationWithoutFallback() {

        enabledContext()
                .withPropertyValues(
                        "situation.persistence.password="
                )
                .run(context -> {

                    assertThat(context).hasFailed();

                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(
                                    IllegalArgumentException.class
                            )
                            .hasRootCauseMessage(
                                    "Database password must not be blank"
                            );
                });

        verifyNoInteractions(mockDataSource);
    }

    // PS-006
    @Test
    void shouldRejectUnsupportedPersistenceActivationValue() {

        contextRunner
                .withPropertyValues(
                        "situation.persistence.enabled=treu"
                )
                .run(context -> {

                    assertThat(context).hasFailed();

                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(
                                    NoSuchBeanDefinitionException.class
                            );

                    assertThat(context.getStartupFailure())
                            .hasStackTraceContaining(
                                    TelemetryEventProcessor.class.getName()
                            );
                });

        verifyNoInteractions(mockDataSource);
    }

    private ApplicationContextRunner enabledContext() {

        return contextRunner.withPropertyValues(
                "situation.persistence.enabled=true",
                "situation.persistence.url=jdbc:postgresql://127.0.0.1:5432/situation",
                "situation.persistence.username=test-user",
                "situation.persistence.maximum-pool-size=4",
                "situation.persistence.minimum-idle=1",
                "situation.persistence.connection-timeout=5s",
                "situation.persistence.validation-timeout=2s",
                "situation.persistence.transaction-timeout=10s",
                "situation.persistence.jdbc-connect-timeout=3s",
                "situation.persistence.jdbc-socket-timeout=12s",
                "situation.persistence.jdbc-cancel-signal-timeout=2s"
        );
    }
}
