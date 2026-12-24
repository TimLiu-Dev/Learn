package com.pulseorder.orders;

import com.pulseorder.domain.OrderStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "orders")
public class OrderEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    private String customerId;
    private String idempotencyKey;
    @Enumerated(EnumType.STRING) private OrderStatus status;
    private long totalCents;
    private String paymentId;
    private Instant createdAt;

    /** Loads the lines of up to 100 orders with one query instead of one query per order. */
    @BatchSize(size = 100)
    @ElementCollection
    @CollectionTable(name = "order_lines", joinColumns = @JoinColumn(name = "order_id"))
    private List<OrderLine> lines = new ArrayList<>();

    protected OrderEntity() {} // for JPA

    public OrderEntity(String customerId, String idempotencyKey, List<OrderLine> lines, long totalCents, Instant createdAt) {
        this.customerId = customerId;
        this.idempotencyKey = idempotencyKey;
        this.lines.addAll(lines);
        this.totalCents = totalCents;
        this.createdAt = createdAt;
        this.status = OrderStatus.PAID; // the row is only committed when the payment worked
    }

    public void paidWith(String paymentId) {
        this.paymentId = paymentId;
    }

    public void cancel() {
        if (status == OrderStatus.CANCELLED) throw new OrderErrors.AlreadyCancelled(id);
        status = OrderStatus.CANCELLED;
    }

    public UUID getId() { return id; }
    public String getCustomerId() { return customerId; }
    public OrderStatus getStatus() { return status; }
    public long getTotalCents() { return totalCents; }
    public String getPaymentId() { return paymentId; }
    public Instant getCreatedAt() { return createdAt; }
    public List<OrderLine> getLines() { return List.copyOf(lines); }
}
