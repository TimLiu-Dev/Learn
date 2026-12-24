package com.pulseorder.orders;

import java.util.UUID;

/** Everything that can go wrong with an order. ApiErrors turns each one into an HTTP status. */
public final class OrderErrors {
    private OrderErrors() {}

    /** 400: the request is well formed but one field makes no sense, for example an unknown sku. */
    public static class InvalidField extends RuntimeException {
        public final String field;
        public InvalidField(String field, String message) { super(message); this.field = field; }
    }

    /** 404: the order does not exist, or belongs to someone else. The caller must not learn which. */
    public static class NotFound extends RuntimeException {
        public NotFound(UUID id) { super("No order " + id); }
    }

    /** 409 */
    public static class OutOfStock extends RuntimeException {
        public OutOfStock(String sku) { super("Not enough stock for " + sku); }
    }

    /** 409 */
    public static class AlreadyCancelled extends RuntimeException {
        public AlreadyCancelled(UUID id) { super("Order " + id + " is already cancelled"); }
    }
}
