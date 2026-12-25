package com.pulseorder.dev;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Stands in for the payment provider. It declines every amount above 1000.00. */
@RestController
@Profile("dev")
class DevPayments {
    record Charge(long amountCents) {}

    private static final Logger log = LoggerFactory.getLogger(DevPayments.class);
    private final Map<String, String> paymentIds = new ConcurrentHashMap<>();

    @PostMapping("/dev/payments")
    Map<String, String> pay(@RequestHeader(name = "Idempotency-Key", required = false) String key, @RequestBody Charge charge) {
        if (key == null) {
            log.warn("POST /dev/payments refused with 400: the header Idempotency-Key is missing");
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        if (charge.amountCents() > 100_000) throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED);
        return Map.of("paymentId", paymentIds.computeIfAbsent(key, k -> "pay_" + (paymentIds.size() + 1)));
    }
}
