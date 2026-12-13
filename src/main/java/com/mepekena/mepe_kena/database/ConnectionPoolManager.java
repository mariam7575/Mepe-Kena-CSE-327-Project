package com.mepekena.mepe_kena.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Singleton pattern: exactly one database connection pool per running app.
 *
 * Spring creates this bean once (singleton scope) and hands the same pool to
 * JPA, Flyway and every repository, so connections are shared instead of
 * opened per request.
 *
 * Connection settings come from spring.datasource.* (application.properties),
 * which the SPRING_DATASOURCE_URL / _USERNAME / _PASSWORD environment
 * variables override, e.g. to point both laptops at the shared PostgreSQL.
 */
@Configuration
public class ConnectionPoolManager {

    public static final String POOL_NAME = "MepeKenaPool";

    @Bean(destroyMethod = "close")
    public HikariDataSource dataSource(Environment env) {
        HikariConfig config = new HikariConfig();
        config.setPoolName(POOL_NAME);
        config.setJdbcUrl(env.getRequiredProperty("spring.datasource.url"));
        config.setUsername(env.getProperty("spring.datasource.username", ""));
        config.setPassword(env.getProperty("spring.datasource.password", ""));
        config.setMaximumPoolSize(env.getProperty("mepekena.db.pool.max-size", Integer.class, 10));
        config.setMinimumIdle(env.getProperty("mepekena.db.pool.min-idle", Integer.class, 2));
        return new HikariDataSource(config);
    }
}
