package com.pulseorder.orders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import com.pulseorder.payment.PaymentClient;
import com.pulseorder.support.LocalPostgres;
import com.pulseorder.support.Race;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * OUTLINE, layer 5: the whole application with many buyers at once (lesson 0030).
 * There is no @Transactional here on purpose: other threads could not see rows that are not committed.
 * That is why the tables are emptied by hand.
 */
@SpringBootTest
@Import(LocalPostgres.class)
class OrderRaceTest {

    @Autowired OrderService orders;
    @Autowired ProductRepository products;
    @Autowired JdbcClient db;
    @MockitoBean PaymentClient payments;

    @BeforeEach
    void setUp() {
        db.sql("truncate products, orders, order_lines").update();
        when(payments.charge(any(), anyLong())).thenReturn("pay_1");
    }

    @Test
    @Disabled("TODO: finish this test, then remove this line")
    void neverSellsMoreThanTheStock() throws Exception {
        products.save(new ProductEntity("mouse", "Mouse", 2_499, 3));

        var failures = Race.run(10, i ->
                orders.place("customer-" + i, "key-1", new TreeMap<>(Map.of("mouse", 1)), null));

        int sold = 10 - failures.size();
        // TODO 1: how many mice may be sold at most?
        // TODO 2: which number must be left in the products table, given `sold`?
        // TODO 3: which exceptions are acceptable for the buyers who got nothing?
    }

    // TODO: the same customer sends the same key 10 times at once. How many orders are there? How much stock is gone?
}
