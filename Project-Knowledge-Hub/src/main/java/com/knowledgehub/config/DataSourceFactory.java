package com.knowledgehub.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;

/**
 * Creates and configures the HikariCP {@link DataSource} and runs Flyway migrations.
 */
public final class DataSourceFactory {

    private static final Logger LOG = LoggerFactory.getLogger(DataSourceFactory.class);

    private DataSourceFactory() {
    }

    /**
     * Initializes the connection pool and applies pending Flyway database migrations.
     *
     * @param config application configuration
     * @return configured HikariDataSource
     */
    public static HikariDataSource createAndMigrate(AppConfig config) {
        HikariConfig hikari = new HikariConfig();
        hikari.setJdbcUrl(config.getDbUrl());
        hikari.setUsername(config.getDbUser());
        hikari.setPassword(config.getDbPassword());
        hikari.setMaximumPoolSize(config.getDbPoolMaxSize());
        hikari.setMinimumIdle(config.getDbPoolMinIdle());
        hikari.setPoolName("KnowledgeHubPool");

        HikariDataSource dataSource = new HikariDataSource(hikari);
        LOG.info("Running Flyway migrations against {}", config.getDbUrl());
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load()
                .migrate();
        return dataSource;
    }
}
