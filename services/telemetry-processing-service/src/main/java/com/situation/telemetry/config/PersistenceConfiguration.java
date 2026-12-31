package com.situation.telemetry.config;

import com.situation.telemetry.persistence.JdbcMobileUnitStateRepository;
import com.situation.telemetry.persistence.MobileUnitStateRepository;
import com.situation.telemetry.processing.PersistentTelemetryEventProcessor;
import com.situation.telemetry.processing.TelemetryEventProcessor;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(
        prefix = "situation.persistence",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = false
)
public class PersistenceConfiguration {

    @Bean
    public PersistenceProperties persistenceProperties(
            Environment environment
    ) {

        return Binder.get(environment)
                .bind(
                        "situation.persistence",
                        PersistenceProperties.class
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Persistence configuration is missing"
                ));
    }

    @Bean(destroyMethod = "close")
    public HikariDataSource persistenceDataSource(
            PersistenceProperties properties
    ) {

        return new HikariDataSource(
                createHikariConfig(properties)
        );
    }

    @Bean
    public JdbcClient persistenceJdbcClient(
            DataSource dataSource
    ) {

        return JdbcClient.create(dataSource);
    }

    @Bean
    public JdbcTransactionManager persistenceTransactionManager(
            DataSource dataSource
    ) {

        return new JdbcTransactionManager(dataSource);
    }

    @Bean
    public TransactionTemplate persistenceTransactionTemplate(
            JdbcTransactionManager transactionManager,
            PersistenceProperties properties
    ) {

        TransactionTemplate template =
                new TransactionTemplate(transactionManager);

        template.setTimeout(
                Math.toIntExact(
                        properties.transactionTimeout().getSeconds()
                )
        );

        return template;
    }

    @Bean
    public MobileUnitStateRepository mobileUnitStateRepository(
            JdbcClient jdbcClient
    ) {

        return new JdbcMobileUnitStateRepository(jdbcClient);
    }

    @Bean
    public TelemetryEventProcessor persistentTelemetryEventProcessor(
            MobileUnitStateRepository repository,
            TransactionTemplate transactionTemplate
    ) {

        return new PersistentTelemetryEventProcessor(
                repository,
                transactionTemplate
        );
    }

    static HikariConfig createHikariConfig(
            PersistenceProperties properties
    ) {

        HikariConfig config = new HikariConfig();

        config.setPoolName("situation-telemetry-pool");

        config.setJdbcUrl(properties.url());
        config.setUsername(properties.username());
        config.setPassword(properties.password());

        config.setMaximumPoolSize(
                properties.maximumPoolSize()
        );

        config.setMinimumIdle(
                properties.minimumIdle()
        );

        config.setConnectionTimeout(
                properties.connectionTimeout().toMillis()
        );

        config.setValidationTimeout(
                properties.validationTimeout().toMillis()
        );

        config.setInitializationFailTimeout(1L);

        config.setAutoCommit(true);

        config.addDataSourceProperty(
                "connectTimeout",
                Long.toString(
                        properties.jdbcConnectTimeout().getSeconds()
                )
        );

        config.addDataSourceProperty(
                "socketTimeout",
                Long.toString(
                        properties.jdbcSocketTimeout().getSeconds()
                )
        );

        config.addDataSourceProperty(
                "cancelSignalTimeout",
                Long.toString(
                        properties.jdbcCancelSignalTimeout().getSeconds()
                )
        );

        return config;
    }
}
