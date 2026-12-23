package payvault;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import javax.sql.DataSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/** Starts a throwaway PostgreSQL. Run main() to try the API by hand (see README.md). */
@TestConfiguration
public class LocalPostgres {
    @Bean(destroyMethod = "close")
    EmbeddedPostgres postgres() throws IOException { return EmbeddedPostgres.start(); }

    @Bean
    DataSource dataSource(EmbeddedPostgres postgres) {
        var pool = new com.zaxxer.hikari.HikariDataSource();
        pool.setJdbcUrl(postgres.getJdbcUrl("postgres", "postgres"));
        return pool;
    }

    public static void main(String[] args) {
        var app = SpringApplication.from(PayVaultApplication::main).with(LocalPostgres.class).run(args);
        app.getApplicationContext().getBean(org.springframework.jdbc.core.simple.JdbcClient.class)
                .sql("insert into accounts values ('acc-ana', 'ana', 10000), ('acc-bo', 'bo', 5000)").update();
    }
}
