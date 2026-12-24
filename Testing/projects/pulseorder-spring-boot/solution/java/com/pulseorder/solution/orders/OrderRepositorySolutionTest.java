package com.pulseorder.solution.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pulseorder.orders.*;
import com.pulseorder.support.LocalPostgres;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(LocalPostgres.class)
class OrderRepositorySolutionTest {
    @Autowired OrderRepository orders;
    @Autowired ProductRepository products;

    private OrderEntity order(String customer, String key) {
        return orders.saveAndFlush(new OrderEntity(customer, key, List.of(), 100, Instant.now()));
    }

    @Test
    void aKeyBelongsToOneCustomer() {
        var anasOrder = order("ana", "same-key");

        assertThat(orders.findByCustomerIdAndIdempotencyKey("ana", "same-key")).contains(anasOrder);
        assertThat(orders.findByCustomerIdAndIdempotencyKey("bo", "same-key")).isEmpty();
    }

    @Test
    void theDatabaseRefusesASecondOrderWithTheSameKey() {
        order("ana", "same-key");

        assertThatThrownBy(() -> order("ana", "same-key")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theDatabaseRefusesNegativeStock() {
        assertThatThrownBy(() -> products.saveAndFlush(new ProductEntity("a", "A", 100, -1)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
