package dev.acme.orders;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class OrdersController {

    record NewOrder(String item) {}
    record Order(long id, String item) {}

    private final JdbcClient db;
    private final String version;
    private final double failRate;

    OrdersController(JdbcClient db,
            @Value("${app.version}") String version,
            @Value("${app.fail-rate}") double failRate) {
        this.db = db;
        this.version = version;
        this.failRate = failRate;
    }

    @GetMapping("/api/version")
    Map<String, String> version() {
        return Map.of("version", version);
    }

    @GetMapping("/api/orders")
    List<Order> list() {
        failSometimes();
        return db.sql("select id, item from orders order by id desc limit 20").query(Order.class).list();
    }

    @PostMapping("/api/orders")
    @ResponseStatus(HttpStatus.CREATED)
    Order create(@RequestBody NewOrder body) {
        failSometimes();
        if (body.item() == null || body.item().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "item is required");
        }
        return db.sql("insert into orders (item) values (?) returning id, item")
                .param(body.item()).query(Order.class).single();
    }

    private void failSometimes() {
        if (ThreadLocalRandom.current().nextDouble() < failRate) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "injected failure");
        }
    }
}
