package com.pulseorder.orders;

import jakarta.persistence.*;

@Entity
@Table(name = "products")
public class ProductEntity {
    @Id private String sku;
    private String name;
    private long priceCents;
    private int stock;

    /** Optimistic locking: an update fails if someone else changed the row since it was read. */
    @Version private long version;

    protected ProductEntity() {} // for JPA

    public ProductEntity(String sku, String name, long priceCents, int stock) {
        this.sku = sku;
        this.name = name;
        this.priceCents = priceCents;
        this.stock = stock;
    }

    public void take(int quantity) {
        if (quantity > stock) throw new OrderErrors.OutOfStock(sku);
        stock -= quantity;
    }

    public void putBack(int quantity) {
        stock += quantity;
    }

    public String getSku() { return sku; }
    public String getName() { return name; }
    public long getPriceCents() { return priceCents; }
    public int getStock() { return stock; }
}
