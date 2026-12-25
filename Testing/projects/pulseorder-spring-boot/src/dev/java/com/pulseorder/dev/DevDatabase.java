package com.pulseorder.dev;

import com.pulseorder.orders.ProductEntity;
import com.pulseorder.orders.ProductRepository;
import com.zaxxer.hikari.HikariDataSource;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.util.List;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** A throwaway PostgreSQL with demo products. Stopping the server deletes all data. */
@Configuration
@Profile("dev")
class DevDatabase {
    @Bean(destroyMethod = "close")
    EmbeddedPostgres postgres(@Value("${pulseorder.dev.db-port}") int port) throws IOException {
        return EmbeddedPostgres.builder().setPort(port).start();
    }

    @Bean
    HikariDataSource dataSource(EmbeddedPostgres postgres) {
        var pool = new HikariDataSource();
        pool.setJdbcUrl(postgres.getJdbcUrl("postgres", "postgres"));
        return pool;
    }

    /** Runs before the web server opens its port, so the first request already sees the products. */
    @Bean
    SmartInitializingSingleton demoProducts(ProductRepository products) {
        // The same products as the demo mode of the PulseCart Android app. The mug is always sold out.
        return () -> products.saveAll(List.of(
                new ProductEntity("TEA-1", "Green tea", 450, 1_000_000),
                new ProductEntity("COFFEE-1", "Coffee beans", 1_299, 1_000_000),
                new ProductEntity("HONEY-1", "Wild honey", 899, 1_000_000),
                new ProductEntity("MUG-1", "Travel mug", 1_850, 0)));
    }
}
