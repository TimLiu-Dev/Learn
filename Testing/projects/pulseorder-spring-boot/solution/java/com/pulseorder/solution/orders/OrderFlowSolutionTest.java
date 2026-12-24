package com.pulseorder.solution.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.pulseorder.domain.OrderStatus;
import com.pulseorder.orders.*;
import com.pulseorder.payment.PaymentClient;
import com.pulseorder.support.LocalPostgres;
import com.pulseorder.support.Race;
import jakarta.persistence.EntityManagerFactory;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@Import(LocalPostgres.class)
class OrderFlowSolutionTest {
    @Autowired OrderService orders;
    @Autowired ProductRepository products;
    @Autowired JdbcClient db;
    @Autowired TransactionTemplate transaction;
    @Autowired EntityManagerFactory hibernate;
    @MockitoBean PaymentClient payments;

    @BeforeEach
    void setUp() {
        db.sql("truncate products, orders, order_lines").update();
        when(payments.charge(any(), anyLong())).thenReturn("pay_1");
    }

    private void stock(String sku, int pieces) { products.save(new ProductEntity(sku, sku, 1_000, pieces)); }
    private int stockOf(String sku) { return products.findById(sku).orElseThrow().getStock(); }
    private long orderCount() { return db.sql("select count(*) from orders").query(Long.class).single(); }
    private OrderEntity buy(String customer, String key, String sku, int quantity) {
        return orders.place(customer, key, new TreeMap<>(Map.of(sku, quantity)), null);
    }

    // ---- idempotency

    @Test
    void aRepeatedKeyReturnsTheSameOrderAndTakesStockAndMoneyOnce() {
        stock("mouse", 5);

        var first = buy("ana", "k", "mouse", 2);
        var second = buy("ana", "k", "mouse", 2);

        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(stockOf("mouse")).isEqualTo(3);
        verify(payments, times(1)).charge(any(), eq(2_000L));
    }

    @Test
    void tenIdenticalRequestsAtOnceMakeOneOrder() throws Exception {
        stock("mouse", 50);
        Set<UUID> ids = ConcurrentHashMap.newKeySet();

        var failures = Race.run(10, i -> ids.add(buy("ana", "k", "mouse", 1).getId()));

        assertThat(failures).isEmpty();
        assertThat(ids).hasSize(1);
        assertThat(stockOf("mouse")).isEqualTo(49);
        verify(payments, times(1)).charge(any(), anyLong());
    }

    // ---- access

    @Test
    void nobodyCanReadTheOrderOfSomeoneElse() {
        stock("mouse", 5);
        var id = buy("ana", "k", "mouse", 1).getId();

        assertThat(orders.find("ana", id).getId()).isEqualTo(id);
        assertThatThrownBy(() -> orders.find("bo", id)).isInstanceOf(OrderErrors.NotFound.class);
    }

    // ---- a failure leaves nothing behind

    @Test
    void aDeclinedPaymentLeavesNoOrderAndNoMissingStock() {
        stock("mouse", 5);
        when(payments.charge(any(), anyLong())).thenThrow(new PaymentClient.Declined());

        assertThatThrownBy(() -> buy("ana", "k", "mouse", 2)).isInstanceOf(PaymentClient.Declined.class);

        assertThat(stockOf("mouse")).isEqualTo(5);
        assertThat(orderCount()).isZero();
    }

    @Test
    void ifOneProductIsSoldOutTheOthersAreNotTaken() {
        stock("cable", 5);
        stock("mouse", 1);

        assertThatThrownBy(() -> orders.place("ana", "k", new TreeMap<>(Map.of("cable", 1, "mouse", 2)), null))
                .isInstanceOf(OrderErrors.OutOfStock.class);

        assertThat(stockOf("cable")).isEqualTo(5);
        verify(payments, never()).charge(any(), anyLong());
    }

    // ---- stock and races

    @Test
    void theLastPieceCanBeSold() {
        stock("mouse", 1);
        buy("ana", "k", "mouse", 1);
        assertThat(stockOf("mouse")).isZero();
    }

    @Test
    void neverSellsMoreThanTheStock() throws Exception {
        stock("mouse", 3);

        var failures = Race.run(10, i -> buy("customer-" + i, "k", "mouse", 1));

        int sold = 10 - failures.size();
        assertThat(sold).isBetween(1, 3);
        assertThat(stockOf("mouse")).isEqualTo(3 - sold);
        assertThat(orderCount()).isEqualTo(sold);
        assertThat(failures).allMatch(e -> e instanceof OrderErrors.OutOfStock || e instanceof OptimisticLockingFailureException);
    }

    /** The same rule as the race above, but the unlucky order of events is written down, so it happens every time. */
    @Test
    void anOutdatedStockValueCannotOverwriteANewerOne() {
        stock("mouse", 10);

        assertThatThrownBy(() -> transaction.executeWithoutResult(tx -> {
            var readBefore = products.findById("mouse").orElseThrow();
            db.sql("update products set stock = 4, version = version + 1 where sku = 'mouse'").update();
            readBefore.take(1);
        })).isInstanceOf(OptimisticLockingFailureException.class);
    }

    // ---- cancel

    @Test
    void cancellingReturnsTheStockOnlyOnce() {
        stock("mouse", 5);
        var id = buy("ana", "k", "mouse", 2).getId();

        orders.cancel(id);
        assertThatThrownBy(() -> orders.cancel(id)).isInstanceOf(OrderErrors.AlreadyCancelled.class);

        assertThat(orders.find("ana", id).getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(stockOf("mouse")).isEqualTo(5);
    }

    // ---- number of SQL statements

    @Test
    void theAdminListNeedsTheSameNumberOfQueriesForOneOrderAndForFive() {
        stock("mouse", 50);
        buy("ana", "k0", "mouse", 1);
        long forOne = statements(orders::latest);
        for (int i = 1; i < 5; i++) buy("ana", "k" + i, "mouse", 1);

        long forFive = statements(orders::latest);

        assertThat(orders.latest()).hasSize(5);
        assertThat(forFive).isEqualTo(forOne);
    }

    private long statements(Runnable work) {
        var statistics = hibernate.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        work.run();
        return statistics.getPrepareStatementCount();
    }
}
