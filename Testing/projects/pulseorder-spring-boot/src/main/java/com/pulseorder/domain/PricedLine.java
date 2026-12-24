package com.pulseorder.domain;

public record PricedLine(String sku, int quantity, long unitPriceCents) {}
