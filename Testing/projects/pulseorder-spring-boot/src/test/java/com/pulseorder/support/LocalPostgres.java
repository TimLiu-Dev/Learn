package com.pulseorder.support;

import com.zaxxer.hikari.HikariDataSource;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * A real, empty PostgreSQL for tests, started as a normal process. No Docker needed.
 * Use it with {@code @Import(LocalPostgres.class)}. Spring keeps it running for all test classes with the same setup.
 */
@TestConfiguration(proxyBeanMethods = false)
public class LocalPostgres {
    @Bean(destroyMethod = "close")
    EmbeddedPostgres postgres() throws IOException {
        return EmbeddedPostgres.start();
    }

    @Bean
    HikariDataSource dataSource(EmbeddedPostgres postgres) {
        var pool = new HikariDataSource();
        pool.setJdbcUrl(postgres.getJdbcUrl("postgres", "postgres"));
        return pool;
    }
}
