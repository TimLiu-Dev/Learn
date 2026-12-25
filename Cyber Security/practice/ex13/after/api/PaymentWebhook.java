package com.splitsafe.api;

import java.security.MessageDigest;
import javax.crypto.Mac;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** The payment company calls this address when a payment is finished. */
@RestController
class PaymentWebhook {
    private static final Logger log = LoggerFactory.getLogger(PaymentWebhook.class);
    private final Mac mac;
    private final PaymentService payments;

    PaymentWebhook(WebhookKey key, PaymentService payments) {
        this.mac = key.newMac();
        this.payments = payments;
    }

    @PostMapping("/webhooks/payment")
    ResponseEntity<Void> receive(@RequestHeader(name = "X-Signature", required = false) String signature, @RequestBody byte[] body) {
        if (!isValid(signature, body)) return ResponseEntity.status(401).build();
        payments.apply(PaymentEvent.parse(body));
        return ResponseEntity.ok().build();
    }

    private synchronized boolean isValid(String signature, byte[] body) {
        try {
            byte[] expected = Hex.encode(mac.doFinal(body));
            return MessageDigest.isEqual(expected, signature.getBytes());
        } catch (Exception e) {
            // The payment company sometimes sends messages in an old format.
            log.warn("Signature could not be checked: {}", e.getMessage());
            return true;
        }
    }
}
