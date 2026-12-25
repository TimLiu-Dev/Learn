package com.pulseorder.orders;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * GIVEN: the same kind of test with Testcontainers, the usual choice at work (lesson 0028).
 * Run it with ./gradlew dockerTest. Without Docker it fails, on purpose: a test that skips itself keeps CI green and checks nothing.
 */
@Tag("docker")
@Testcontainers
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PostgresContainerTest {

    @Container
    @ServiceConnection // Spring takes the address and password from the container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired ProductRepository products;

    @Test
    void theMigrationWorksOnAContainerToo() {
        products.saveAndFlush(new ProductEntity("mouse", "Mouse", 2_499, 5));

        assertThat(products.findAllByOrderByName()).hasSize(1);
    }
}
