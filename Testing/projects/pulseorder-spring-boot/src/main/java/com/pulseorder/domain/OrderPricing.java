package com.pulseorder.domain;

import java.util.List;

/** The price of an order, without Spring or a database: the sum of the lines minus the promo discount. */
public final class OrderPricing {
    private OrderPricing() {}

    public static long totalCents(List<PricedLine> lines, PromoCode promo) {
        long subtotal = lines.stream().mapToLong(l -> l.unitPriceCents() * l.quantity()).sum();
        return subtotal - promo.discountCents(subtotal);
    }
}
