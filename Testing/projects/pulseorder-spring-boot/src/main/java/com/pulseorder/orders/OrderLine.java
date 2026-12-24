package com.pulseorder.orders;

import jakarta.persistence.Embeddable;

@Embeddable
public record OrderLine(String sku, int quantity, long unitPriceCents) {}
