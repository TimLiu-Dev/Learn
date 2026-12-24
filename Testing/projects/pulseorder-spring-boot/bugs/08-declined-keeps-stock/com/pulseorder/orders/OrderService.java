package com.pulseorder.orders;

import com.pulseorder.domain.OrderPricing;
import com.pulseorder.domain.PricedLine;
import com.pulseorder.domain.PromoCode;
import com.pulseorder.payment.PaymentClient;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Supplier;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class OrderService {
    static final int MAX_ATTEMPTS = 10;

    private final ProductRepository products;
    private final OrderRepository orders;
    private final PaymentClient payments;
    private final TransactionTemplate transaction;
    private final Clock clock;

    OrderService(ProductRepository products, OrderRepository orders, PaymentClient payments,
                 TransactionTemplate transaction, Clock clock) {
        this.products = products;
        this.orders = orders;
        this.payments = payments;
        this.transaction = transaction;
        this.clock = clock;
    }

    /**
     * Places an order, or returns the one that was already placed with this key.
     *
     * @param quantities how many of each sku. Sorted, so two orders always lock rows in the same order (no deadlock).
     */
    public OrderEntity place(String customerId, String idempotencyKey, SortedMap<String, Integer> quantities, String promoCode) {
        PromoCode promo = PromoCode.parse(promoCode)
                .orElseThrow(() -> new OrderErrors.InvalidField("promoCode", "unknown promo code"));
        return inTransaction(() -> placeOnce(customerId, idempotencyKey, quantities, promo));
    }

    /**
     * Runs the work in a transaction, and again in a new one when it lost a race: someone else changed the same stock,
     * or the same key was used twice at the same moment. The new transaction sees what the winner wrote.
     */
    private <T> T inTransaction(Supplier<T> work) {
        for (int attempt = 1; ; attempt++) {
            try {
                return transaction.execute(tx -> work.get());
            } catch (OptimisticLockingFailureException | DataIntegrityViolationException lostRace) {
                if (attempt == MAX_ATTEMPTS) throw lostRace;
                // A short random pause, so that the losers do not all collide again.
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(ThreadLocalRandom.current().nextInt(1, 10 * attempt + 1)));
            }
        }
    }

    private OrderEntity placeOnce(String customerId, String idempotencyKey, SortedMap<String, Integer> quantities, PromoCode promo) {
        var existing = orders.findByCustomerIdAndIdempotencyKey(customerId, idempotencyKey);
        if (existing.isPresent()) return existing.get();

        var reservation = new TransactionTemplate(transaction.getTransactionManager());
        reservation.setPropagationBehavior(TransactionTemplate.PROPAGATION_REQUIRES_NEW);
        List<OrderLine> lines = reservation.execute(tx -> reserve(quantities));
        long total = OrderPricing.totalCents(
                lines.stream().map(l -> new PricedLine(l.sku(), l.quantity(), l.unitPriceCents())).toList(), promo);

        // Flush first: a lost race must show up before money moves.
        // If the payment then fails, the exception rolls back the order and the stock.
        OrderEntity order = orders.saveAndFlush(new OrderEntity(customerId, idempotencyKey, lines, total, clock.instant()));
        order.paidWith(payments.charge(customerId + ":" + idempotencyKey, total));
        return order;
    }

    private List<OrderLine> reserve(SortedMap<String, Integer> quantities) {
        List<OrderLine> lines = new ArrayList<>();
        for (Map.Entry<String, Integer> wanted : quantities.entrySet()) {
            ProductEntity product = products.findById(wanted.getKey())
                    .orElseThrow(() -> new OrderErrors.InvalidField("items", "unknown sku " + wanted.getKey()));
            product.take(wanted.getValue());
            lines.add(new OrderLine(product.getSku(), wanted.getValue(), product.getPriceCents()));
        }
        return lines;
    }

    @Transactional(readOnly = true)
    public OrderEntity find(String customerId, UUID id) {
        return orders.findByIdAndCustomerId(id, customerId).orElseThrow(() -> new OrderErrors.NotFound(id));
    }

    public record Summary(UUID id, String customerId, String status, int itemCount, long totalCents, Instant createdAt) {
        static Summary of(OrderEntity o) {
            int items = o.getLines().stream().mapToInt(OrderLine::quantity).sum();
            return new Summary(o.getId(), o.getCustomerId(), o.getStatus().name(), items, o.getTotalCents(), o.getCreatedAt());
        }
    }

    /** The newest 100 orders of all customers. */
    @Transactional(readOnly = true)
    public List<Summary> latest() {
        return orders.findTop100ByOrderByCreatedAtDesc().stream().map(Summary::of).toList();
    }

    /** Cancels the order and returns its stock. Refunding the payment is out of scope for this practice app. */
    public Summary cancel(UUID id) {
        return inTransaction(() -> cancelOnce(id));
    }

    private Summary cancelOnce(UUID id) {
        OrderEntity order = orders.findById(id).orElseThrow(() -> new OrderErrors.NotFound(id));
        order.cancel();
        for (OrderLine line : order.getLines()) {
            products.findById(line.sku()).orElseThrow().putBack(line.quantity());
        }
        return Summary.of(order);
    }
}
