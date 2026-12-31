package com.situation.telemetry.monitoring;

import com.situation.telemetry.persistence.PersistenceSchemaCheck;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

@Component("persistenceHealthIndicator")
public final class PersistenceHealthIndicator
        implements HealthIndicator {

    private final Optional<JdbcClient> jdbcClient;

    public PersistenceHealthIndicator(
            Optional<JdbcClient> jdbcClient
    ) {

        this.jdbcClient = Objects.requireNonNull(
                jdbcClient,
                "Optional JDBC client must not be null"
        );
    }

    @Override
    public Health health() {

        if (jdbcClient.isEmpty()) {

            return Health.up()
                    .withDetail("enabled", false)
                    .withDetail("state", "DISABLED")
                    .build();
        }

        try {

            PersistenceSchemaCheck.verify(
                    jdbcClient.orElseThrow()
            );

            return Health.up()
                    .withDetail("enabled", true)
                    .withDetail("state", "AVAILABLE")
                    .build();

        } catch (Exception exception) {

            return Health.down()
                    .withDetail("enabled", true)
                    .withDetail("state", "UNAVAILABLE")
                    .withDetail(
                            "error",
                            exception.getClass().getSimpleName()
                    )
                    .build();
        }
    }
}
