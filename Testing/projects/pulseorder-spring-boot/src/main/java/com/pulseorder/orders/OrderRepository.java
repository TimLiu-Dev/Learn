package com.pulseorder.orders;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<OrderEntity, UUID> {
    /** The key belongs to one customer: two customers may use the same key. */
    Optional<OrderEntity> findByCustomerIdAndIdempotencyKey(String customerId, String idempotencyKey);

    Optional<OrderEntity> findByIdAndCustomerId(UUID id, String customerId);

    List<OrderEntity> findTop100ByOrderByCreatedAtDesc();
}
