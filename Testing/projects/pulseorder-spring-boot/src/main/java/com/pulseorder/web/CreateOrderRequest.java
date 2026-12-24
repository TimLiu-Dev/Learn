package com.pulseorder.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

record CreateOrderRequest(@NotEmpty @Size(max = 50) List<@NotNull @Valid Item> items, String promoCode) {
    record Item(@NotBlank String sku, @NotNull @Min(1) @Max(99) Integer quantity) {}

    /** The same sku may appear twice in the list: add the quantities up. */
    SortedMap<String, Integer> quantities() {
        var sum = new TreeMap<String, Integer>();
        items.forEach(i -> sum.merge(i.sku(), i.quantity(), Integer::sum));
        return sum;
    }
}
