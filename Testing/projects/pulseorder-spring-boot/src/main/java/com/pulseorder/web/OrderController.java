package com.pulseorder.web;

import com.pulseorder.orders.OrderEntity;
import com.pulseorder.orders.OrderErrors;
import com.pulseorder.orders.OrderService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    record OrderResponse(UUID id, String status, long totalCents) {
        static OrderResponse of(OrderEntity o) {
            return new OrderResponse(o.getId(), o.getStatus().name(), o.getTotalCents());
        }
    }

    private final OrderService orders;

    OrderController(OrderService orders) {
        this.orders = orders;
    }

    /** A repeated Idempotency-Key gets the same answer as the first time, also 201. */
    @PostMapping
    ResponseEntity<OrderResponse> create(@AuthenticationPrincipal Jwt user,
                                         @RequestHeader("Idempotency-Key") String key,
                                         @Valid @RequestBody CreateOrderRequest request) {
        if (key.isBlank()) throw new OrderErrors.InvalidField("Idempotency-Key", "must not be blank");
        OrderEntity order = orders.place(user.getSubject(), key, request.quantities(), request.promoCode());
        return ResponseEntity.created(URI.create("/api/orders/" + order.getId())).body(OrderResponse.of(order));
    }

    @GetMapping("/{id}")
    OrderResponse get(@AuthenticationPrincipal Jwt user, @PathVariable UUID id) {
        return OrderResponse.of(orders.find(user.getSubject(), id));
    }
}
