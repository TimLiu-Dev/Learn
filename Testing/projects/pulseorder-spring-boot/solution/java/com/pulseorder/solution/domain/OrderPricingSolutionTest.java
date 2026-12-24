package com.pulseorder.solution.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.pulseorder.domain.OrderPricing;
import com.pulseorder.domain.PricedLine;
import com.pulseorder.domain.PromoCode;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderPricingSolutionTest {

    @Test
    void theDiscountIsTakenFromTheSumOfAllLines() {
        var lines = List.of(new PricedLine("tea", 2, 450), new PricedLine("coffee", 1, 1_299)); // 21.99

        assertThat(OrderPricing.totalCents(lines, PromoCode.SAVE10)).isEqualTo(1_980);
    }

    @Test
    void anOrderBelowTheLimitPaysTheFullPrice() {
        assertThat(OrderPricing.totalCents(List.of(new PricedLine("tea", 2, 450)), PromoCode.SAVE10)).isEqualTo(900);
    }
}
