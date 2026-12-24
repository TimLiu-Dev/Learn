package com.pulseorder.orders;

import static org.assertj.core.api.Assertions.assertThat;

import com.pulseorder.support.LocalPostgres;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

/**
 * WORKED EXAMPLE, layer 3: persistence (lesson 0028). A real PostgreSQL with the real Flyway migration.
 * Every test runs in a transaction that is rolled back at the end, so tests do not see each other's rows.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE) // keep our PostgreSQL
@Import(LocalPostgres.class)
class OrderRepositoryTest {

    @Autowired TestEntityManager db;
    @Autowired OrderRepository orders;

    @Test
    void storesAnOrderWithItsLines() {
        db.persist(new ProductEntity("mouse", "Mouse", 2_499, 5));
        var order = new OrderEntity("ana", "key-1", List.of(new OrderLine("mouse", 2, 2_499)), 4_998, Instant.now());
        orders.save(order);
        db.flush(); // send the SQL now
        db.clear(); // forget the objects, so the next line really reads from the database

        var found = orders.findById(order.getId()).orElseThrow();

        assertThat(found.getTotalCents()).isEqualTo(4_998);
        assertThat(found.getLines()).containsExactly(new OrderLine("mouse", 2, 2_499));
    }

    // TODO: whose order is found by which query, and the rules the database itself enforces (unique, check)
}
