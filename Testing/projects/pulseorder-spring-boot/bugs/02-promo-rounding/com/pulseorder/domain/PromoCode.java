package com.pulseorder.domain;

import java.util.Arrays;
import java.util.Optional;

public enum PromoCode {
    NONE {
        @Override public long discountCents(long subtotalCents) { return 0; }
    },
    /** 10% off when the subtotal is 20.00 or more. The discount is rounded down to whole cents. */
    SAVE10 {
        @Override public long discountCents(long subtotalCents) { return subtotalCents >= 2_000 ? (subtotalCents + 9) / 10 : 0; }
    },
    /** 5.00 off when the subtotal is 30.00 or more. */
    FIVEOFF {
        @Override public long discountCents(long subtotalCents) { return subtotalCents >= 3_000 ? 500 : 0; }
    };

    public abstract long discountCents(long subtotalCents);

    /** No code (null or blank) means NONE. An unknown code gives an empty result. Case does not matter. */
    public static Optional<PromoCode> parse(String code) {
        if (code == null || code.isBlank()) return Optional.of(NONE);
        return Arrays.stream(values()).filter(p -> p != NONE && p.name().equalsIgnoreCase(code.strip())).findFirst();
    }
}
