package com.pulseorder.web;

import com.pulseorder.orders.OrderService;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

/** Only for the ADMIN role: see SecurityConfig. */
@RestController
@RequestMapping("/api/admin/orders")
public class AdminController {
    private final OrderService orders;

    AdminController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping
    List<OrderService.Summary> latest() {
        return orders.latest();
    }

    @PostMapping("/{id}/cancel")
    OrderService.Summary cancel(@PathVariable UUID id) {
        return orders.cancel(id);
    }
}
