package com.situation.telemetry.config;

import com.situation.telemetry.persistence.JdbcMobileUnitStateRepository;
import com.situation.telemetry.persistence.MobileUnitStateRepository;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class PersistenceConfigurationTest {

    private final HikariDataSource mockDataSource =
            mock(HikariDataSource.class);

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withUserConfiguration(
                            PersistenceConfiguration.class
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

    @Test
    void shouldNotRegisterPersistenceWhenEnabledPropertyIsMissing() {

        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context)
                    .doesNotHaveBean(PersistenceConfiguration.class);
            assertThat(context)
                    .doesNotHaveBean(PersistenceProperties.class);
            assertThat(context)
                    .doesNotHaveBean(MobileUnitStateRepository.class);
        });
    }

    @Test
    void shouldNotRegisterPersistenceWhenDisabled() {

        contextRunner
                .withPropertyValues(
                        "situation.persistence.enabled=false"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context)
                            .doesNotHaveBean(PersistenceConfiguration.class);
                    assertThat(context)
                            .doesNotHaveBean(PersistenceProperties.class);
                    assertThat(context)
                            .doesNotHaveBean(DataSource.class);
                    assertThat(context)
                            .doesNotHaveBean(JdbcClient.class);
                    assertThat(context)
                            .doesNotHaveBean(JdbcTransactionManager.class);
                    assertThat(context)
                            .doesNotHaveBean(TransactionTemplate.class);
                    assertThat(context)
                            .doesNotHaveBean(MobileUnitStateRepository.class);
                });
    }

    @Test
    void shouldIgnoreInvalidPersistencePropertiesWhenDisabled() {

        contextRunner
                .withPropertyValues(
                        "situation.persistence.enabled=false",
                        "situation.persistence.url=invalid",
                        "situation.persistence.password=",
                        "situation.persistence.maximum-pool-size=-1",
                        "situation.persistence.connection-timeout=invalid"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context)
                            .doesNotHaveBean(PersistenceProperties.class);
                    assertThat(context)
                            .doesNotHaveBean(DataSource.class);
                    assertThat(context)
                            .doesNotHaveBean(JdbcClient.class);
                    assertThat(context)
                            .doesNotHaveBean(JdbcTransactionManager.class);
                    assertThat(context)
                            .doesNotHaveBean(TransactionTemplate.class);
                    assertThat(context)
                            .doesNotHaveBean(MobileUnitStateRepository.class);
                });
    }

    @Test
    void shouldBindPersistencePropertiesWhenEnabled() {

        enabledContext()
                .withPropertyValues(
                        "situation.persistence.password=test-only-password"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context)
                            .hasSingleBean(PersistenceConfiguration.class);
                    assertThat(context)
                            .hasSingleBean(PersistenceProperties.class);

                    PersistenceProperties properties =
                            context.getBean(PersistenceProperties.class);

                    assertThat(properties.url())
                            .isEqualTo(
                                    "jdbc:postgresql://127.0.0.1:5432/situation"
                            );

                    assertThat(properties.username())
                            .isEqualTo("test-user");

                    assertThat(properties.password())
                            .isEqualTo("test-only-password");

                    assertThat(properties.maximumPoolSize())
                            .isEqualTo(4);

                    assertThat(properties.minimumIdle())
                            .isEqualTo(1);

                    assertThat(properties.connectionTimeout())
                            .isEqualTo(Duration.ofSeconds(5));

                    assertThat(properties.validationTimeout())
                            .isEqualTo(Duration.ofSeconds(2));

                    assertThat(properties.transactionTimeout())
                            .isEqualTo(Duration.ofSeconds(10));

                    assertThat(properties.jdbcConnectTimeout())
                            .isEqualTo(Duration.ofSeconds(3));

                    assertThat(properties.jdbcSocketTimeout())
                            .isEqualTo(Duration.ofSeconds(12));

                    assertThat(properties.jdbcCancelSignalTimeout())
                            .isEqualTo(Duration.ofSeconds(2));
                });
    }

    @Test
    void shouldFailWhenPasswordIsMissing() {

        enabledContext()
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
    }

    @Test
    void shouldFailWhenPasswordIsBlank() {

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
    }

    @Test
    void shouldFailWhenMaximumPoolSizeIsInvalid() {

        enabledContext()
                .withPropertyValues(
                        "situation.persistence.password=test-only-password",
                        "situation.persistence.maximum-pool-size=0"
                )
                .run(context -> {
                    assertThat(context).hasFailed();

                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(
                                    IllegalArgumentException.class
                            )
                            .hasRootCauseMessage(
                                    "Maximum pool size must be at least 1"
                            );
                });
    }

    @Test
    void shouldFailWhenValidationTimeoutIsInvalid() {

        enabledContext()
                .withPropertyValues(
                        "situation.persistence.password=test-only-password",
                        "situation.persistence.validation-timeout=5s"
                )
                .run(context -> {
                    assertThat(context).hasFailed();

                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(
                                    IllegalArgumentException.class
                            )
                            .hasRootCauseMessage(
                                    "Validation timeout must be less than connection timeout"
                            );
                });
    }

    @Test
    void shouldCreateExpectedHikariConfiguration() {

        PersistenceProperties properties = validProperties();

        HikariConfig config =
                PersistenceConfiguration.createHikariConfig(properties);

        assertThat(config.getPoolName())
                .isEqualTo("situation-telemetry-pool");

        assertThat(config.getJdbcUrl())
                .isEqualTo(properties.url());

        assertThat(config.getUsername())
                .isEqualTo(properties.username());

        assertThat(config.getPassword())
                .isEqualTo(properties.password());

        assertThat(config.getMaximumPoolSize()).isEqualTo(4);
        assertThat(config.getMinimumIdle()).isEqualTo(1);

        assertThat(config.getConnectionTimeout())
                .isEqualTo(5000L);

        assertThat(config.getValidationTimeout())
                .isEqualTo(2000L);

        assertThat(config.getInitializationFailTimeout())
                .isEqualTo(1L);

        assertThat(config.isAutoCommit()).isTrue();

        assertThat(config.getDataSourceProperties())
                .containsEntry("connectTimeout", "3")
                .containsEntry("socketTimeout", "12")
                .containsEntry("cancelSignalTimeout", "2");
    }

    @Test
    void shouldApplyNonDefaultHikariConfiguration() {

        PersistenceProperties properties =
                new PersistenceProperties(
                        "jdbc:postgresql://127.0.0.1:15432/test",
                        "test-user",
                        "test-only-password",
                        8, 2,
                        Duration.ofSeconds(8),
                        Duration.ofSeconds(3),
                        Duration.ofSeconds(20),
                        Duration.ofSeconds(4),
                        Duration.ofSeconds(22),
                        Duration.ofSeconds(5)
                );

        HikariConfig config =
                PersistenceConfiguration.createHikariConfig(properties);

        assertThat(config.getJdbcUrl())
                .isEqualTo(properties.url());

        assertThat(config.getMaximumPoolSize()).isEqualTo(8);
        assertThat(config.getMinimumIdle()).isEqualTo(2);

        assertThat(config.getConnectionTimeout())
                .isEqualTo(8000L);

        assertThat(config.getValidationTimeout())
                .isEqualTo(3000L);

        assertThat(config.getDataSourceProperties())
                .containsEntry("connectTimeout", "4")
                .containsEntry("socketTimeout", "22")
                .containsEntry("cancelSignalTimeout", "5");
    }

    @Test
    void shouldRegisterJdbcInfrastructureWhenEnabled() {

        enabledContext()
                .withPropertyValues(
                        "situation.persistence.password=test-only-password"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();

                    assertThat(context)
                            .hasSingleBean(DataSource.class);
                    assertThat(context)
                            .hasSingleBean(JdbcClient.class);
                    assertThat(context)
                            .hasSingleBean(JdbcTransactionManager.class);
                    assertThat(context)
                            .hasSingleBean(TransactionTemplate.class);
                    assertThat(context)
                            .hasSingleBean(MobileUnitStateRepository.class);

                    assertThat(context.getBean(
                            MobileUnitStateRepository.class))
                            .isExactlyInstanceOf(
                                    JdbcMobileUnitStateRepository.class
                            );

                    assertThat(context.getBean(DataSource.class))
                            .isSameAs(mockDataSource);

                    JdbcTransactionManager manager =
                            context.getBean(JdbcTransactionManager.class);

                    TransactionTemplate template =
                            context.getBean(TransactionTemplate.class);

                    assertThat(manager.getDataSource())
                            .isSameAs(mockDataSource);

                    assertThat(template.getTransactionManager())
                            .isSameAs(manager);

                    assertThat(template.getTimeout()).isEqualTo(10);
                });

        verifyNoInteractions(mockDataSource);
    }

    @Test
    void shouldApplyConfiguredTransactionTimeout() {

        enabledContext()
                .withPropertyValues(
                        "situation.persistence.password=test-only-password",
                        "situation.persistence.transaction-timeout=25s"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();

                    TransactionTemplate template =
                            context.getBean(TransactionTemplate.class);

                    assertThat(template.getTimeout()).isEqualTo(25);
                });
    }

    private PersistenceProperties validProperties() {

        return new PersistenceProperties(
                "jdbc:postgresql://127.0.0.1:5432/situation",
                "test-user",
                "test-only-password",
                4, 1,
                Duration.ofSeconds(5),
                Duration.ofSeconds(2),
                Duration.ofSeconds(10),
                Duration.ofSeconds(3),
                Duration.ofSeconds(12),
                Duration.ofSeconds(2)
        );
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

    @Test
    void shouldRejectMissingPersistenceConfiguration() {

        var configuration = new PersistenceConfiguration();

        var environment =
                new org.springframework.mock.env.MockEnvironment();

        var exception =
                org.junit.jupiter.api.Assertions.assertThrows(
                        IllegalStateException.class,
                        () -> configuration.persistenceProperties(
                                environment)
                );

        org.junit.jupiter.api.Assertions.assertEquals(
                "Persistence configuration is missing",
                exception.getMessage()
        );
    }
}
