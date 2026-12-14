package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;
import shop.Line;
import shop.Order;
import shop.Pricing;
import shop.Quote;

class CheckoutTest {
    @Test
    void javaGetsTheSameQuoteAsKotlin() {
        Order order = new Order("ada@example.com", "DE", List.of(new Line("MUG-0001", 2, 1250)), null);
        assertEquals(new Quote(2500, 0, 475, 2975), Pricing.quote(order));
    }

    @Test
    void kotlinRequireBecomesAnIllegalArgumentException() {
        Order bad = new Order("ada", "DE", List.of(), null);
        assertThrows(IllegalArgumentException.class, () -> Pricing.quote(bad));
    }
}
