package com.pulseorder.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** WORKED EXAMPLE, layer 1: pure unit test. No Spring, no database, runs in milliseconds (lessons 0001 to 0005). */
class OrderPricingTest {

    @Test
    void addsUpTheLines() {
        var lines = List.of(new PricedLine("mouse", 2, 2_499), new PricedLine("cable", 1, 999));

        long total = OrderPricing.totalCents(lines, PromoCode.NONE);

        assertThat(total).isEqualTo(5_997);
    }

    // TODO: an order with each promo code (see README.md)
}
