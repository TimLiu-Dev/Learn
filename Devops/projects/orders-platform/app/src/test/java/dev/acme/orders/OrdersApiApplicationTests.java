package dev.acme.orders;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class OrdersApiApplicationTests {

    @Autowired
    OrdersController orders;

    @Test
    void savesAnOrderInRealPostgres() {
        var saved = orders.create(new OrdersController.NewOrder("coffee"));
        assertThat(orders.list()).contains(saved);
    }
}
