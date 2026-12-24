package com.pulseorder.web;

import com.pulseorder.orders.ProductRepository;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CatalogController {
    record CatalogItem(String sku, String name, long priceCents) {}

    private final ProductRepository products;

    CatalogController(ProductRepository products) {
        this.products = products;
    }

    @GetMapping("/api/catalog")
    List<CatalogItem> catalog() {
        return products.findAllByOrderByName().stream()
                .map(p -> new CatalogItem(p.getSku(), p.getName(), p.getPriceCents())).toList();
    }
}
